package org.firstinspires.ftc.teamcode.tuning.shooter;

import static org.firstinspires.ftc.teamcode.tuning.shooter.TunerSettings.at;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.subsystems.ShooterController;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The brain of the Shooter Auto Tune OpMode: it measures our flywheel, picks every
 * ShooterController setting, then checks its own answer. Ported from team 33950 (BioHORS).
 * You do not need to understand this file to use it. Run the OpMode and paste what it prints.
 *
 * What the automatic tune does, in order:
 *   1. Battery check. A low battery would spoil the measurements.
 *   2. Feedforward: run at a few fixed powers, wait for each speed to settle, and fit a straight
 *      line of power against speed. The line gives the top speed at 12 V and kS (friction).
 *   3. Gains for each speed in TunerSettings.SETPOINTS_RPM, the shooting speed first. One trial is
 *      a short power cut (a pretend "shot") and the recovery from it, about 2 s. kP climbs a list;
 *      the highest that stays steady and scores near the best wins, then is lowered a little for
 *      safety. kD is kept only if it cuts the ripple, kI only if the speed sits off target.
 *   4. Bang-bang (full power far below the target): the band that settles soonest wins.
 *   5. The gains become a table by target rpm. The shooting speed's are also the plain kP, kI, kD.
 *   6. Verification: hold each speed, take pretend shots, and compare with the pass limits. A miss
 *      lowers that speed's gains and tries again while there is time.
 * The three filter settings (the ...Alpha values) are left as they were.
 *
 * Time limits: the searches stop at SEARCH_BUDGET_S with the best so far. The whole tune ends at
 * MAX_TUNE_S no matter what, as a FAIL.
 *
 * This class only knows about ONE motor, the one with the encoder. The OpMode is its {@link Host}
 * and must copy that motor's power to shooter2 inside Host.loop(), or shooter2 is dragged along
 * and every number comes out wrong.
 */
public final class FlywheelTunerCore {

    /** The OpMode side. */
    public interface Host {
        /** False to stop: STOP pressed, or the driver aborted. */
        boolean keepGoing();

        /** Runs once per loop, after the motor is written: copy the power to shooter2, update the
         *  screen, read the gamepad, then call idle(). */
        void loop(FlywheelTunerCore core);

        /** A steady clock, seconds. */
        double seconds();

        /** Battery voltage now. */
        double volts();
    }

    /** Thrown inside a tune when the host says stop. */
    static final class Aborted extends RuntimeException {
        Aborted() {
            super("aborted");
        }
    }

    /** Thrown inside a tune at MAX_TUNE_S. */
    static final class TimeUp extends RuntimeException {
        TimeUp() {
            super("time up");
        }
    }

    /** The gains one speed (setpoint) ended up with. */
    public static final class SetpointResult {
        public double rpm;
        public double kP, kI, kD;
        public String chosenBy = "";
        public boolean failed;
        public String failure = "";
    }

    /** One verification of one speed. NaN means "not measured". */
    public static final class Check {
        public double rpm;
        public int run;
        public FlywheelMetrics.Hold hold;
        public double settleS = Double.NaN;
        public double recoveryS = Double.NaN;
        public double burstMinRpm = Double.NaN;
        public double burstRecoveryS = Double.NaN;
        public boolean pass;
        public String missed = "";
    }

    /** Everything a tune produced. report = what it did, paste = lines for RobotConstants.ShooterGains. */
    public static final class Result {
        public boolean pass;
        public boolean aborted;
        public String failure = "";
        public double startVolts;
        public FlywheelMetrics.Feedforward ff;
        public double fitRmsTps;
        /** The whole tune, seconds. */
        public double tookS;
        public final List<SetpointResult> setpoints = new ArrayList<>();
        public final List<Check> checks = new ArrayList<>();
        public final List<String> report = new ArrayList<>();
        public final List<String> paste = new ArrayList<>();
    }

    private final DcMotorEx motor;
    private final ShooterController.Config cfg;
    private final ShooterController controller;
    private final Host host;
    private final String field;

    private String phase = "idle";

    // Rough seconds each stage takes. Only used for the progress bar and the time left.
    static final double SWEEP_WEIGHT_S = 7.0;
    static final double SETPOINT_WEIGHT_S = 25.0;
    static final double BANG_WEIGHT_S = 12.0;
    static final double CHECK_WEIGHT_S = 8.0;
    private double progressDone = 0.0;
    private double progressTotal = 1.0;
    private double tuneStartS = Double.NaN;
    private double coastedS = 0.0;   // waiting for the wheel to slow down does not use up search time
    private boolean tuneRunning = false;
    private String detail = "";
    private boolean openLoop = false;
    private double openPower = 0.0;
    private double cutUntilS = -1.0;
    private boolean wantOn = false;

    // The last HIST loops. A ring buffer: when it is full, the newest replaces the oldest.
    private static final int HIST = 1024;
    private final double[] histT = new double[HIST];
    private final double[] histPos = new double[HIST];
    private final double[] histVel = new double[HIST];     // the hub's velocity, ticks/s
    private final double[] histScore = new double[HIST];   // scoreRpm() at each sample
    private int histStart = 0;
    private int histCount = 0;

    // The loop's samples while a trial records (seconds, score rpm, power).
    private Samples recording = null;

    /**
     * @param motor the shooter motor with the encoder, direction already set
     * @param cfg   the working settings. The tuner changes them as it goes, so pass a copy()
     * @param field the variable name to print in the paste block: "SHOOTER"
     */
    public FlywheelTunerCore(DcMotorEx motor, ShooterController.Config cfg, Host host, String field) {
        this.motor = motor;
        this.cfg = cfg;
        this.host = host;
        this.field = field;
        this.controller = new ShooterController(cfg, motor, host::volts, host::seconds);
    }

    public ShooterController controller() {
        return controller;
    }

    public ShooterController.Config config() {
        return cfg;
    }

    public String phase() {
        return phase;
    }

    public String detail() {
        return detail;
    }

    /** Share of the running (or last) tune done, 0..1. */
    public double progress() {
        return Math.max(0.0, Math.min(1.0, progressDone / progressTotal));
    }

    /** Seconds left in the running tune, estimated (NaN when none runs). */
    public double etaS() {
        if (!tuneRunning) return Double.NaN;
        double elapsed = host.seconds() - tuneStartS;
        double rest = progressTotal - progressDone;
        double pace = progressDone > 0 ? elapsed / progressDone * rest : rest;
        return Math.max(0.0, Math.min(pace, TunerSettings.MAX_TUNE_S - elapsed));
    }

