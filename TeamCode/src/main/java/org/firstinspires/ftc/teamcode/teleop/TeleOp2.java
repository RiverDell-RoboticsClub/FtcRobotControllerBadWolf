package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.MyTeamUtil.all_the_if_statements;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.move_servos;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import java.util.ArrayList;
import java.util.List;

@TeleOp(name = "TeleOp2")
public class TeleOp2 extends OpMode {
    private List<DcMotor> wheel_motors = new ArrayList<>();
    private DcMotor frontLeftMotor;
    private DcMotor backLeftMotor;
    private DcMotor frontRightMotor;
    private DcMotor backRightMotor;
    private DcMotorEx intakeMotor;
    private DcMotorEx flywheel_motor;
    private List<Servo> flower_servos = new ArrayList<>();
    private Servo flowerServo1;
    private Servo flowerServo2;
    boolean wasA, isA;

    @Override
    public void init() {
        frontLeftMotor = hardwareMap.get(DcMotor.class, "frontLeft");
        backLeftMotor = hardwareMap.get(DcMotor.class, "backLeft");
        frontRightMotor = hardwareMap.get(DcMotor.class, "frontRight");
        backRightMotor = hardwareMap.get(DcMotor.class, "backRight");

        intakeMotor = hardwareMap.get(DcMotorEx.class, "intake");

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


        telemetry.addData("Status", "Initialized");
        telemetry.update();

        isA = false;
    }

    @Override
    public void start() {
        super.start();

    }



    @Override
    public void loop() {
        wasA = isA;
        isA = gamepad1.a;

        double vertical_value = -gamepad1.left_stick_y;
        double horizontal_value = gamepad1.left_stick_x;
        double spin_amount = gamepad1.right_stick_x;

        drive(horizontal_value, vertical_value, spin_amount, wheel_motors);

        all_the_if_statements(intakeMotor, gamepad1.right_trigger_pressed, gamepad1.left_trigger_pressed);

        if (wasA && !isA) {
            move_servos(flower_servos);
        }
    }

    public void stop() {
        drive(0,0, 0, wheel_motors);
    }
}
