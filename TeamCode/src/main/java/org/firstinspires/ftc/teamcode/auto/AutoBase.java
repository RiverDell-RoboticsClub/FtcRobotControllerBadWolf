package org.firstinspires.ftc.teamcode.auto;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.aim.ShotTable;
import org.firstinspires.ftc.teamcode.robot.Robot;
import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.statemachine.RobotStateMachine;
import org.firstinspires.ftc.teamcode.statemachine.TurretStateMachine;

/**
 * Everything an autonomous can do, one function per action. To make an auto:
 *
 * <pre>
 *   {@literal @}Autonomous(name = "My Auto")
 *   public class MyAuto extends AutoBase {
 *       {@literal @}Override
 *       public void runAuto() {
 *           shoot();
 *           driveForward(0.5);
 *           intakeFor(1.0);
 *       }
 *   }
 * </pre>
 *
 * The actions run from top to bottom. Each one finishes before the next one starts.
 * This class drives by TIME. To drive to positions on the field, extend PedroAutoBase instead.
 *
 * NEVER use sleep() in an auto: it freezes the shooter and turret. Use waitSeconds().
 */
public abstract class AutoBase extends LinearOpMode {

    protected Robot robot;
    protected Alliance alliance = Alliance.RED;

    private RobotStateMachine robotStates;
    private TurretStateMachine turretStates;
    private final RobotStateMachine.Inputs inputs = new RobotStateMachine.Inputs();
    private double lastLoopS;

    /** Write your auto here: a list of actions. */
    public abstract void runAuto();

    // ----- Actions: shooting -----

    /** Aims, spins up, shoots everything, and stops. The same as pressing Y. */
    public void shoot() {
        waitForTurret();
        inputs.shooterOff = false;
        inputs.shootPressed = true;
        loopOnce();   // the "press" lasts for one loop
        // With a shooter fault the sequence never starts, so the auto just carries on.
        while (running() && robotStates.sequence().running()) loopOnce();
    }

    /** Stops the flywheel instead of idling it. shoot() switches it back on. */
    public void shooterOff() {
        inputs.shooterOff = true;
    }

    // ----- Actions: intake -----

    /** Starts the intake and carries on, so you can drive while collecting. */
    public void startIntake() {
        inputs.outtake = false;
        inputs.intake = true;
    }

    /** Stops the intake (or outtake). */
    public void stopIntake() {
        inputs.intake = false;
        inputs.outtake = false;
    }

    /** Collects for this long, then stops. */
    public void intakeFor(double seconds) {
        startIntake();
        waitSeconds(seconds);
        stopIntake();
    }

    /** Pushes pollen back out for this long, then stops. */
    public void outtakeFor(double seconds) {
        inputs.intake = false;
        inputs.outtake = true;
        waitSeconds(seconds);
        stopIntake();
    }

    // ----- Actions: gate, flower bar and turret -----

    /** shoot() opens and closes the gate by itself. These two are only for special cases. */
    public void openGate() {
        inputs.gateOpen = true;
    }

    public void closeGate() {
        inputs.gateOpen = false;
    }

    public void flowerBarDown() {
        robot.flowerBar.setDown(true);
    }

    public void flowerBarUp() {
        robot.flowerBar.setDown(false);
    }

    /** Locks the turret straight ahead. */
    public void turretForward() {
        if (!turretStates.manual()) turretStates.toggleManual();
    }

    /** Lets the turret aim at our hive. Only works in a PedroAutoBase, which knows where we are. */
    public void turretAim() {
        if (turretStates.manual()) turretStates.toggleManual();
    }

    // ----- Actions: driving by time -----

    public void driveForward(double seconds) {
        driveFor(RobotConstants.Auto.DRIVE_POWER, 0, 0, seconds);
    }

    public void driveBackward(double seconds) {
        driveFor(-RobotConstants.Auto.DRIVE_POWER, 0, 0, seconds);
    }

    public void strafeLeft(double seconds) {
        driveFor(0, -RobotConstants.Auto.DRIVE_POWER, 0, seconds);
    }

    public void strafeRight(double seconds) {
        driveFor(0, RobotConstants.Auto.DRIVE_POWER, 0, seconds);
    }

