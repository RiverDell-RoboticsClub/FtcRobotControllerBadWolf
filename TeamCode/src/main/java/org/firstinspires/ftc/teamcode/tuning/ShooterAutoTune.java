package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.teamcode.panels.PanelsSync;
import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;
import org.firstinspires.ftc.teamcode.subsystems.SecondShooterMotor;
import org.firstinspires.ftc.teamcode.subsystems.ShooterController;
import org.firstinspires.ftc.teamcode.tuning.shooter.FlywheelMetrics;
import org.firstinspires.ftc.teamcode.tuning.shooter.FlywheelTunerCore;
import org.firstinspires.ftc.teamcode.tuning.shooter.TunerSettings;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Finds the flywheel's gains by itself, then tests them. Ported from team 33950 (BioHORS).
 *
 * SAFETY FIRST. The flywheel starts as soon as you press PLAY and reaches full speed.
 *   - Robot on blocks, so the wheels are off the ground.
 *   - No pollen in the robot.
 *   - A fully charged battery. A low one gives wrong gains.
 *   - Hands, hair and sleeves clear of the shooter.
 *   - Run Hardware Check first: both shooter motors must push the flywheel the same way.
 *
 * STEPS
 *   1. INIT, check the list above, then press PLAY. The full tune runs by itself (2 to 6 minutes).
 *   2. Wait for PASS or FAIL on the Driver Station. B aborts.
 *   3. PASS: the new gains work right away, but only until the app restarts.
 *      To save them, paste the printed block into robot/RobotConstants.java (ShooterGains).
 *      The block is also in the robot log, under "ShooterAutoTune".
 *   4. FAIL: nothing changes. Read the reason, fix it, and press A to try again.
 *
 * GAMEPAD 1
 *   A                run the full tune again
 *   B                stop the flywheel, or abort a tune
 *   X                spin to the picked speed and hold it
 *   Y                while holding: a simulated shot (power off for a moment), shows the recovery time
 *   dpad up/down     pick the speed
 *   bumpers          pick a setting
 *   dpad left/right  make that setting smaller or bigger
 *   back             print the paste block for the settings on screen
 *
 * The search itself is in tuning/shooter/FlywheelTunerCore. This file is only buttons and screen.
 */
@TeleOp(name = "Shooter Auto Tune", group = "Tuning")
public class ShooterAutoTune extends LinearOpMode {

    private static final String LOG_TAG = "ShooterAutoTune";

    /** The settings the bumpers step through. */
    private static final String[] SETTINGS = {"kP", "kI", "kD", "kF", "kS", "rpmFilterAlpha",
            "derivativeAlpha", "powerSmoothingAlpha", "integralLimit", "rpmTolerance", "bangBangRpm"};

    private final ElapsedTime clock = new ElapsedTime();
    private VoltageSensor battery;
    private DcMotorEx first;
    private SecondShooterMotor second;
    private FlywheelTunerCore core;

    private int speedIndex;
    private int settingIndex = 0;
    private boolean holding = false;
    private boolean tuning = false;
    private boolean abortRequested = false;

    private double lastLoopS = 0.0;
    private double shotEndS = Double.NaN;
    private double recoveryS = Double.NaN;
    private String editNote = "";
    private List<String> lastLines = new ArrayList<>();

    @Override
    public void runOpMode() {
        setUpHardware();
        while (opModeInInit()) {
            showInit();
            idle();
        }
        if (isStopRequested()) return;   // no motor has been powered yet

        clock.reset();
        try {
            runAutoTune();
            while (opModeIsActive()) {
                handleButtons();
                if (holding) core.hold(selectedRpm());
                core.step();   // writes shooter, then calls TunerHost.loop() below
            }
        } finally {
            // Runs on STOP and on a crash: never leave the flywheel powered.
            second.stop();
            first.setPower(0.0);
        }
    }

