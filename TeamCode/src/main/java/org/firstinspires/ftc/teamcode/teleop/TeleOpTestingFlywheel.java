//This imports all the ftc commands and stuff
package org.firstinspires.ftc.teamcode.teleop;

//This is to import the teleop and opMode stuff
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.subsystems.FlywheelPID;

//hello
@TeleOp (name = "Flywheel Testing")
public class TeleOpTestingFlywheel extends LinearOpMode {



    @Override
    public void runOpMode() throws InterruptedException {

        DcMotorEx shooter = hardwareMap.get(DcMotorEx.class, RobotConstants.Names.SHOOTER);
        DcMotorEx shooter2 = hardwareMap.get(DcMotorEx.class, RobotConstants.Names.SHOOTER_2);
        // Without these the two motors would push against each other
        shooter.setDirection(RobotConstants.Shooter.SHOOTER_DIRECTION);
        shooter2.setDirection(RobotConstants.Shooter.SHOOTER_2_DIRECTION);

        // 1500 is encoder ticks per second, not rpm
        FlywheelPID flywheel = new FlywheelPID(1500, 0.0001, 0, 0, shooter, shooter2);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        boolean isA = false;

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            boolean wasA = isA;
            isA = gamepad1.a;

            flywheel.useOutput(System.nanoTime(), flywheel.flywheel_motor_1.getVelocity(), telemetry);

            if (wasA && !isA) {
                flywheel.setkP(flywheel.getkP() + 0.00002);
            }
        }
    }
}