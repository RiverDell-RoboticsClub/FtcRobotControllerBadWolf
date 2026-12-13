//This imports all the ftc commands and stuff
package org.firstinspires.ftc.teamcode.teleop;

//This is to import the teleop and opMode stuff
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//hlo
import static org.firstinspires.ftc.teamcode.MyTeamUtil.all_the_if_statements;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.move_servos;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.FlywheelAdvanced.Flywheel;

import java.util.List;
import java.util.ArrayList;

//hello
@TeleOp (name = "TeleOpBadWolf")
public class TeleOpBadWolf extends LinearOpMode {
    private List<DcMotor> wheel_motors = new ArrayList<>();
    private List<Servo> flower_servos = new ArrayList<>();
    private DcMotor frontLeftMotor;
    private DcMotor backLeftMotor;
    private DcMotor frontRightMotor;
    private DcMotor backRightMotor;
    private DcMotorEx intakeMotor;
    private Servo flowerServo1;
    //hello
    private Servo flowerServo2;
    private Servo nectarHood;
    private Servo pollenHood;
    private Servo pollen_gate;
    private Servo nectar_gate;
    private DcMotorEx pollenTransferMotor;
    private double position = 0;

    @Override
    public void runOpMode() throws InterruptedException {
    /*
        nectar_flywheel.kS = 0.066;
        nectar_flywheel.kV = 0.0003665;
        nectar_flywheel.kP = 0.00052;

        pollen_flywheel.kS = 0.12;
        pollen_flywheel.kV = 0.0003656;
        pollen_flywheel.kP = 0.000004;
    */

        Flywheel flywheel_pollen = new Flywheel(0.12, 0.0003656, 0.000004, hardwareMap.get(DcMotorEx.class, "pollenShooter"), hardwareMap.get(Servo.class, "gate_pollen"), 0, 1, 0);
        Flywheel flywheel_nectar = new Flywheel(0.066, 0.0003665, 0.00052, hardwareMap.get(DcMotorEx.class, "nectarShooter"), hardwareMap.get(Servo.class, "gate_nectar"), 0.5, 1, 0);

        frontLeftMotor = hardwareMap.get(DcMotor.class, "frontLeft");
        backLeftMotor = hardwareMap.get(DcMotor.class, "backLeft");
        frontRightMotor = hardwareMap.get(DcMotor.class, "frontRight");
        backRightMotor = hardwareMap.get(DcMotor.class, "backRight");

        intakeMotor = hardwareMap.get(DcMotorEx.class, "intake");

        flowerServo1 = hardwareMap.get(Servo.class, "flower_servo_1");
        flowerServo2 = hardwareMap.get(Servo.class, "flower_servo_2");

        pollenHood = hardwareMap.get(Servo.class, "pollenHood");
        nectarHood = hardwareMap.get(Servo.class, "nectarHood");

        pollenTransferMotor = hardwareMap.get(DcMotorEx.class, "transfer");

        flywheel_nectar.flywheel_motor.setDirection(DcMotorEx.Direction.REVERSE);
        flywheel_pollen.flywheel_motor.setDirection(DcMotorEx.Direction.REVERSE);

        //This is setting the directions for the spinning of the motors (the reverse is because of some weird meca wheel stuff)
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

        boolean isA = false;
        boolean isA2 = false;

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            boolean wasA = isA;
            isA = gamepad1.a;

            boolean wasA2 = isA2;
            isA2 = gamepad2.b;

            telemetry.addData("Pollen Velocity", flywheel_pollen.flywheel_motor.getVelocity());
            telemetry.addData("Nectar Velocity", flywheel_nectar.flywheel_motor.getVelocity());
            telemetry.addData("pollen hood pos", flywheel_pollen.gate.getPosition());
            telemetry.addData("nectar hood pos", position);
            telemetry.update();

            flywheel_nectar.currentVelocity = flywheel_nectar.flywheel_motor.getVelocity();
            flywheel_pollen.currentVelocity = flywheel_pollen.flywheel_motor.getVelocity();


            double vertical_value = gamepad1.left_stick_y;
            double horizontal_value = gamepad1.left_stick_x;
            double spin_amount = gamepad1.right_stick_x;

            drive(horizontal_value, vertical_value, spin_amount, wheel_motors);

            flywheel_nectar.flywheel_motor.setVelocity(flywheel_nectar.targetVelocity);
            flywheel_pollen.flywheel_motor.setVelocity(flywheel_pollen.targetVelocity);

            flywheel_nectar.openGate(telemetry);
            flywheel_pollen.openGate(telemetry);

            all_the_if_statements(intakeMotor, gamepad1.right_trigger_pressed, gamepad1.left_trigger_pressed);
            all_the_if_statements(pollenTransferMotor, gamepad1.left_bumper, gamepad1.right_bumper);


            if (wasA && !isA) {
                move_servos(flower_servos);
            }
            if (gamepad2.x) {
                flywheel_nectar.targetVelocity = 1350;
            } else {
                flywheel_nectar.targetVelocity = 0;
                flywheel_nectar.gate.setPosition(flywheel_nectar.gate_closed_position);
            }
            //h

            if (wasA2 && !isA2) {
                nectarHood.setPosition(-0.76);
            }

            if (gamepad2.y) {
                flywheel_pollen.targetVelocity = 1100;
            } else {
                flywheel_pollen.targetVelocity = 0;
                flywheel_pollen.gate.setPosition(flywheel_pollen.gate_closed_position);
            }


            if (gamepad2.left_stick_y > 0) {
                nectarHood.setPosition(nectarHood.getPosition() + 0.01);
                position = position + 0.01;
            } else if (gamepad2.left_stick_y < 0) {
                nectarHood.setPosition(nectarHood.getPosition() - 0.01);
                position = position - 0.01;
            }
            if (gamepad2.right_stick_y > 0) {
                pollenHood.setPosition(pollenHood.getPosition() + 0.01);
            } else if (gamepad2.right_stick_y < 0) {
                pollenHood.setPosition(pollenHood.getPosition() - 0.01);
            }
        }
    }
}
