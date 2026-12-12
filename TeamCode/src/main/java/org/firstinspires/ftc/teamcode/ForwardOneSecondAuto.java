package org.firstinspires.ftc.teamcode;

import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;

import java.util.ArrayList;
import java.util.List;

/**
 * Simplest possible autonomous: drive straight forward for 1 second, then stop.
 *
 * HOW IT WORKS:
 *   1. INIT: grab the four drive motors from the hardware map and set their
 *      directions (same names/directions as TeleOpBadWolf — if TeleOp drives
 *      straight, this drives straight).
 *   2. Wait for the driver to press START.
 *   3. Set drive power forward and hold it for DRIVE_SECONDS.
 *   4. Set power to 0. Done.
 *
 * TO CHANGE IT:
 *   - Drive longer/shorter: edit DRIVE_SECONDS.
 *   - Drive faster/slower: edit DRIVE_POWER (0..1; 0.5 = half power).
 *     Full power for 1 second goes surprisingly far — start at 0.5.
 *   - Drive backward instead: make DRIVE_POWER negative.
 *
 * NOTE: this is open-loop (timed power, no encoders/odometry), so the exact
 * distance varies with battery voltage. Fine for a first auto / leaving the
 * starting line; use Pedro Pathing when distance has to be exact.
 */
@Autonomous(name = "Forward 1 Second", group = "Robot")
public class ForwardOneSecondAuto extends LinearOpMode {

    // ===== CHANGE THESE =====
    private static final double DRIVE_POWER = 0.5;   // 0..1, negative = backward
    private static final double DRIVE_SECONDS = 1.0; // how long to drive

    private final List<DcMotor> wheel_motors = new ArrayList<>();

    @Override
    public void runOpMode() {
        // Same motor names as TeleOpBadWolf. These must match the robot
        // configuration on the Control Hub exactly, or INIT will error.
        DcMotor frontLeftMotor = hardwareMap.get(DcMotor.class, "frontLeft");
        DcMotor backLeftMotor = hardwareMap.get(DcMotor.class, "backLeft");
        DcMotor frontRightMotor = hardwareMap.get(DcMotor.class, "frontRight");
        DcMotor backRightMotor = hardwareMap.get(DcMotor.class, "backRight");

        // Same directions as TeleOpBadWolf, so "forward" here is the same
        // forward the driver gets. (AutonomousGeetha has different directions
        // set — one of the two is wrong; TeleOp is the one that's been driven.)
        frontLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        frontRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);

        // MyTeamUtil.drive() expects the wheels in this order:
        // front-left, back-left, front-right, back-right.
        wheel_motors.add(frontLeftMotor);
        wheel_motors.add(backLeftMotor);
        wheel_motors.add(frontRightMotor);
        wheel_motors.add(backRightMotor);

        telemetry.addLine("Forward 1 Second ready. Press START.");
        telemetry.update();

        // Nothing moves until START is pressed.
        waitForStart();
        if (isStopRequested()) return;

        // drive(x, y, spin, wheels): y = forward/back, x = strafe, spin = turn.
        // So (0, DRIVE_POWER, 0) = straight forward, no strafe, no turn.
        drive(0, DRIVE_POWER, 0, wheel_motors);

        // Hold that power for DRIVE_SECONDS. The loop also exits early if
        // someone presses STOP, so the robot never runs away.
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < DRIVE_SECONDS) {
            telemetry.addData("Driving", "%.2f / %.2f s", timer.seconds(), DRIVE_SECONDS);
            telemetry.update();
        }

        // Stop all four wheels.
        drive(0, 0, 0, wheel_motors);

        telemetry.addLine("Done.");
        telemetry.update();
    }
}