    private void done(double weightS) {
        progressDone += weightS;
    }

    /** True while a trial or check is recording samples (for tests). */
    boolean isRecording() {
        return recording != null;
    }

    // ------------------------------------------------------------------ the loop

    /** One control loop: write the motor, record the encoder, let the host run. */
    public void step() {
        double now = host.seconds();
        if (openLoop) {
            motor.setPower(openPower);
        } else {
            controller.setShooterOn(wantOn && now >= cutUntilS);
            controller.update();
        }
        record(now, motor.getCurrentPosition(), motor.getVelocity());
        double score = scoreRpm();
        histScore[(histStart + histCount - 1) % HIST] = score;
        if (recording != null) {
            recording.add(now, score, openLoop ? openPower : controller.getLastAppliedPower());
        }
        host.loop(this);
    }

    /** Closed loop at {@code rpm} with the working settings (manual mode, and every trial). */
    public void hold(double rpm) {
        openLoop = false;
        wantOn = rpm > 0;
        controller.setTargetRpm(rpm);
    }

    /** A shot: the power cut for {@code seconds} from now. */
    public void fireShot(double seconds) {
        cutUntilS = host.seconds() + seconds;
    }

    /** Power off: open loop at 0 (the flywheel coasts). */
    public void stop() {
        wantOn = false;
        openLoop = true;
        openPower = 0.0;
        motor.setPower(0.0);
        // The controller skips writes that repeat its last power, and we just wrote behind its back.
        // Running it once switched off makes it remember 0.
        controller.setShooterOn(false);
        controller.update();
        motor.setPower(0.0);
    }

    /**
     * The speed used for scoring, rpm. The hub's velocity moves in steps of about 43 rpm with a
     * 28-tick encoder, too rough to judge by directly, so it is averaged:
     *   slow targets: how far the encoder moved over a long window, which is finer than the steps.
     *   fast targets: the mean of the hub's velocity over a short window. The hub times this itself.
     *   Using position here was wrong by up to 150 rpm, because reads land a few ms early or late.
     */
    public double scoreRpm() {
        double target = openLoop ? Double.MAX_VALUE : controller.getTargetRpm();
        if (target < TunerSettings.WINDOW_SLOW_BELOW_RPM) {
            return ticksPerSecondOver(TunerSettings.SCORE_WINDOW_SLOW_S) * 60.0 / cfg.ticksPerRev;
        }
        return hubTicksPerSecondOver(TunerSettings.SCORE_WINDOW_S) * 60.0 / cfg.ticksPerRev;
    }

    /** Mean of the hub's velocity over the last {@code window} seconds, ticks/s. */
    private double hubTicksPerSecondOver(double window) {
        return hubTicksPerSecondBetween(window, 0.0);
    }

    /** Mean of the hub's velocity over [now - older, now - newer], ticks/s (0 with no sample there). */
    private double hubTicksPerSecondBetween(double older, double newer) {
        if (histCount < 1) return 0.0;
        double now = histT[(histStart + histCount - 1) % HIST];
        double sum = 0.0;
        int n = 0;
        for (int k = histCount - 1; k >= 0; k--) {
            int idx = (histStart + k) % HIST;
            double age = now - histT[idx];
            if (age > older) break;
            if (age < newer) continue;
            sum += histVel[idx];
            n++;
        }
        return n == 0 ? 0.0 : sum / n;
    }

    private void record(double t, double ticks, double ticksPerSecond) {
        int idx;
        if (histCount == HIST) {
            histStart = (histStart + 1) % HIST;
            idx = (histStart + HIST - 1) % HIST;
        } else {
            idx = (histStart + histCount) % HIST;
            histCount++;
        }
        histT[idx] = t;
        histPos[idx] = ticks;
        histVel[idx] = ticksPerSecond;
        histScore[idx] = 0.0;
    }

    /** Mean speed over the last {@code window} seconds from the encoder position, ticks/s (0 before
     *  there is any history). */
    private double ticksPerSecondOver(double window) {
        if (histCount < 2) return 0.0;
        int last = (histStart + histCount - 1) % HIST;
        int a = histStart;
        for (int k = histCount - 1; k >= 0; k--) {
            int idx = (histStart + k) % HIST;
            if (histT[last] - histT[idx] >= window) {
                a = idx;
                break;
            }
        }
        double span = histT[last] - histT[a];
        return span > 0 ? (histPos[last] - histPos[a]) / span : 0.0;
    }

    /** One loop of a tune: stops it if the host says so, or at MAX_TUNE_S. */
    private void tuneStep() {
        if (!host.keepGoing()) throw new Aborted();
        if (host.seconds() - tuneStartS >= TunerSettings.MAX_TUNE_S) throw new TimeUp();
        step();
    }

    /** True once the searches must stop with what they have. */
    private boolean searchTimeUp() {
        return host.seconds() - tuneStartS - coastedS >= TunerSettings.SEARCH_BUDGET_S;
    }

    /** Runs the loop for {@code seconds}, stopping the tune if the host says so. */
    private void runFor(double seconds) {
        double end = host.seconds() + seconds;
        while (host.seconds() < end) {
            tuneStep();
        }
    }

    // ------------------------------------------------------------------ the automatic tune

    /** Runs the whole tune. The working Config ends holding the result (pass or fail). */
    public Result autoTune(String dateLabel) {
        Result r = new Result();
        int n = TunerSettings.SETPOINTS_RPM.length;
        progressTotal = SWEEP_WEIGHT_S + BANG_WEIGHT_S + n * (SETPOINT_WEIGHT_S + CHECK_WEIGHT_S);
        progressDone = 0.0;
        tuneStartS = host.seconds();
        coastedS = 0.0;
        tuneRunning = true;
        try {
            tune(r, dateLabel);
        } catch (Aborted a) {
            r.aborted = true;
            r.pass = false;
            r.failure = "aborted (B or STOP) during " + phase;
            r.report.add("ABORTED during " + phase + ": nothing applied.");
        } catch (TimeUp e) {
            r.pass = false;
            r.failure = String.format(Locale.ROOT, "not done in %.0f s (it was on %s)", TunerSettings.MAX_TUNE_S, phase);
            r.report.add("FAIL: " + r.failure);
        } finally {
            r.tookS = host.seconds() - tuneStartS;
            r.report.add(String.format(Locale.ROOT, "the tune took %.0f s", r.tookS));
            tuneRunning = false;
            if (r.pass || !r.aborted) progressDone = progressTotal;
            recording = null;   // an abort mid-trial must not leave manual mode recording forever
            cutUntilS = -1.0;
            stop();
            phase = r.aborted ? "aborted" : r.pass ? "done: PASS" : "done: FAIL";
            detail = "";
        }
        return r;
    }