    private void setUpHardware() {
        PanelsSync.sync();
        TunerSettings.useShootingSpeed();
        battery = hardwareMap.voltageSensor.iterator().next();

        first = hardwareMap.get(DcMotorEx.class, RobotConstants.Names.SHOOTER);
        DcMotorEx secondMotor = hardwareMap.get(DcMotorEx.class, RobotConstants.Names.SHOOTER_2);
        first.setDirection(RobotConstants.Shooter.SHOOTER_DIRECTION);
        secondMotor.setDirection(RobotConstants.Shooter.SHOOTER_2_DIRECTION);
        second = new SecondShooterMotor(first, secondMotor, ShooterGains.SHOOTER.ticksPerRev);

        // Tune a copy, so a failed tune cannot change the robot's own gains.
        ShooterController.Config work = FlywheelTunerCore.copy(ShooterGains.SHOOTER);
        work.label = "Shooter (tuner)";
        work.allowReverse = false;   // never drive the flywheel backwards
        core = new FlywheelTunerCore(first, work, new TunerHost(), "SHOOTER");
        speedIndex = closestSpeedIndex(TunerSettings.TUNE_TARGET_RPM);
    }

    // ----- The tune -----

    private void runAutoTune() {
        if (second.fault()) return;   // the motors fight: show() says how to fix it
        holding = false;
        tuning = true;
        abortRequested = false;
        editNote = "";
        gamepad1.resetEdgeDetection();   // forget old presses, so only a new B aborts

        FlywheelTunerCore.Result result = core.autoTune(today());

        second.stop();   // the core has stopped the first motor
        tuning = false;
        gamepad1.resetEdgeDetection();   // buttons pressed during the tune must not act now
        lastLines = finishTune(result);
        log(result.report);
        log(lastLines);
    }

    /** Keeps the new gains on PASS, puts the old ones back otherwise. Returns the lines to show. */
    private List<String> finishTune(FlywheelTunerCore.Result result) {
        List<String> lines = new ArrayList<>();
        if (result.pass) {
            PanelsSync.sync();   // first, so nothing typed during the tune replaces its result
            FlywheelTunerCore.apply(core.config(), ShooterGains.SHOOTER);
            PanelsSync.sync();   // show the new gains in Panels
        } else {
            FlywheelTunerCore.apply(ShooterGains.SHOOTER, core.config());
        }
        if (result.aborted) {
            lines.add("ABORTED: nothing applied.");
            return lines;
        }

        lines.add("RESULT: " + (result.pass ? "PASS" : "FAIL: " + result.failure));
        lines.addAll(FlywheelTunerCore.table(result));
        if (result.pass) {
            for (String line : result.report) if (line.startsWith("WARNING")) lines.add(line);
            lines.add("APPLIED LIVE: TeleOp uses these gains until the app restarts.");
            lines.add("NOT SAVED until you paste this block into robot/RobotConstants.java (ShooterGains):");
        } else {
            lines.add("NOT APPLIED: the robot keeps its old gains.");
            // The measurements, so a photo of the screen is enough to see what went wrong.
            lines.addAll(result.report.subList(0, Math.min(14, result.report.size())));
        }
        lines.addAll(result.paste);
        return lines;
    }

    /** What the tuner core needs from this OpMode. The core calls loop() once every control loop. */
    private final class TunerHost implements FlywheelTunerCore.Host {
        @Override
        public boolean keepGoing() {
            return opModeIsActive() && !abortRequested;
        }

        @Override
        public void loop(FlywheelTunerCore tunerCore) {
            driveSecondMotor();
            if (tuning && gamepad1.bWasPressed()) abortRequested = true;
            show();
            idle();
        }

        @Override
        public double seconds() {
            return clock.seconds();
        }

        @Override
        public double volts() {
            return battery.getVoltage();
        }
    }

    /** shooter2 copies the power the core just gave shooter. Stops everything if the two fight. */
    private void driveSecondMotor() {
        double now = clock.seconds();
        second.update(first.getPower(), now - lastLoopS);
        lastLoopS = now;
        if (second.fault()) {
            abortRequested = true;       // ends a running tune
            if (holding) stopFlywheel();
        }
    }

    private void stopFlywheel() {
        holding = false;
        core.stop();
        second.stop();
    }

    // ----- Buttons -----

    private void handleButtons() {
        if (gamepad1.dpadUpWasPressed()) {
            speedIndex = Math.min(TunerSettings.SETPOINTS_RPM.length - 1, speedIndex + 1);
        }
        if (gamepad1.dpadDownWasPressed()) speedIndex = Math.max(0, speedIndex - 1);

        if (gamepad1.rightBumperWasPressed()) settingIndex = (settingIndex + 1) % SETTINGS.length;
        if (gamepad1.leftBumperWasPressed()) {
            settingIndex = (settingIndex + SETTINGS.length - 1) % SETTINGS.length;
        }
        if (gamepad1.dpadRightWasPressed()) changeSetting(+1);
        if (gamepad1.dpadLeftWasPressed()) changeSetting(-1);

        if (gamepad1.xWasPressed() && !second.fault()) holding = true;
        if (gamepad1.yWasPressed() && holding) simulateShot();
        if (gamepad1.backWasPressed()) {
            lastLines = core.currentBlock(today());
            log(lastLines);
        }
        if (gamepad1.bWasPressed()) stopFlywheel();
        if (gamepad1.aWasPressed()) runAutoTune();
    }

