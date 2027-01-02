package org.firstinspires.ftc.teamcode.tuning.shooter;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;

/**
 * The shooter tuner's settings: which speeds it tunes, what it tries, and what counts as a pass.
 * Ported from team 33950 (BioHORS). FlywheelTunerCore reads them; the defaults should be fine.
 * Speeds are flywheel rpm, times are seconds, powers are 0 to 1.
 */
public final class TunerSettings {

    private TunerSettings() {
    }

    // ===== Where it tunes =====
    /**
     * The speeds it tunes and verifies, rpm, smallest first: a slow one and the shooting speed.
     * Speeds between them get gains blended between them.
     *
     * Our idle speed is between the two, so it gets blended gains. Do not add a very slow speed such
     * as 100 here: 33950 found that the wheel sticks and breaks free that slowly, and the tune fails.
     *
     * If you add a speed, add a value to WINDOW_RPM, MEAN_TOL_RPM and RIPPLE_MAX_RPM too.
     */
    public static double[] SETPOINTS_RPM = {500.0, RobotConstants.Shooter.SHOOT_RPM};
    /** The main speed. Its gains become the plain kP / kI / kD, and it gets the 3-shot burst test. */
    public static double TUNE_TARGET_RPM = RobotConstants.Shooter.SHOOT_RPM;
    /** Speeds at which the verification also takes a pretend shot (a short power cut). */
    public static double[] SHOT_SETPOINTS_RPM = {RobotConstants.Shooter.SHOOT_RPM};

    /** Tune for the shooting speed as it is now: it may have been changed in Panels. */
    public static void useShootingSpeed() {
        double rpm = RobotConstants.Shooter.SHOOT_RPM;
        SETPOINTS_RPM[SETPOINTS_RPM.length - 1] = rpm;
        TUNE_TARGET_RPM = rpm;
        SHOT_SETPOINTS_RPM = new double[] {rpm};
    }

    // ===== Safety =====
    /** No tune below this battery voltage: a sagging battery spoils the feedforward. */
    public static double MIN_BATTERY_V = 11.5;

    // ===== Time: usually 2 to 3 minutes, never over 6 =====
    // Generous on purpose: this flywheel spins up slowly, and the old limits
    // (85 s search / 118 s total, 5 s to reach a speed) made the tune fail
    // before the wheel ever got to RPM. A slow tune that finishes beats a
    // fast one that fails.
    /** The searches stop here with the best so far, seconds from the start, not counting the time
     *  spent waiting for the wheel to slow down. */
    public static double SEARCH_BUDGET_S = 150.0;
    /** The tune ends here no matter what, as a FAIL. */
    public static double MAX_TUNE_S = 360.0;

    // ===== Feedforward sweep =====
    /**
     * The fixed powers it runs at, smallest first. It stops climbing once the wheel is SWEEP_PAST
     * times faster than the fastest speed we tune. Full power is only used if the wheel needs it:
     * that is where the battery sags and a belt slips, and we never hold a speed there.
     */
    public static double[] SWEEP_POWERS = {0.15, 0.25, 0.35, 0.45, 0.55, 0.65, 0.75, 0.85, 1.0};
    public static double SWEEP_PAST = 1.15;
    /** "Settled" = the mean speed of the newer half of this window is within SETTLE_DRIFT (a share)
     *  of the older half. Means, because single readings jump by about 43 rpm. */
    public static double SETTLE_WINDOW_S = 0.6;
    public static double SETTLE_DRIFT = 0.003;
    /** ... or within this many ticks per second, for slow points. */
    public static double SETTLE_FLOOR_TPS = 3.0;
    public static double SETTLE_MIN_S = 0.8;
    /** It must stay settled this long: noise can make the two halves match for a moment. */
    public static double SETTLE_STAY_S = 0.2;
    public static double SETTLE_MAX_S = 10.0;
    /** At SETTLE_MAX_S a drift up to this share is accepted. More fails the tune. */
    public static double SETTLE_DRIFT_MAX = 0.02;
    /** How straight the power against speed line should be (r squared, 1 = perfect). Less gives a
     *  warning and the tune goes on, because the verification at the end is the real test. */
    public static double FIT_MIN_R2 = 0.98;
    /** Less than this is not a line at all, so the tune stops: a slipping belt or a loose flywheel. */
    public static double FIT_HOPELESS_R2 = 0.85;

    // ===== Measuring speed for scoring (see FlywheelTunerCore.scoreRpm) =====
    /** Averaging window for targets of WINDOW_SLOW_BELOW_RPM and up. */
    public static double SCORE_WINDOW_S = 0.1;
    /** Averaging window for slower targets. Over 0.25 s one encoder tick is about 8.6 rpm. */
    public static double SCORE_WINDOW_SLOW_S = 0.25;
    public static double WINDOW_SLOW_BELOW_RPM = 1000.0;

