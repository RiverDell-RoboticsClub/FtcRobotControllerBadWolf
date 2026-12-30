/*
package org.firstinspires.ftc.teamcode.teleop.tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.FlywheelAdvanced.FlywheelPID;


@TeleOp
public class TuningTestingFlywheels extends LinearOpMode {

    private DcMotorEx flywheel;

    private boolean isB = false;
    private boolean wasB = false;

    private boolean isA = false;
    private boolean wasA = false;
    private boolean isY = false;

    private boolean wasY = false;

    @Override
    public void runOpMode() {
        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_nectar");
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        FlywheelPID flywheel = new FlywheelPID(1500, 0, 0, 0);


        telemetry.addLine("Flywheel PID Ready");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {

            wasA = isA;
            isA = gamepad1.a;

            wasB = isB;
            isB = gamepad1.b;


            if (!isB && wasB) {
                flywheel.increasekD(0.00001);
            }

            if (!isA && wasA) {
                flywheel.increasekP(0.00001);
            }
            // double power = controller.update(targetVelocity, currentVelocity);
            wasY = isY;
            isY = gamepad1.y;

            if (!isY && wasY) {
                flywheel.increasekI(0.00001);
            }

            telemetry.addData("Power", flywheel.getOutput(System.nanoTime(), flywheel.flywheel_motor.getVelocity()));
            telemetry.addData("Current RPM", flywheel.flywheel_motor.getVelocity());
            telemetry.update();
            flywheel.useOutput(System.nanoTime(), flywheel.flywheel_motor.getVelocity());

        }
    }
}
 */