    /** Cuts the power for a moment: the flywheel slows down like it does when pollen goes through. */
    private void simulateShot() {
        core.fireShot(TunerSettings.SHOT_CUT_S);
        shotEndS = clock.seconds() + TunerSettings.SHOT_CUT_S;
        recoveryS = Double.NaN;
    }

    // ----- Editing a setting by hand -----

    /** One press: direction is +1 for bigger, -1 for smaller. */
    private void changeSetting(int direction) {
        ShooterController.Config config = core.config();
        String name = SETTINGS[settingIndex];
        double old = getSetting(config, name);
        switch (name) {
            case "kP":
            case "kI":
            case "kD":
                setSetting(config, name, changedGain(name, old, direction));
                // The schedule would override the gain just edited, so switch it off.
                config.gainScheduleRpm = null;
                editNote = "Edited by hand: the same kP, kI, kD are now used at every speed";
                break;
            case "kF":
                setSetting(config, name, old + 0.01 * direction);
                break;
            case "kS":
                setSetting(config, name, Math.max(0.0, old + 0.005 * direction));
                break;
            case "integralLimit":
                setSetting(config, name, Math.max(0.0, old + 10.0 * direction));
                break;
            case "bangBangRpm":
                setSetting(config, name, Math.max(0.0, old + 25.0 * direction));
                break;
            case "rpmTolerance":
                setSetting(config, name, Math.max(5.0, old + 5.0 * direction));
                break;
            default:   // the three filter alphas: 1 = no filtering, and 0 would freeze the filter
                setSetting(config, name, Math.max(0.05, Math.min(1.0, old + 0.05 * direction)));
                break;
        }
    }

    /** kP, kI and kD change by 10 percent. From 0 that would do nothing, so start at a small value. */
    private static double changedGain(String name, double old, int direction) {
        if (old != 0.0) return direction > 0 ? old * 1.1 : old / 1.1;
        if (direction < 0) return 0.0;
        if (name.equals("kP")) return 0.00005;
        if (name.equals("kI")) return 0.00002;
        return 0.0000005;
    }

    private static double getSetting(ShooterController.Config config, String name) {
        switch (name) {
            case "kP": return config.kP;
            case "kI": return config.kI;
            case "kD": return config.kD;
            case "kF": return config.kF;
            case "kS": return config.kS;
            case "rpmFilterAlpha": return config.rpmFilterAlpha;
            case "derivativeAlpha": return config.derivativeAlpha;
            case "powerSmoothingAlpha": return config.powerSmoothingAlpha;
            case "integralLimit": return config.integralLimit;
            case "rpmTolerance": return config.rpmTolerance;
            default: return config.bangBangRpm;
        }
    }

    private static void setSetting(ShooterController.Config config, String name, double value) {
        switch (name) {
            case "kP": config.kP = value; break;
            case "kI": config.kI = value; break;
            case "kD": config.kD = value; break;
            case "kF": config.kF = value; break;
            case "kS": config.kS = value; break;
            case "rpmFilterAlpha": config.rpmFilterAlpha = value; break;
            case "derivativeAlpha": config.derivativeAlpha = value; break;
            case "powerSmoothingAlpha": config.powerSmoothingAlpha = value; break;
            case "integralLimit": config.integralLimit = value; break;
            case "rpmTolerance": config.rpmTolerance = value; break;
            default: config.bangBangRpm = value; break;
        }
    }

    // ----- Driver Station screen -----

    private void showInit() {
        telemetry.addLine("SHOOTER AUTO TUNE: THE FLYWHEEL STARTS AT PLAY");
        telemetry.addLine("Robot on blocks, NO pollen, charged battery, hands clear.");
        telemetry.addData("Battery", "%.2f V", battery.getVoltage());
        telemetry.addLine("PLAY runs the full tune by itself, 2 to 6 minutes. B aborts.");
        telemetry.update();
    }