    private void tune(Result r, String dateLabel) {
        // 1. Battery.
        phase = "battery";
        r.startVolts = host.volts();
        if (r.startVolts < TunerSettings.MIN_BATTERY_V) {
            r.failure = String.format(Locale.ROOT, "battery %.2f V is under %.2f V: charge it (sag skews the feedforward)",
                    r.startVolts, TunerSettings.MIN_BATTERY_V);
            r.report.add("FAIL: " + r.failure);
            return;
        }

        // 2. Feedforward.
        if (!sweep(r)) return;
        done(SWEEP_WEIGHT_S);
        double maxRpm = cfg.ffReferenceMaxTicksPerSec * 60.0 / cfg.ticksPerRev;

        // 3. Gains per setpoint, the shooting speed first: if time runs short, it is the one that matters.
        int mainIdx = mainIndex();
        double main = TunerSettings.SETPOINTS_RPM[mainIdx];
        int count = TunerSettings.SETPOINTS_RPM.length;
        double searchLimit = cfg.integralLimit;
        SetpointResult[] found = new SetpointResult[count];
        double maxKi = 0.0;
        for (int k = 0; k < count; k++) {
            int i = k == 0 ? mainIdx : k <= mainIdx ? k - 1 : k;
            cfg.bangBangRpm = 0.0;   // the PIDF alone, so its own quality shows
            cfg.integralLimit = searchLimit;
            SetpointResult sp = tuneSetpoint(r, i, maxRpm);
            done(SETPOINT_WEIGHT_S);
            if (sp.failed) {
                r.failure = String.format(Locale.ROOT, "no kP held %.0f rpm (%s)", sp.rpm, sp.failure);
                r.report.add("FAIL: " + r.failure);
                return;
            }
            found[i] = sp;
            maxKi = Math.max(maxKi, sp.kI);
            // 4. Bang-bang, right after the shooting speed's gains and with them.
            if (i == mainIdx) {
                pickBangBang(r, i);
                done(BANG_WEIGHT_S);
            }
        }
        cfg.bangBangRpm = bangBangFound;
        cfg.integralLimit = searchLimit;
        r.setpoints.addAll(java.util.Arrays.asList(found));

        // 5. The schedule, the plain gains, the integral limit, the at-target window.
        useSchedule(r, mainIdx);
        if (maxKi > 0) {
            cfg.integralLimit = TunerSettings.INTEGRAL_MAX_POWER / maxKi;
            r.report.add(String.format(Locale.ROOT, "integralLimit %.1f rpm*s: the biggest kI (%.6f) x it = %.2f power at most",
                    cfg.integralLimit, maxKi, TunerSettings.INTEGRAL_MAX_POWER));
        }

        // 6. Verification.
        phase = "verify";
        boolean all = true;
        List<Check> last = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Check c = verify(i, 1);
            r.checks.add(c);
            for (int run = 2; !c.pass && run <= TunerSettings.VERIFY_TRIES
                    && host.seconds() - tuneStartS < TunerSettings.MAX_TUNE_S - TunerSettings.VERIFY_RETRY_NEEDS_S; run++) {
                SetpointResult sp = r.setpoints.get(i);
                sp.kP *= TunerSettings.RETRY_BACKOFF;
                sp.kI *= TunerSettings.RETRY_BACKOFF;
                sp.kD *= TunerSettings.RETRY_BACKOFF;
                useSchedule(r, mainIdx);
                r.report.add(String.format(Locale.ROOT, "%.0f rpm missed (%s): gains x %.2f, kP %.6f, again",
                        sp.rpm, c.missed, TunerSettings.RETRY_BACKOFF, sp.kP));
                c = verify(i, run);
                r.checks.add(c);
            }
            done(CHECK_WEIGHT_S);
            last.add(c);
            all &= c.pass;
        }
        // "At target" must be a little wider than the ripple we just saw, or it would flicker on and
        // off while the wheel is really fine.
        double window = at(TunerSettings.WINDOW_RPM, mainIdx);
        double worst = 0.0;
        for (Check c : last) if (c.rpm == main && c.hold != null) worst = Math.max(worst, c.hold.peakToPeakRpm);
        cfg.rpmTolerance = Math.round(Math.min(window, Math.max(20.0, worst / 2.0 + 10.0)));
        r.report.add(String.format(Locale.ROOT, "rpmTolerance %.0f rpm: half the worst %.0f rpm ripple at %.0f in the verification, plus 10 (20..%.0f)",
                cfg.rpmTolerance, worst, main, window));
        r.pass = all;
        if (!all) {
            for (Check c : last) if (!c.pass) {
                r.failure = String.format(Locale.ROOT, "%.0f rpm (run %d): %s", c.rpm, c.run, c.missed);
                break;
            }
            r.report.add("FAIL: " + r.failure);
        }
        pasteBlock(r, dateLabel);
    }

    /** Puts every setpoint's gains into the working settings: the schedule, and the main target's as the
     *  plain kP / kI / kD. */
    private void useSchedule(Result r, int mainIdx) {
        int n = r.setpoints.size();
        cfg.gainScheduleRpm = new double[n];
        cfg.gainScheduleKp = new double[n];
        cfg.gainScheduleKi = new double[n];
        cfg.gainScheduleKd = new double[n];
        for (int i = 0; i < n; i++) {
            SetpointResult sp = r.setpoints.get(i);
            cfg.gainScheduleRpm[i] = sp.rpm;
            // NaN means "use the plain kP / kI / kD", so the shooting gains are written in one place.
            cfg.gainScheduleKp[i] = i == mainIdx ? Double.NaN : sp.kP;
            cfg.gainScheduleKi[i] = i == mainIdx ? Double.NaN : sp.kI;
            cfg.gainScheduleKd[i] = i == mainIdx ? Double.NaN : sp.kD;
        }
        SetpointResult m = r.setpoints.get(mainIdx);
        cfg.kP = m.kP;
        cfg.kI = m.kI;
        cfg.kD = m.kD;
    }

    /** "1000 rpm (speed 4 of 6)". */
    private static String speedLabel(int i) {
        return String.format(Locale.ROOT, "%.0f rpm (speed %d of %d)", TunerSettings.SETPOINTS_RPM[i], i + 1,
                TunerSettings.SETPOINTS_RPM.length);
    }

    private int mainIndex() {
        double[] s = TunerSettings.SETPOINTS_RPM;
        int best = s.length - 1;
        for (int i = 0; i < s.length; i++) {
            if (Math.abs(s[i] - TunerSettings.TUNE_TARGET_RPM) < Math.abs(s[best] - TunerSettings.TUNE_TARGET_RPM)) best = i;
        }
        return best;
    }

    // ---- 2. feedforward ----

    private boolean sweep(Result r) {
        phase = "feedforward sweep";
        stop();
        double[] powers = TunerSettings.SWEEP_POWERS;
        List<double[]> pts = new ArrayList<>();   // {power, volts, ticks/s}
        for (double p : powers) {
            detail = String.format(Locale.ROOT, "power %.2f", p);
            openLoop = true;
            openPower = p;
            double[] vs = settle();
            r.report.add(String.format(Locale.ROOT, "sweep power %.2f: %.1f ticks/s at %.2f V%s",
                    p, vs[0], vs[1], vs[2] > 0 ? "" : " (did not settle)"));
            if (vs[2] == 0) {
                r.failure = String.format(Locale.ROOT, "the speed at power %.2f never settled (slipping belt, loose flywheel?)", p);
                r.report.add("FAIL: " + r.failure);
                stop();
                return false;
            }
            // A point that does not turn the wheel says only that kS is above it: kept out of the line.
            if (vs[0] > 1.0) pts.add(new double[] {p, vs[1], vs[0]});
            if (pts.size() >= 3 && vs[0] * 60.0 / cfg.ticksPerRev >= TunerSettings.SWEEP_PAST * fastestSetpoint()) break;
        }
        stop();
        if (pts.isEmpty()) {
            // Even full power did not move the encoder. A dead encoder is far more likely than a dead motor.
            r.failure = "the encoder read 0 at every power, full power too: check the shooter's encoder"
                    + " cable (both ends, and the hub port matching the motor port)";
            r.report.add("FAIL: " + r.failure);
            return false;
        }
        if (pts.size() < 3) {
            r.failure = "fewer than 3 sweep points turned the flywheel";
            r.report.add("FAIL: " + r.failure);
            return false;
        }
        double[] pw = new double[pts.size()], v = new double[pts.size()], s = new double[pts.size()];
        for (int i = 0; i < pts.size(); i++) {
            pw[i] = pts.get(i)[0];
            v[i] = pts.get(i)[1];
            s[i] = pts.get(i)[2];
        }
        double topRpm = s[s.length - 1] * 60.0 / cfg.ticksPerRev;
        if (topRpm < fastestSetpoint()) {
            r.failure = String.format(Locale.ROOT, "full power only reached %.0f rpm, and we need %.0f: check both motors,"
                    + " the belt and the battery", topRpm, fastestSetpoint());
            r.report.add("FAIL: " + r.failure);
            return false;
        }
        FlywheelMetrics.Feedforward ff;
        try {
            ff = FlywheelMetrics.fitFeedforward(pw, v, s, cfg.ffReferenceVoltage);
        } catch (IllegalStateException e) {
            r.failure = "more power did not make the flywheel faster: check the belt and both motors";
            r.report.add("FAIL: " + r.failure);
            return false;
        }
        double rss = 0;
        for (int i = 0; i < s.length; i++) {
            double predicted = (pw[i] * v[i] / cfg.ffReferenceVoltage - ff.kS) * ff.maxTicksPerSec;
            rss += (predicted - s[i]) * (predicted - s[i]);
        }
        r.ff = ff;
        r.fitRmsTps = Math.sqrt(rss / s.length);
        r.report.add(String.format(Locale.ROOT, "feedforward: top speed %.1f ticks/s at %.1f V, kS %.4f, fit r2 %.4f, rms %.1f ticks/s",
                ff.maxTicksPerSec, cfg.ffReferenceVoltage, ff.kS, ff.r2, r.fitRmsTps));
        if (!(ff.r2 >= TunerSettings.FIT_HOPELESS_R2)) {
            r.failure = String.format(Locale.ROOT, "power and speed do not match up (r2 %.4f < %.2f): check the belt and both motors",
                    ff.r2, TunerSettings.FIT_HOPELESS_R2);
            r.report.add("FAIL: " + r.failure);
            return false;
        }
        if (ff.r2 < TunerSettings.FIT_MIN_R2) {
            r.report.add(String.format(Locale.ROOT, "WARNING: the speed line is bent (r2 %.4f). Carrying on, but check the belt and both motors",
                    ff.r2));
        }
        cfg.ffReferenceMaxTicksPerSec = ff.maxTicksPerSec;
        cfg.kF = 1.0;
        cfg.kS = ff.kS;
        return true;
    }

    private static double fastestSetpoint() {
        double fastest = 0;
        for (double rpm : TunerSettings.SETPOINTS_RPM) fastest = Math.max(fastest, rpm);
        return fastest;
    }

    /** Holds the open-loop power until the mean speed settles: {ticks/s, volts, settled 1/0}. */
    private double[] settle() {
        double start = host.seconds();
        double volts = host.volts();
        double steadySince = Double.NaN;
        while (true) {
            tuneStep();
            double now = host.seconds() - start;
            // Mostly the last half second: the battery sags while the wheel speeds up, and that has
            // nothing to do with the steady speed we are about to write down.
            volts += 0.1 * (host.volts() - volts);
            double half = TunerSettings.SETTLE_WINDOW_S / 2.0;
            // Compare the newer half of the window with the older half: equal means it stopped changing.
            double newer = hubTicksPerSecondBetween(half, 0.0);
            double older = hubTicksPerSecondBetween(2 * half, half);
            double mean = (newer + older) / 2.0;
            boolean steady = now >= Math.max(TunerSettings.SETTLE_MIN_S, TunerSettings.SETTLE_WINDOW_S)
                    && Math.abs(newer - older) <= Math.max(TunerSettings.SETTLE_DRIFT * Math.abs(mean), TunerSettings.SETTLE_FLOOR_TPS);
            // Steady for a while, not once: noise alone matches the two halves now and then.
            if (!steady) steadySince = Double.NaN;
            else if (Double.isNaN(steadySince)) steadySince = now;
            if (steady && now - steadySince >= TunerSettings.SETTLE_STAY_S) return new double[] {mean, volts, 1};
            // Out of time: a last creep under SETTLE_DRIFT_MAX is good enough for the line, more is not.
            if (now >= TunerSettings.SETTLE_MAX_S) return new double[] {mean, volts,
                    Math.abs(newer - older) <= TunerSettings.SETTLE_DRIFT_MAX * Math.abs(mean) ? 1 : 0};
        }
    }

    // ---- one trial ----

    /** What one trial measured. */
    static final class Trial {
        FlywheelMetrics.Hold hold;
        double overshootRpm = Double.NaN;
        double recoveryS = Double.NaN;
        boolean rejected;
        String why = "";
        double score = Double.POSITIVE_INFINITY;

        @Override
        public String toString() {
            String s = String.format(Locale.ROOT, "%s; shot back in %.2f s, %.0f rpm over", hold, recoveryS, overshootRpm);
            return rejected ? s + "; REJECTED: " + why : s + String.format(Locale.ROOT, "; score %.2f", score);
        }
    }

    /** Holds setpoint {@code i} until the wheel is in its window, or it took too long. */
    private void arrive(int i) {
        double sp = TunerSettings.SETPOINTS_RPM[i];
        coastDownTo(sp, at(TunerSettings.WINDOW_RPM, i));
        hold(sp);
        double start = host.seconds();
        do tuneStep();
        while (Math.abs(scoreRpm() - sp) > at(TunerSettings.WINDOW_RPM, i) && host.seconds() - start < TunerSettings.ARRIVE_MAX_S);
    }

    /** Waits with the power off while the wheel is too fast. Judging a speed while the wheel is still
     *  coasting down to it would blame the gains for a wheel that is only heavy. */
    private void coastDownTo(double rpm, double window) {
        hold(rpm);
        tuneStep();
        if (scoreRpm() <= rpm + window) return;
        String before = detail;
        detail = String.format(Locale.ROOT, "waiting for the wheel to slow down to %.0f rpm", rpm);
        openLoop = true;
        openPower = 0.0;
        double start = host.seconds();
        while (coastingRpm() > rpm + window && host.seconds() - start < TunerSettings.COAST_MAX_S) tuneStep();
        coastedS += host.seconds() - start;
        detail = before;
    }

    private double coastingRpm() {
        return hubTicksPerSecondOver(TunerSettings.SCORE_WINDOW_S) * 60.0 / cfg.ticksPerRev;
    }

    /** One trial of the working settings at setpoint {@code i}, already near it: a shot, the recovery,
     *  and how steady it is after. */
    private Trial trial(int i) {
        double sp = TunerSettings.SETPOINTS_RPM[i];
        double window = at(TunerSettings.WINDOW_RPM, i);
        double rippleMax = at(TunerSettings.RIPPLE_MAX_RPM, i);
        hold(sp);
        Samples s = new Samples();
        recording = s;
        fireShot(TunerSettings.SHOT_CUT_S);
        runFor(TunerSettings.SHOT_CUT_S);
        int cutEnd = s.n;
        runFor(TunerSettings.TRIAL_RECOVER_S + TunerSettings.TRIAL_HOLD_S);
        recording = null;
        double[] tt = s.t(), rr = s.rpm();
        Trial t = new Trial();
        t.recoveryS = FlywheelMetrics.recoveryS(tt, rr, cutEnd, s.n, sp, window);
        t.overshootRpm = FlywheelMetrics.step(tt, rr, null, cutEnd, s.n, sp, window).overshootRpm;
        int holdFrom = indexAtOrAfter(tt, tt[cutEnd] + TunerSettings.TRIAL_RECOVER_S, s.n);
        t.hold = FlywheelMetrics.hold(rr, holdFrom, s.n, sp, window);
        double overLimit = Math.max(TunerSettings.MAX_OVERSHOOT * sp, window);
        double rippleLimit = TunerSettings.SEARCH_RIPPLE_SHARE * rippleMax;
        if (FlywheelMetrics.oscillating(rr, holdFrom, s.n, sp, window, TunerSettings.OSCILLATION_SWINGS)) reject(t, "oscillating");
        else if (Double.isNaN(t.recoveryS)) reject(t, "the shot never recovered");
        else if (t.overshootRpm > overLimit) reject(t, String.format(Locale.ROOT, "overshoot %.0f > %.0f rpm", t.overshootRpm, overLimit));
        else if (t.hold.peakToPeakRpm > rippleLimit)
            reject(t, String.format(Locale.ROOT, "ripple %.0f > %.0f rpm (%.0f %% of the pass bar, for margin)",
                    t.hold.peakToPeakRpm, rippleLimit, 100 * TunerSettings.SEARCH_RIPPLE_SHARE));
        if (!t.rejected) t.score = t.recoveryS + TunerSettings.RIPPLE_SCORE_S * t.hold.peakToPeakRpm / rippleMax;
        return t;
    }

    private static void reject(Trial t, String why) {
        t.rejected = true;
        t.why = why;
    }

    private static boolean isShotSetpoint(double sp) {
        for (double s : TunerSettings.SHOT_SETPOINTS_RPM) if (Math.abs(s - sp) < 1e-6) return true;
        return false;
    }

    private static int indexAtOrAfter(double[] t, double time, int limit) {
        for (int i = 0; i < limit; i++) if (t[i] >= time) return i;
        return Math.max(0, limit - 1);
    }

    // ---- 3. gains per setpoint ----

    private SetpointResult tuneSetpoint(Result r, int i, double maxRpm) {
        double sp = TunerSettings.SETPOINTS_RPM[i];
        SetpointResult out = new SetpointResult();
        out.rpm = sp;
        phase = speedLabel(i) + ": kP search";
        cfg.gainScheduleRpm = null;
        cfg.kI = 0.0;
        cfg.kD = 0.0;
        cfg.kP = TunerSettings.LOOP_GAINS[0] / maxRpm;
        arrive(i);
        List<Double> kPs = new ArrayList<>();
        List<Trial> passed = new ArrayList<>();
        double bestScore = Double.POSITIVE_INFINITY;
        Trial leastBad = null;
        double leastBadKp = Double.NaN;
        int rejectsAfterPass = 0;
        int noGain = 0;
        for (double g : TunerSettings.LOOP_GAINS) {
            if (searchTimeUp()) break;
            cfg.kP = g / maxRpm;
            detail = String.format(Locale.ROOT, "kP %.6f (loop gain %.0f)", cfg.kP, g);
            Trial t = trial(i);
            r.report.add(String.format(Locale.ROOT, "%.0f rpm kP %.6f: %s", sp, cfg.kP, t));
            if (!t.rejected) {
                rejectsAfterPass = 0;
                kPs.add(cfg.kP);
                passed.add(t);
                if (t.score < bestScore) {
                    bestScore = t.score;
                    noGain = 0;
                } else if (++noGain >= TunerSettings.KP_STOP_AFTER_NO_GAIN) {
                    break;   // more gain stopped helping
                }
            } else {
                // The nearest miss: the reject that spent the most of its hold in the window.
                if (leastBad == null || t.hold.inWindow > leastBad.hold.inWindow) {
                    leastBad = t;
                    leastBadKp = cfg.kP;
                }
                if (!passed.isEmpty() && ++rejectsAfterPass >= 2) break;   // past the useful range
            }
        }
        if (passed.isEmpty()) {
            out.failed = true;
            out.failure = leastBad == null ? "out of time" : String.format(Locale.ROOT, "best was kP %.6f: %s", leastBadKp, leastBad.why);
            return out;
        }
        // Strong on purpose, for quick recovery between shots: the highest gain that is about as good as the best.
        int pick = passed.size() - 1;
        while (passed.get(pick).score > bestScore + TunerSettings.KP_SCORE_SLACK_S) pick--;
        out.kP = kPs.get(pick) * TunerSettings.KP_MARGIN;
        out.chosenBy = String.format(Locale.ROOT, "the highest kP scoring within %.2f s of the best %.2f, %.6f, x %.2f",
                TunerSettings.KP_SCORE_SLACK_S, bestScore, kPs.get(pick), TunerSettings.KP_MARGIN);
        cfg.kP = out.kP;
        Trial base = passed.get(pick);

        // kD: only if it cuts the ripple.
        phase = speedLabel(i) + ": kD";
        for (double tau : TunerSettings.KD_TAUS_S) {
            if (searchTimeUp()) break;
            cfg.kD = out.kP * tau;
            detail = String.format(Locale.ROOT, "kD %.7f", cfg.kD);
            Trial t = trial(i);
            r.report.add(String.format(Locale.ROOT, "%.0f rpm kD %.7f: %s", sp, cfg.kD, t));
            if (!t.rejected && t.hold.peakToPeakRpm <= (1.0 - TunerSettings.KD_MIN_RIPPLE_GAIN) * base.hold.peakToPeakRpm
                    && t.score <= base.score * 1.1) {
                out.kD = cfg.kD;
                base = t;
            }
        }
        cfg.kD = out.kD;

        // kI: only if a mean error is left.
        phase = speedLabel(i) + ": kI";
        double fullTol = at(TunerSettings.MEAN_TOL_RPM, i);
        double wanted = TunerSettings.KI_IF_MEAN_TOL_SHARE * fullTol;
        if (Math.abs(base.hold.meanErrorRpm) > wanted) {
            // The smallest kI that gets under the trigger, else the one with the least error.
            double least = Math.abs(base.hold.meanErrorRpm);
            for (double rate : TunerSettings.KI_RATES) {
                if (searchTimeUp()) break;
                cfg.kI = out.kP * rate;
                cfg.integralLimit = TunerSettings.INTEGRAL_MAX_POWER / cfg.kI;
                detail = String.format(Locale.ROOT, "kI %.7f", cfg.kI);
                Trial t = trial(i);
                r.report.add(String.format(Locale.ROOT, "%.0f rpm kI %.7f: %s", sp, cfg.kI, t));
                if (t.rejected || Math.abs(t.hold.meanErrorRpm) >= least) continue;
                out.kI = cfg.kI;
                least = Math.abs(t.hold.meanErrorRpm);
                if (least <= wanted) break;
            }
        }
        cfg.kI = out.kI;
        if (out.kI > 0) cfg.integralLimit = TunerSettings.INTEGRAL_MAX_POWER / out.kI;
        r.report.add(String.format(Locale.ROOT, "-> %.0f rpm: kP %.6f, kI %.7f, kD %.7f (%s)", sp, out.kP, out.kI, out.kD, out.chosenBy));
        return out;
    }

    // ---- 4. bang-bang ----

    private double bangBangFound = 0.0;

    /** The band (Config.bangBangRpm) whose spin-up into setpoint {@code i} settles soonest. */
    private void pickBangBang(Result r, int i) {
        double sp = TunerSettings.SETPOINTS_RPM[i];
        double window = at(TunerSettings.WINDOW_RPM, i);
        phase = "bang-bang";
        double best = Double.POSITIVE_INFINITY;
        bangBangFound = 0.0;
        for (double band : TunerSettings.BANG_BANG_RPMS) {
            if (searchTimeUp()) break;
            detail = String.format(Locale.ROOT, "full power until %.0f rpm away", band);
            cfg.bangBangRpm = band;
            // Down to where the wheel must work to come back; it coasts, so no lower than needed.
            coastDownTo(sp * TunerSettings.BANG_FROM_SHARE, window);
            Samples s = new Samples();
            recording = s;
            hold(sp);
            runFor(TunerSettings.BANG_STEP_S);
            recording = null;
            FlywheelMetrics.Step step = FlywheelMetrics.step(s.t(), s.rpm(), s.power(), 0, s.n, sp, window);
            r.report.add(String.format(Locale.ROOT, "bang-bang %.0f rpm: %s", band, step));
            if (step.settleS < best - TunerSettings.BANG_MIN_GAIN_S) {
                best = step.settleS;
                bangBangFound = band;
            }
        }
        cfg.bangBangRpm = bangBangFound;
        r.report.add(bangBangFound > 0
                ? String.format(Locale.ROOT, "-> bangBangRpm %.0f: the soonest settled, %.2f s", bangBangFound, best)
                : "-> bangBangRpm 0 (off): no band settled");
    }

    // ---- 6. verification ----

    private Check verify(int i, int run) {
        double sp = TunerSettings.SETPOINTS_RPM[i];
        double window = at(TunerSettings.WINDOW_RPM, i);
        Check c = new Check();
        c.rpm = sp;
        c.run = run;
        phase = "verify, " + speedLabel(i) + (run > 1 ? ", try " + run : "");
        detail = "";
        // Settle: from wherever it was into the window, up to VERIFY_SETTLE_MAX_S.
        coastDownTo(sp, window);
        hold(sp);
        double start = host.seconds();
        while (host.seconds() - start < TunerSettings.VERIFY_SETTLE_MAX_S) {
            tuneStep();
            if (host.seconds() - start > 0.3 && Math.abs(scoreRpm() - sp) <= window) {
                c.settleS = host.seconds() - start;
                break;
            }
        }
        runFor(0.5);
        Samples s = new Samples();
        recording = s;
        runFor(TunerSettings.HOLD_S);
        int holdEnd = s.n;
        c.hold = FlywheelMetrics.hold(s.rpm(), 0, holdEnd, sp, window);
        List<String> missed = new ArrayList<>();
        double meanTol = at(TunerSettings.MEAN_TOL_RPM, i);
        if (Double.isNaN(c.settleS)) missed.add(String.format(Locale.ROOT, "never reached the window in %.0f s", TunerSettings.VERIFY_SETTLE_MAX_S));
        if (Math.abs(c.hold.meanErrorRpm) > meanTol)
            missed.add(String.format(Locale.ROOT, "mean error %+.1f > +-%.0f rpm", c.hold.meanErrorRpm, meanTol));
        if (c.hold.inWindow < TunerSettings.MIN_IN_WINDOW)
            missed.add(String.format(Locale.ROOT, "%.0f %% in +-%.0f < %.0f %%", 100 * c.hold.inWindow, window, 100 * TunerSettings.MIN_IN_WINDOW));
        if (c.hold.peakToPeakRpm > at(TunerSettings.RIPPLE_MAX_RPM, i))
            missed.add(String.format(Locale.ROOT, "ripple %.0f > %.0f rpm", c.hold.peakToPeakRpm, at(TunerSettings.RIPPLE_MAX_RPM, i)));
        if (isShotSetpoint(sp)) {
            fireShot(TunerSettings.SHOT_CUT_S);
            runFor(TunerSettings.SHOT_CUT_S);
            int cutEnd = s.n;
            runFor(TunerSettings.TRIAL_RECOVER_S);
            c.recoveryS = FlywheelMetrics.recoveryS(s.t(), s.rpm(), cutEnd, s.n, sp, window);
            if (!(c.recoveryS <= TunerSettings.MAX_RECOVERY_S))
                missed.add(String.format(Locale.ROOT, "shot recovery %.2f > %.2f s", c.recoveryS, TunerSettings.MAX_RECOVERY_S));
        }
        if (i == mainIndex()) {
            int burstStart = s.n;
            for (int k = 0; k < TunerSettings.BURST_SHOTS; k++) {
                fireShot(TunerSettings.SHOT_CUT_S);
                runFor(TunerSettings.SHOT_CUT_S);
                if (k < TunerSettings.BURST_SHOTS - 1) runFor(Math.max(0.0, TunerSettings.BURST_SPACING_S - TunerSettings.SHOT_CUT_S));
            }
            int lastCutEnd = s.n;
            runFor(TunerSettings.TRIAL_RECOVER_S);
            c.burstMinRpm = FlywheelMetrics.min(s.rpm(), burstStart, s.n);
            c.burstRecoveryS = FlywheelMetrics.recoveryS(s.t(), s.rpm(), lastCutEnd, s.n, sp, window);
            if (!(c.burstRecoveryS <= TunerSettings.MAX_RECOVERY_S))
                missed.add(String.format(Locale.ROOT, "burst recovery %.2f > %.2f s", c.burstRecoveryS, TunerSettings.MAX_RECOVERY_S));
        }
        recording = null;
        c.pass = missed.isEmpty();
        c.missed = String.join("; ", missed);
        return c;
    }

    // ---- output ----

    /** The table of checks, one line per setpoint and run. */
    public static List<String> table(Result r) {
        List<String> out = new ArrayList<>();
        out.add("  rpm run  mean  std  p2p  in-win settle shot  burst(min/back)  result");
        for (Check c : r.checks) {
            out.add(String.format(Locale.ROOT, "%5.0f  %d  %+5.1f %4.1f %4.0f  %4.0f%%  %5.2f %5s  %s  %s",
                    c.rpm, c.run, c.hold.meanErrorRpm, c.hold.stdRpm, c.hold.peakToPeakRpm, 100 * c.hold.inWindow,
                    c.settleS, Double.isNaN(c.recoveryS) ? "-" : String.format(Locale.ROOT, "%.2f", c.recoveryS),
                    Double.isNaN(c.burstMinRpm) ? "      -        "
                            : String.format(Locale.ROOT, "%5.0f / %.2f s", c.burstMinRpm, c.burstRecoveryS),
                    c.pass ? "PASS" : "FAIL: " + c.missed));
        }
        return out;
    }

    /** Fills r.paste with plain Java statements that go between the PASTE lines of
     *  robot/RobotConstants.java (ShooterGains), so every line must be valid inside its static block. */
    private void pasteBlock(Result r, String dateLabel) {
        List<String> p = r.paste;
        p.add(String.format(Locale.ROOT, "// robot/RobotConstants.java (ShooterGains), %s: %s by Shooter Auto Tune (%s), battery %.2f V at the start;",
                field, r.pass ? "tuned and verified" : "NOT VERIFIED (FAIL), do not paste", dateLabel, r.startVolts));
        p.add(String.format(Locale.ROOT, "// feedforward sweep r2 %.4f, rms %.1f ticks/s; verified at %s rpm.",
                r.ff.r2, r.fitRmsTps, joined(TunerSettings.SETPOINTS_RPM, "%.0f")));
        p.add(String.format(Locale.ROOT, "%s.ffReferenceVoltage = %.1f;", field, cfg.ffReferenceVoltage));
        p.add(String.format(Locale.ROOT, "%s.ffReferenceMaxTicksPerSec = %.1f;", field, cfg.ffReferenceMaxTicksPerSec));
        p.add(String.format(Locale.ROOT, "%s.kF = %.3f;", field, cfg.kF));
        p.add(String.format(Locale.ROOT, "%s.kS = %.4f;", field, cfg.kS));
        p.add(String.format(Locale.ROOT, "%s.kP = %.6f;", field, cfg.kP));
        p.add(String.format(Locale.ROOT, "%s.kI = %.7f;", field, cfg.kI));
        p.add(String.format(Locale.ROOT, "%s.kD = %.7f;", field, cfg.kD));
        p.add(String.format(Locale.ROOT, "%s.bangBangRpm = %.0f;", field, cfg.bangBangRpm));
        p.add(String.format(Locale.ROOT, "%s.integralLimit = %.1f;", field, cfg.integralLimit));
        p.add(String.format(Locale.ROOT, "%s.derivativeAlpha = %.2f;", field, cfg.derivativeAlpha));
        p.add(String.format(Locale.ROOT, "%s.rpmFilterAlpha = %.2f;", field, cfg.rpmFilterAlpha));
        p.add(String.format(Locale.ROOT, "%s.powerSmoothingAlpha = %.2f;", field, cfg.powerSmoothingAlpha));
        p.add(String.format(Locale.ROOT, "%s.rpmTolerance = %.0f;", field, cfg.rpmTolerance));
        if (cfg.gainScheduleRpm != null) {
            p.add(String.format(Locale.ROOT, "%s.gainScheduleRpm = new double[] {%s};", field, joined(cfg.gainScheduleRpm, "%.1f")));
            p.add(String.format(Locale.ROOT, "%s.gainScheduleKp = new double[] {%s};", field, joined(cfg.gainScheduleKp, "%.6f")));
            p.add(String.format(Locale.ROOT, "%s.gainScheduleKi = new double[] {%s};", field, joined(cfg.gainScheduleKi, "%.7f")));
            p.add(String.format(Locale.ROOT, "%s.gainScheduleKd = new double[] {%s};", field, joined(cfg.gainScheduleKd, "%.7f")));
        }
    }

    /** The current working settings as paste-ready lines (manual mode). */
    public List<String> currentBlock(String label) {
        Result r = new Result();
        r.ff = new FlywheelMetrics.Feedforward(cfg.kS, cfg.ffReferenceMaxTicksPerSec, Double.NaN);
        r.startVolts = host.volts();
        pasteBlock(r, label);
        r.paste.set(0, String.format(Locale.ROOT, "// robot/RobotConstants.java (ShooterGains), %s: edited by hand in Shooter Auto Tune (%s), battery %.2f V.", field, label, r.startVolts));
        r.paste.remove(1);   // the line about the sweep, which did not run
        return r.paste;
    }

    private static String joined(double[] a, String fmt) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) b.append(", ");
            b.append(Double.isNaN(a[i]) ? "Double.NaN" : String.format(Locale.ROOT, fmt, a[i]));
        }
        return b.toString();
    }

    /** Copies every tuned setting from {@code from} into {@code to} (the robot's live Config). */
    public static void apply(ShooterController.Config from, ShooterController.Config to) {
        to.ffReferenceVoltage = from.ffReferenceVoltage;
        to.ffReferenceMaxTicksPerSec = from.ffReferenceMaxTicksPerSec;
        to.kF = from.kF;
        to.kS = from.kS;
        to.kP = from.kP;
        to.kI = from.kI;
        to.kD = from.kD;
        to.bangBangRpm = from.bangBangRpm;
        to.bangBangMinTargetRpm = from.bangBangMinTargetRpm;
        to.integralLimit = from.integralLimit;
        to.derivativeAlpha = from.derivativeAlpha;
        to.rpmFilterAlpha = from.rpmFilterAlpha;
        to.powerSmoothingAlpha = from.powerSmoothingAlpha;
        to.rpmTolerance = from.rpmTolerance;
        to.gainScheduleRpm = from.gainScheduleRpm == null ? null : from.gainScheduleRpm.clone();
        to.gainScheduleKp = from.gainScheduleKp == null ? null : from.gainScheduleKp.clone();
        to.gainScheduleKi = from.gainScheduleKi == null ? null : from.gainScheduleKi.clone();
        to.gainScheduleKd = from.gainScheduleKd == null ? null : from.gainScheduleKd.clone();
    }

    /** A full copy of a Config (the tuner works on a copy, never the robot's own). */
    public static ShooterController.Config copy(ShooterController.Config c) {
        ShooterController.Config d = new ShooterController.Config();
        d.label = c.label;
        d.ticksPerRev = c.ticksPerRev;
        d.targetRpm = c.targetRpm;
        d.allowReverse = c.allowReverse;
        apply(c, d);
        return d;
    }

    /** Growable sample arrays. */
    static final class Samples {
        private double[] t = new double[256], r = new double[256], p = new double[256];
        int n = 0;

        void add(double time, double rpm, double power) {
            if (n == t.length) {
                t = java.util.Arrays.copyOf(t, n * 2);
                r = java.util.Arrays.copyOf(r, n * 2);
                p = java.util.Arrays.copyOf(p, n * 2);
            }
            t[n] = time;
            r[n] = rpm;
            p[n] = power;
            n++;
        }

        double[] t() {
            return java.util.Arrays.copyOf(t, n);
        }

        double[] rpm() {
            return java.util.Arrays.copyOf(r, n);
        }

        double[] power() {
            return java.util.Arrays.copyOf(p, n);
        }
    }

    /** Rolling statistics for manual mode: the last {@code seconds} of score speed. */
    public FlywheelMetrics.Hold liveHold(double seconds, double windowRpm) {
        int last = (histStart + histCount - 1) % HIST;
        if (histCount < 3) return FlywheelMetrics.hold(new double[0], 0, 0, 0, windowRpm);
        // The score speed each loop recorded, over the last {@code seconds}.
        List<Double> rpms = new ArrayList<>();
        double now = histT[last];
        for (int k = histCount - 1; k >= 0; k--) {
            int idx = (histStart + k) % HIST;
            if (now - histT[idx] > seconds) break;
            rpms.add(histScore[idx]);
        }
        double[] a = new double[rpms.size()];
        for (int k = 0; k < a.length; k++) a[k] = rpms.get(k);
        return FlywheelMetrics.hold(a, 0, a.length, controller.getTargetRpm(), windowRpm);
    }
}
