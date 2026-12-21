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

@Autonomous(name = "Plan B Auto", group = "Robot")
public class BlanBAuto extends LinearOpMode {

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

        Flywheel flywheel_pollen = new Flywheel(0.12, 0.0003669, 0.00004, hardwareMap.get(DcMotorEx.class, "pollenShooter"), hardwareMap.get(Servo.class, "gate_pollen"), 0, 1, 0);
        pollenHood = hardwareMap.get(Servo.class, "pollenHood");
        pollenTransferMotor = hardwareMap.get(DcMotorEx.class, "transfer");
        flywheel_pollen.flywheel_motor.setDirection(DcMotorEx.Direction.REVERSE);

        // Wait for driver to press start
        telemetry.addData(">", "Touch Play to run Auto");
        telemetry.update();

        waitForStart();

        // Run Auto if stop was not pressed.
        if (opModeIsActive()) {
            drive(0, -1, 0, wheel_motors);
            sleep(200);
            drive(0, 0, 0, wheel_motors);
        }
    }
}

//hello