    private void show() {
        if (second.fault()) {
            telemetry.addLine("STOPPED: shooter and shooter2 FIGHT, or shooter's encoder is unplugged.");
            telemetry.addLine("Check the wires and SHOOTER_2_DIRECTION in RobotConstants, then INIT again.");
        }
        if (core.controller().encoderFault()) {
            telemetry.addLine("FAULT: the shooter encoder is not reading. Check its cable, then INIT again.");
        }
        if (tuning) {
            showProgress();
        } else {
            showControls();
        }
        showFlywheel();
        if (holding) showHold();
        showSettings();
        for (String line : lastLines) telemetry.addLine(line);
        telemetry.update();
    }

    private void showProgress() {
        telemetry.addLine("TUNING: " + core.phase() + " " + core.detail());
        double left = core.etaS();
        telemetry.addData("Progress", "%.0f %%, about %s left", 100 * core.progress(),
                Double.isNaN(left) ? "?" : String.format(Locale.ROOT, "%.0f s", left));
        telemetry.addLine("B = abort");
    }

    private void showControls() {
        telemetry.addLine("A full tune | X hold | Y shot | B stop | dpad up/down speed");
        telemetry.addLine("bumpers pick setting | dpad left/right change it | back print block");
        telemetry.addData("Picked speed", "%.0f rpm %s", selectedRpm(), holding ? "(HOLDING)" : "(X to spin)");
    }

    private void showFlywheel() {
        ShooterController controller = core.controller();
        telemetry.addData("Speed", "%.0f / %.0f rpm (averaged %.0f)",
                controller.getCurrentRpm(), controller.getTargetRpm(), core.scoreRpm());
        telemetry.addData("Power", "%.2f", first.getPower());
        telemetry.addData("Battery", "%.2f V", battery.getVoltage());
    }

    private void showHold() {
        double window = selectedWindowRpm();
        updateRecovery(window);
        FlywheelMetrics.Hold hold = core.liveHold(2.0, window);
        telemetry.addData("Last 2 s", "mean error %+.1f, ripple %.0f rpm, %.0f %% within %.0f rpm",
                hold.meanErrorRpm, hold.peakToPeakRpm, 100 * hold.inWindow, window);
        telemetry.addData("Shot recovery",
                Double.isNaN(recoveryS) ? "-" : String.format(Locale.ROOT, "%.2f s", recoveryS));
    }

    /** After a simulated shot, saves how long the speed took to come back. */
    private void updateRecovery(double windowRpm) {
        double now = clock.seconds();
        boolean waiting = !Double.isNaN(shotEndS) && now >= shotEndS && Double.isNaN(recoveryS);
        double error = Math.abs(core.scoreRpm() - core.controller().getTargetRpm());
        if (waiting && error <= windowRpm) recoveryS = now - shotEndS;
    }

    private void showSettings() {
        ShooterController.Config config = core.config();
        String name = SETTINGS[settingIndex];
        telemetry.addData("Editing", "%s = %.7f", name, getSetting(config, name));
        telemetry.addData("Gains", "kP %.6f kI %.7f kD %.7f kF %.2f kS %.4f bang-bang %.0f rpm%s",
                config.kP, config.kI, config.kD, config.kF, config.kS, config.bangBangRpm,
                config.gainScheduleRpm == null ? "" : " (gains change with speed)");
        if (!editNote.isEmpty()) telemetry.addLine(editNote);
    }

    // ----- Helpers -----

    private double selectedRpm() {
        return TunerSettings.SETPOINTS_RPM[speedIndex];
    }

    /** How close to the picked speed counts as "at speed", rpm. */
    private double selectedWindowRpm() {
        int last = TunerSettings.WINDOW_RPM.length - 1;
        return TunerSettings.WINDOW_RPM[Math.min(speedIndex, last)];
    }

    private static int closestSpeedIndex(double rpm) {
        double[] speeds = TunerSettings.SETPOINTS_RPM;
        int best = 0;
        for (int i = 1; i < speeds.length; i++) {
            if (Math.abs(speeds[i] - rpm) < Math.abs(speeds[best] - rpm)) best = i;
        }
        return best;
    }

    private static void log(List<String> lines) {
        for (String line : lines) RobotLog.ii(LOG_TAG, line);
    }

    /** Today's date, for the paste block's comment. */
    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
    }
}
