package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.Robot;
import org.firstinspires.ftc.teamcode.statemachine.RobotStateMachine;

/**
 * Our autonomous: shoot the preloaded pollen, then strafe left, back up, and strafe left again.
 *
 * PLACE THE ROBOT FACING THE HIVE. The turret stays locked straight ahead and does not aim here.
 *
 * The path and its times come from our old auto, which drove by time instead of by distance.
 * The rebuilt robot will not travel the same distance in that time, so RETIME the constants below
 * on the field. Pedro Pathing paths can replace the timed moves once Pedro is tuned.
 *
 * loop() runs many times a second and must never wait. It does a little of the current step,
 * then moves to the next step when that one is finished.
 */
@Autonomous(name = "Autonomous Geetha", group = "Robot")
public class AutonomousGeetha extends OpMode {

    // CHECK all of these on the field.
    private static final double DRIVE_POWER = 0.5;
    private static final double PAUSE_S = 0.5;
    private static final double STRAFE_LEFT_S = 0.4;
    private static final double BACK_UP_S = 0.7;
    private static final double STRAFE_LEFT_AGAIN_S = 0.8;

    private enum Step { SHOOT, PAUSE, STRAFE_LEFT, BACK_UP, STRAFE_LEFT_AGAIN, DONE }

    private Robot robot;
    private RobotStateMachine stateMachine;
    private final RobotStateMachine.Inputs inputs = new RobotStateMachine.Inputs();

    private Step step = Step.SHOOT;
    private double stepStartS;
    private double lastLoopS;
    private boolean shootWasPressed = false;

    @Override
    public void init() {
        robot = new Robot(hardwareMap);
        stateMachine = new RobotStateMachine(robot);
        robot.turret.setAngleDeg(0);

        telemetry.addLine("Place the robot FACING THE HIVE: the turret does not aim in auto.");
        telemetry.addLine("Ready. Press Play.");
        telemetry.update();
    }

    @Override
    public void start() {
        lastLoopS = getRuntime();
        goTo(Step.SHOOT);
    }

    @Override
    public void loop() {
        double nowS = getRuntime();
        double dt = nowS - lastLoopS;
        lastLoopS = nowS;
        double stepTimeS = nowS - stepStartS;

        switch (step) {
            case SHOOT:
                // Press "Y" on the first loop only, because a second press would cancel it.
                // If the shooter has a fault the sequence stops (or never starts), so we drive anyway.
                inputs.shootPressed = !shootWasPressed;
                if (shootWasPressed && !stateMachine.sequence().running()) goTo(Step.PAUSE);
                shootWasPressed = true;
                break;

            case PAUSE:
                robot.drive.stop();
                if (stepTimeS >= PAUSE_S) goTo(Step.STRAFE_LEFT);
                break;

            case STRAFE_LEFT:
                strafeLeft();
                if (stepTimeS >= STRAFE_LEFT_S) goTo(Step.BACK_UP);
                break;

            case BACK_UP:
                robot.drive.drive(-DRIVE_POWER, 0, 0, 1.0);
                if (stepTimeS >= BACK_UP_S) goTo(Step.STRAFE_LEFT_AGAIN);
                break;

            case STRAFE_LEFT_AGAIN:
                strafeLeft();
                if (stepTimeS >= STRAFE_LEFT_AGAIN_S) goTo(Step.DONE);
                break;

            case DONE:
                stopEverything();
                break;
        }

        // Once we are done, nothing may switch a motor back on.
        if (step != Step.DONE) updateMechanisms(nowS, dt);
        showTelemetry();
    }

    @Override
    public void stop() {
        // robot is still null if init() failed, for example on a wrong configuration name.
        if (robot != null) stopEverything();
    }

    private void goTo(Step next) {
        step = next;
        stepStartS = getRuntime();
    }

    private void strafeLeft() {
        robot.drive.drive(0, -DRIVE_POWER, 0, 1.0);
    }

    /** The state machine decides what each mechanism should do, then the robot does it. */
    private void updateMechanisms(double nowS, double dt) {
        inputs.shootRpm = RobotConstants.Shooter.SHOOT_RPM;
        inputs.shooterOff = step != Step.SHOOT;   // no need to idle the flywheel after shooting
        inputs.nowS = nowS;
        stateMachine.update(inputs);
        robot.update(dt);
    }

    private void stopEverything() {
        stateMachine.stop();
        robot.stop();
    }

    private void showTelemetry() {
        telemetry.addData("Step", step);
        telemetry.addData("Shooter rpm", "%.0f of %.0f",
                robot.shooter.getCurrentRpm(), robot.shooter.getTargetRpm());
        if (robot.shooter.encoderFault()) {
            telemetry.addLine("SHOOTER FAULT: shooting skipped. Check the shooter encoder cable.");
        }
        telemetry.addLine("Turret locked straight ahead: the robot must face the hive.");
        telemetry.update();
    }
}
