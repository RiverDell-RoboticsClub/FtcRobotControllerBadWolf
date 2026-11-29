//This imports all the ftc commands and stuff
package org.firstinspires.ftc.teamcode.teleop;

//This is to import the teleop and opMode stuff
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//hlo
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.intake;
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
    private DcMotorEx pollenTransferMotor;

    Flywheel nectar_flywheel = new Flywheel();
    Flywheel pollen_flywheel = new Flywheel();
    private boolean currentAButton = false;
    private boolean lastAButton = false;


    @Override
    public void runOpMode() throws InterruptedException {

        nectar_flywheel.kS = 0.067;

        nectar_flywheel.kV = 0.000385;

        nectar_flywheel.kP = 0.000505;

        nectar_flywheel.kS = 0.066;
        nectar_flywheel.kV = 0.0003665;
        nectar_flywheel.kP = 0.00052;

        nectar_flywheel.targetVelocity = 0.0;

        pollen_flywheel.targetVelocity = 0.0;

        nectar_flywheel.currentVelocity = 0.0;

        nectar_flywheel.currentVelocity = 0.0;

        nectar_flywheel.gate_open_position = 0.5;

        pollen_flywheel.gate_open_position = 1;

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

        nectar_flywheel.flywheel_motor = hardwareMap.get(DcMotorEx.class, "flywheel_motor_nectar");
        pollen_flywheel.flywheel_motor = hardwareMap.get(DcMotorEx.class, "flywheel_motor_pollen");

        nectar_flywheel.gate = hardwareMap.get(Servo.class, "gate_nectar");
        pollen_flywheel.gate = hardwareMap.get(Servo.class, "gate_pollen");
        //Because we're building custom loop, we don't want encoder.
        //This allows us to still read the motor encoder, but no run at speed it wants
        nectar_flywheel.flywheel_motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        pollen_flywheel.flywheel_motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        nectar_flywheel.flywheel_motor.setDirection(DcMotorEx.Direction.FORWARD);
        pollen_flywheel.flywheel_motor.setDirection(DcMotorEx.Direction.FORWARD);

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

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            nectar_flywheel.currentVelocity = nectar_flywheel.flywheel_motor.getVelocity();
            pollen_flywheel.currentVelocity = pollen_flywheel.flywheel_motor.getVelocity();


            double vertical_value = -gamepad1.left_stick_y;
            double horizontal_value = gamepad1.left_stick_x;
            double spin_amount = gamepad1.right_stick_x;

            drive(horizontal_value, vertical_value, spin_amount, wheel_motors);

            nectar_flywheel.setMotorPower(pollenTransferMotor);
            pollen_flywheel.setMotorPower( pollenTransferMotor);
            nectar_flywheel.openGate(telemetry);
            pollen_flywheel.openGate(telemetry);

            lastAButton = currentAButton;
            currentAButton = gamepad2.a;

            
            if (gamepad1.right_trigger_pressed && !gamepad1.left_trigger_pressed) {
                intake(intakeMotor, DcMotorSimple.Direction.REVERSE, 1500);
            } else if (gamepad1.left_trigger_pressed && !gamepad1.right_trigger_pressed) {
                intake(intakeMotor, DcMotorSimple.Direction.FORWARD, 2500);
            } else if (!gamepad1.right_trigger_pressed && !gamepad1.right_trigger_pressed) {
                intake(intakeMotor, DcMotorSimple.Direction.FORWARD , 0);
            }


            if (gamepad1.a) {
                pollenTransferMotor.setPower(1);
            }
            if (gamepad2.x) {
                nectar_flywheel.targetVelocity = 1500;
            } else {
                nectar_flywheel.targetVelocity = 0;
                nectar_flywheel.gate.setPosition(1);
            }
            //h

            if (gamepad2.y) {
                pollen_flywheel.targetVelocity = 1500;
            } else {
                pollen_flywheel.targetVelocity = 0;
                pollen_flywheel.gate.setPosition(0.75);
            }


            if (gamepad2.left_stick_y > 0) {
                nectarHood.setPosition(nectarHood.getPosition() + 0.05);
            } else if (gamepad2.left_stick_y < 0) {
                nectarHood.setPosition(nectarHood.getPosition() - 0.05);
            }
            if (gamepad2.right_stick_y > 0) {
                pollenHood.setPosition(pollenHood.getPosition() + 0.05);
            } else if (gamepad2.right_stick_y < 0) {
                pollenHood.setPosition(pollenHood.getPosition() - 0.05);
            }
        }
    }
}
