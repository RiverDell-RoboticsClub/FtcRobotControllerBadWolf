//This imports all the ftc commands and stuff
package org.firstinspires.ftc.teamcode.teleop;

//This is to import the teleop and opMode stuff
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//hlo
import static org.firstinspires.ftc.teamcode.MyTeamUtil.all_the_if_statements;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.move_servos;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.openMotorGate;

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

    private DcMotorEx pollen_flywheel;
    private DcMotorEx nectar_flywheel;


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

        double pollen_open_position = 0;
        double nectar_open_position = 0;

        double pollen_targetVelocity = 1100;
        double nectar_targetVelocity = 1350;

        //All the variables I set aside for motors and made empty I am now actually assigning the motors from the hardware map (this stores all the actual motors of the robot)
        frontLeftMotor = hardwareMap.get(DcMotor.class, "frontLeft");
        backLeftMotor = hardwareMap.get(DcMotor.class, "backLeft");
        frontRightMotor = hardwareMap.get(DcMotor.class, "frontRight");
        backRightMotor = hardwareMap.get(DcMotor.class, "backRight");

        intakeMotor = hardwareMap.get(DcMotorEx.class, "intake");

        flowerServo1 = hardwareMap.get(Servo.class, "flower_servo_1");
        flowerServo2 = hardwareMap.get(Servo.class, "flower_servo_2");

        pollenHood = hardwareMap.get(Servo.class, "pollenHood");
        nectarHood = hardwareMap.get(Servo.class, "nectarHood");

        pollenTransferMotor = hardwareMap.get(DcMotorEx.class, "pollenTransferMotor");

        nectar_flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_nectar");
        pollen_flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_pollen");

        nectar_gate = hardwareMap.get(Servo.class, "gate_nectar");
        pollen_gate = hardwareMap.get(Servo.class, "gate_pollen");
        //Because we're building custom loop, we don't want encoder.
        //This allows us to still read the motor encoder, but no run at speed it wants
        nectar_flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        pollen_flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        nectar_flywheel.setDirection(DcMotorEx.Direction.FORWARD);
        pollen_flywheel.setDirection(DcMotorEx.Direction.FORWARD);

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

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            boolean wasA = isA;
            isA = gamepad1.a;

            telemetry.addData("Pollen Velocity", pollen_flywheel.getVelocity());
            telemetry.addData("Nectar Velocity", nectar_flywheel.getVelocity());
            telemetry.update();

            double nectar_currentVelocity = nectar_flywheel.getVelocity();
            double pollen_currentVelocity = pollen_flywheel.getVelocity();


            double vertical_value = -gamepad1.left_stick_y;
            double horizontal_value = gamepad1.left_stick_x;
            double spin_amount = gamepad1.right_stick_x;

            drive(horizontal_value, vertical_value, spin_amount, wheel_motors);

            nectar_flywheel.setVelocity(nectar_targetVelocity);
            pollen_flywheel.setVelocity(pollen_targetVelocity);


            openMotorGate(telemetry, nectar_targetVelocity, nectar_currentVelocity, nectar_open_position, nectar_gate);
            openMotorGate(telemetry, pollen_targetVelocity, pollen_currentVelocity, pollen_open_position, pollen_gate);


            all_the_if_statements(intakeMotor, gamepad1.right_trigger_pressed, gamepad1.left_trigger_pressed);
            all_the_if_statements(pollenTransferMotor, gamepad1.left_bumper, gamepad1.right_bumper);


            if (wasA && !isA) {
                move_servos(flower_servos);
            }
            if (gamepad2.x) {
                nectar_targetVelocity = 1350;
            } else {
                nectar_targetVelocity = 0;
                nectar_gate.setPosition(1);
            }
            //h

            if (gamepad2.y) {
                pollen_targetVelocity = 1100;
            } else {
                pollen_targetVelocity = 0;
                pollen_gate.setPosition(1);
            }


            if (gamepad2.left_stick_y > 0) {
                nectarHood.setPosition(nectarHood.getPosition() + 0.01);
            } else if (gamepad2.left_stick_y < 0) {
                nectarHood.setPosition(nectarHood.getPosition() - 0.01);
            }
            if (gamepad2.right_stick_y > 0) {
                pollenHood.setPosition(pollenHood.getPosition() + 0.01);
            } else if (gamepad2.right_stick_y < 0) {
                pollenHood.setPosition(pollenHood.getPosition() - 0.01);
            }
        }
    }
}