    // ===== Search =====
    /** kP values to try, smallest first, written as kP x (top speed in rpm at 12 V). That way the
     *  same list suits a fast or a slow flywheel. */
    public static double[] LOOP_GAINS = {4.0, 8.0, 16.0, 32.0, 48.0, 64.0, 96.0, 128.0};
    /** The highest kP that scores within this many seconds of the best is taken. */
    public static double KP_SCORE_SLACK_S = 0.08;
    /** The chosen kP is lowered to this share, for safety. */
    public static double KP_MARGIN = 0.85;
    /** kD values to try, as kD = kP x this, seconds. */
    public static double[] KD_TAUS_S = {0.01, 0.02};
    /** A kD is kept only if it cuts the ripple by at least this share. */
    public static double KD_MIN_RIPPLE_GAIN = 0.10;
    /** kI values to try, as kI = kP x this, smallest first. */
    public static double[] KI_RATES = {0.5, 1.0, 2.0, 4.0};
    /** kI is tried only if the mean error is over this share of the speed's MEAN_TOL_RPM. */
    public static double KI_IF_MEAN_TOL_SHARE = 0.5;
    /** The integral may add at most this much power (integralLimit = this / kI). */
    public static double INTEGRAL_MAX_POWER = 0.1;
    /** While searching, ripple must be under this share of RIPPLE_MAX_RPM, so the chosen gains pass
     *  the verification with room to spare. */
    public static double SEARCH_RIPPLE_SHARE = 0.8;
    /** A trial's score is its recovery time plus this many seconds for ripple at the pass limit, so
     *  a calm setting beats a slightly faster, shaky one. Lower is better. */
    public static double RIPPLE_SCORE_S = 0.5;
    /** The kP search stops after this many passes in a row that do not beat the best. */
    public static int KP_STOP_AFTER_NO_GAIN = 3;
    /** Rejected: overshoot over this share of the target (or over the speed's window, if bigger). */
    public static double MAX_OVERSHOOT = 0.03;
    /** Rejected: this many full swings from one side of the window to the other. */
    public static int OSCILLATION_SWINGS = 3;

    // ===== One trial: a pretend shot at speed, the recovery, then a steady hold =====
    /** A pretend shot is the power cut for this long. */
    public static double SHOT_CUT_S = 0.15;
    public static double TRIAL_RECOVER_S = 0.9;
    public static double TRIAL_HOLD_S = 1.0;
    /** The longest wait for the wheel to reach a speed before a trial. */
    public static double ARRIVE_MAX_S = 12.0;
    /** ... and when it has to slow down. Nothing brakes the wheel, so a heavy one coasts for long. */
    public static double COAST_MAX_S = 40.0;

    // ===== Bang-bang =====
    /** Bands to try, rpm below the target, narrowest first. Do not go down to 50: that is about one
     *  43 rpm step of the hub's velocity, so full power would flicker on and off. */
    public static double[] BANG_BANG_RPMS = {100.0, 150.0, 250.0, 400.0};
    /** Each spin-up starts from this share of the shooting speed and is watched for BANG_STEP_S. */
    public static double BANG_FROM_SHARE = 0.5;
    public static double BANG_STEP_S = 4.0;
    /** A wider band must settle at least this much sooner to replace a narrower one. */
    public static double BANG_MIN_GAIN_S = 0.03;

    // ===== Pass limits (verification) =====
    // The next three have one value per speed, in the same order as SETPOINTS_RPM.
    /** The speed must stay within + or - this many rpm. */
    public static double[] WINDOW_RPM = {30.0, 50.0};
    /** The mean error allowed, rpm. */
    public static double[] MEAN_TOL_RPM = {15.0, 15.0};
    /** The ripple allowed: highest minus lowest speed, rpm. */
    public static double[] RIPPLE_MAX_RPM = {60.0, 60.0};
    /** Share of the hold that must be inside the window. */
    public static double MIN_IN_WINDOW = 0.95;
    /** Longest a shot may take to be back in the window. */
    public static double MAX_RECOVERY_S = 0.8;
    /** How long the verification holds each speed. */
    public static double HOLD_S = 3.0;
    /** Longest the verification waits for the wheel to reach the speed's window
     *  before it starts measuring. Was a hard-coded 4 s in FlywheelTunerCore,
     *  which this flywheel could not spin up inside, so verification failed
     *  with "never reached the window" even with good gains. */
    public static double VERIFY_SETTLE_MAX_S = 12.0;
    /** A speed that misses is tried again with its gains times RETRY_BACKOFF, up to VERIFY_TRIES
     *  tries in all, and only with VERIFY_RETRY_NEEDS_S left before MAX_TUNE_S. */
    public static int VERIFY_TRIES = 5;
    public static double RETRY_BACKOFF = 0.7;
    public static double VERIFY_RETRY_NEEDS_S = 30.0;
    /** The burst at TUNE_TARGET_RPM: this many shots, this far apart. */
    public static int BURST_SHOTS = 3;
    public static double BURST_SPACING_S = 0.4;

    /** The value for speed number {@code i} in a one-per-speed table (its last value if too short). */
    static double at(double[] table, int i) {
        return table[Math.min(i, table.length - 1)];
    }
}