    /** Turns left on the spot, like a steering wheel to the left. */
    public void turnLeft(double seconds) {
        driveFor(0, 0, -RobotConstants.Auto.DRIVE_POWER, seconds);
    }

    public void turnRight(double seconds) {
        driveFor(0, 0, RobotConstants.Auto.DRIVE_POWER, seconds);
    }

    /** Waits, while the shooter, turret and servos keep working. */
    public void waitSeconds(double seconds) {
        double endS = nowS() + seconds;
        while (running() && nowS() < endS) loopOnce();
    }

    // ----- How it works. You do not need to change anything below here. -----

    @Override
    public final void runOpMode() {
        setUp();
        while (opModeInInit()) {
            chooseAlliance();
            telemetry.addData("Alliance", "%s (dpad left RED, dpad right BLUE)", alliance);
            showInitHelp();
            telemetry.update();
            idle();
        }
        try {
            lastLoopS = nowS();
            if (running()) runAuto();
        } finally {
            // Runs at the end, on STOP, and after an error: never leave a motor on.
            stopDriving();
            robot.stop();
        }
    }

    void setUp() {
        robot = new Robot(hardwareMap);
        robotStates = new RobotStateMachine(robot);
        turretStates = new TurretStateMachine(robot.turret);
    }

    /** One loop of the whole robot. Every action calls this again and again until it is finished. */
    final void loopOnce() {
        double now = nowS();
        double dt = now - lastLoopS;
        lastLoopS = now;

        updateDriving();
        turretStates.update(pose(), 0, 0, alliance, now);
        inputs.shootRpm = RobotConstants.Shooter.SHOOT_RPM;
        if (RobotConstants.Shooter.SHOT_TABLE_ENABLED) {
            inputs.shootRpm = ShotTable.rpmAt(turretStates.distanceIn());
            robot.hood.setAngleDeg(ShotTable.hoodDegAt(turretStates.distanceIn()));
        }
        inputs.nowS = now;
        robotStates.update(inputs);
        inputs.shootPressed = false;
        robot.update(dt);
        showTelemetry();
    }

    private void waitForTurret() {
        double endS = nowS() + RobotConstants.Auto.AIM_TIMEOUT_S;
        loopOnce();   // gives the turret its newest angle before we ask if it is there
        while (running() && !robot.turret.isOnTarget() && nowS() < endS) loopOnce();
    }

    private void driveFor(double forward, double strafeRight, double turnRight, double seconds) {
        if (!running()) return;
        drive(forward, strafeRight, turnRight);
        waitSeconds(seconds);
        stopDriving();
    }

    private void chooseAlliance() {
        if (gamepad1.dpad_left) alliance = Alliance.RED;
        if (gamepad1.dpad_right) alliance = Alliance.BLUE;
    }

    private void showTelemetry() {
        telemetry.addData("Robot", robotStates.state());
        telemetry.addData("Shooter", "%.0f of %.0f rpm",
                robot.shooter.getCurrentRpm(), robot.shooter.getTargetRpm());
        telemetry.addData("Turret", "%s, %.0f deg", turretStates.state(), robot.turret.estimatedAngleDeg());
        if (robot.shooter.encoderFault()) {
            telemetry.addLine("SHOOTER FAULT: shooting skipped. Check the shooter encoder cable.");
        }
        telemetry.update();
    }

    // PedroAutoBase replaces these five, because Pedro Pathing has its own way to drive.

    void showInitHelp() {
        telemetry.addLine("Place the robot FACING THE HIVE: the turret does not aim in this auto.");
    }

    void drive(double forward, double strafeRight, double turnRight) {
        robot.drive.drive(forward, strafeRight, turnRight, 1.0);
    }

    void stopDriving() {
        robot.drive.stop();
    }

    void updateDriving() { }

    /** Where the robot is, or null when we do not know. Without it the turret points straight ahead. */
    Pose pose() {
        return null;
    }

    // The tests replace these two with a pretend clock.

    boolean running() {
        return opModeIsActive();
    }

    double nowS() {
        return getRuntime();
    }
}
