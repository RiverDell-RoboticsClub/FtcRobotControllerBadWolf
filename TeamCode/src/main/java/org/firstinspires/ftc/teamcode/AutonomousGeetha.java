/*
package org.firstinspires.ftc.teamcode;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import java.util.List;
import java.util.ArrayList;

@Autonomous(name = "Autonomous Geetha", group = "Robot")
public class AutonomousGeetha extends LinearOpMode {

    private List<DcMotor> wheel_motors = new ArrayList<>();
    private List<Servo> flower_servos = new ArrayList<>();
    private DcMotor frontLeftMotor;
    private DcMotor backLeftMotor;
    private DcMotor frontRightMotor;
    private DcMotor backRightMotor;
    private Servo flowerServo1;
    private Servo flowerServo2;
    private Servo pollenHood;
    private DcMotorEx intakeMotor;
    private DcMotorEx pollenTransferMotor;



    @Override
    public void runOpMode() {
        frontLeftMotor = hardwareMap.get(DcMotor.class, "frontLeft");
        backLeftMotor = hardwareMap.get(DcMotor.class, "backLeft");
        frontRightMotor = hardwareMap.get(DcMotor.class, "frontRight");
        backRightMotor = hardwareMap.get(DcMotor.class, "backRight");

        flowerServo1 = hardwareMap.get(Servo.class, "flower_servo_1");
        flowerServo2 = hardwareMap.get(Servo.class, "flower_servo_2");

        frontLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        frontRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);

        wheel_motors.add(frontLeftMotor);
        wheel_motors.add(backLeftMotor);
        wheel_motors.add(frontRightMotor);
        wheel_motors.add(backRightMotor);

        flower_servos.add(flowerServo1);
        flower_servos.add(flowerServo2);

        intakeMotor = hardwareMap.get(DcMotorEx.class, "intake");

        intakeMotor.setDirection(DcMotorSimple.Direction.FORWARD);

        Flywheel flywheel_pollen = new Flywheel(0.12, 0.00044, 0.00004, hardwareMap.get(DcMotorEx.class, "pollenShooter"), hardwareMap.get(Servo.class, "gate_pollen"), 0, 1, 0);
        pollenHood = hardwareMap.get(Servo.class, "pollenHood");
        pollenTransferMotor = hardwareMap.get(DcMotorEx.class, "transfer");
        flywheel_pollen.flywheel_motor.setDirection(DcMotorEx.Direction.REVERSE);

        // Wait for driver to press start
        telemetry.addData(">", "Touch Play to run Auto");
        telemetry.update();


        waitForStart();


        // Run Auto if stop was not pressed.
        if (opModeIsActive()) {

            flywheel_pollen.gate.setPosition(flywheel_pollen.gate_closed_position);

            pollenHood.setPosition(0.7);

            flywheel_pollen.currentVelocity = flywheel_pollen.flywheel_motor.getVelocity();
            flywheel_pollen.flywheel_motor.setVelocity(flywheel_pollen.targetVelocity);
            flywheel_pollen.targetVelocity = 1200;

            for (int i = 0; i < 4; i++) {
                if (i >= 2) {
                    intakeMotor.setPower(1);
                    pollenTransferMotor.setPower(1);
                }
                while (flywheel_pollen.targetVelocity - flywheel_pollen.currentVelocity > 100) {
                    flywheel_pollen.currentVelocity = flywheel_pollen.flywheel_motor.getVelocity();
                    flywheel_pollen.shoot(telemetry);
                }
                flywheel_pollen.flywheel_motor.setPower(flywheel_pollen.power);
                flywheel_pollen.gate.setPosition(flywheel_pollen.gate_open_position);
                sleep(1000);
                flywheel_pollen.gate.setPosition(flywheel_pollen.gate_closed_position);
            }

            flywheel_pollen.flywheel_motor.setPower(0);
            intakeMotor.setPower(0);
            pollenTransferMotor.setPower(0);
            sleep(500);

            drive(-1, 0, 0, wheel_motors);
            sleep(400);
            drive(0, -1, 0, wheel_motors);
            sleep(700);
            drive(0, 0, 0, wheel_motors);
            /*
            sleep(0);
            drive(-1, 0, 0, wheel_motors);
            sleep(800);
            drive(0, 0, 0, wheel_motors);

        }
    }
}

*/