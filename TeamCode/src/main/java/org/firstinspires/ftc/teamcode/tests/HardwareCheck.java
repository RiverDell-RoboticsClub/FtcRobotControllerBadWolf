package org.firstinspires.ftc.teamcode.tests;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.config.RobotConstants.Names;

import java.util.ArrayList;
import java.util.List;

/**
 * Run this first after wiring the robot. It lists every device as OK or MISSING, then lets you run
 * one motor at a time to check that it turns the right way.
 *
 * Put the robot on blocks so the wheels are off the ground.
 * Gamepad 1: dpad up / down picks a motor. Hold A to run it forward, hold B for reverse.
 *
 * If a motor turns the wrong way, change its DIRECTION in RobotConstants, not here.
 * The turret servos are checked in the Turret Setup OpMode.
 */
@TeleOp(name = "Hardware Check", group = "Setup")
public class HardwareCheck extends OpMode {

    private static final double TEST_POWER = 0.3;

    private static final String WHEEL_HINT = "This wheel rolls the robot FORWARD.";
    private static final String SHOOTER_HINT = "The flywheel throws pollen OUT. Both shooter motors "
            + "must turn the wheel the SAME way when each is run forward.";

    /** One motor and what a student should see when A is held. */
    private static final class MotorCheck {
        final String name;
        final String hint;
        final DcMotorEx motor;   // null when it is missing from the configuration

        MotorCheck(String name, String hint, DcMotorEx motor) {
            this.name = name;
            this.hint = hint;
            this.motor = motor;
        }
    }

    private final List<MotorCheck> motors = new ArrayList<>();
    private final List<String> deviceList = new ArrayList<>();
    private int selected = 0;

    @Override
    public void init() {
        addMotor(Names.FRONT_LEFT, RobotConstants.Drive.FRONT_LEFT_DIRECTION, WHEEL_HINT);
        addMotor(Names.FRONT_RIGHT, RobotConstants.Drive.FRONT_RIGHT_DIRECTION, WHEEL_HINT);
        addMotor(Names.BACK_LEFT, RobotConstants.Drive.BACK_LEFT_DIRECTION, WHEEL_HINT);
        addMotor(Names.BACK_RIGHT, RobotConstants.Drive.BACK_RIGHT_DIRECTION, WHEEL_HINT);
        addMotor(Names.INTAKE, RobotConstants.Feed.INTAKE_DIRECTION, "The intake pulls pollen IN.");
        addMotor(Names.TRANSFER, RobotConstants.Feed.TRANSFER_DIRECTION,
                "The transfer moves pollen TOWARD the shooter.");
        addMotor(Names.SHOOTER, RobotConstants.Shooter.SHOOTER_DIRECTION, SHOOTER_HINT);
        addMotor(Names.SHOOTER_2, RobotConstants.Shooter.SHOOTER_2_DIRECTION, SHOOTER_HINT);

        addServo(Names.TURRET_LEFT);
        addServo(Names.TURRET_RIGHT);
        addServo(Names.HOOD);
        addServo(Names.GATE);
        addServo(Names.FLOWER_BAR);
        addToList(Names.PINPOINT,
                hardwareMap.tryGet(GoBildaPinpointDriver.class, Names.PINPOINT) != null);
    }

    @Override
    public void init_loop() {
        showDevices();
        telemetry.addLine("Put the robot on blocks, then press START to test the motors.");
    }

    @Override
    public void loop() {
        boolean held = gamepad1.a || gamepad1.b;
        // No switching while a motor runs, so the next one never starts by surprise.
        if (!held) pickMotor();

        double power = 0.0;
        if (gamepad1.a && !gamepad1.b) power = TEST_POWER;
        if (gamepad1.b && !gamepad1.a) power = -TEST_POWER;

        runOnlySelected(power);
        showSelected(power);
        showDevices();
    }

    @Override
    public void stop() {
        runOnlySelected(0.0);
    }

    private void addMotor(String name, DcMotorSimple.Direction direction, String hint) {
        DcMotorEx motor = hardwareMap.tryGet(DcMotorEx.class, name);
        if (motor != null) {
            motor.setDirection(direction);
            motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            // FLOAT lets the unpowered shooter motor spin freely while the other turns their wheel.
            motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        }
        motors.add(new MotorCheck(name, hint, motor));
        addToList(name, motor != null);
    }

    private void addServo(String name) {
        addToList(name, hardwareMap.tryGet(Servo.class, name) != null);
    }

    private void addToList(String name, boolean found) {
        deviceList.add((found ? "OK       " : "MISSING  ") + name);
    }

    private void pickMotor() {
        int count = motors.size();
        if (gamepad1.dpadDownWasPressed()) selected = (selected + 1) % count;
        if (gamepad1.dpadUpWasPressed()) selected = (selected + count - 1) % count;
    }

    /** Every other motor gets zero power, so the two shooter motors can never fight here. */
    private void runOnlySelected(double power) {
        for (int i = 0; i < motors.size(); i++) {
            DcMotorEx motor = motors.get(i).motor;
            if (motor != null) motor.setPower(i == selected ? power : 0.0);
        }
    }

    private void showSelected(double power) {
        MotorCheck check = motors.get(selected);
        telemetry.addLine("Dpad up/down: pick a motor.  Hold A: forward.  Hold B: reverse.");
        telemetry.addData("Motor", check.name);
        if (check.motor == null) {
            telemetry.addLine("MISSING: check the name in the Robot Configuration.");
        } else {
            telemetry.addData("Power", "%.1f", power);
            telemetry.addData("Encoder ticks/s", "%.0f", check.motor.getVelocity());
            telemetry.addLine("Holding A should do this: " + check.hint);
            telemetry.addLine("Ticks/s should be above 0 with A. 0 means no encoder cable.");
        }
        telemetry.addLine();
    }

    private void showDevices() {
        telemetry.addLine("Devices:");
        for (String line : deviceList) telemetry.addLine(line);
        telemetry.addLine("Turret servos: test them in the Turret Setup OpMode.");
    }
}
