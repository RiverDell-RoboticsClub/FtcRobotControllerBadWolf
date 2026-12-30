package org.firstinspires.ftc.teamcode.FlywheelAdvanced;


import static org.firstinspires.ftc.robotcore.external.BlocksOpModeCompanion.hardwareMap;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.GyroSensor;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.Telemetry;

import java.util.ArrayList;
import java.util.List;


public class Flywheel {

    public Flywheel(double kS, double kV, double kP, DcMotorEx flywheel_motor, Servo gate, List<Servo> turrets) {
        this.kS = kS;
        this.kV = kV;
        this.kP = kP;
        this.flywheel_motor = flywheel_motor;
        this.gate = gate;
        this.turrets.add(turrets.get(0));
        this.turrets.add(turrets.get(1));
    }
//0.5 for both servos at start
    public double kS;
    public double kV;
    public double kP;

    //initialize motors again
    public DcMotorEx flywheel_motor;
    public Servo gate;
    public List<Servo> turrets = new ArrayList<>();


    //Because we're building custom loop, we don't want encoder.
        //This allows us to still read the motor encoder, but no run at speed it wants


    //tell our motors how fast to go:
    public double currentVelocity;
    public double targetVelocity;

    public double gate_open_position;

    public void setMotorPower() {
        double power = (this.kS * Math.signum(this.targetVelocity))
                + (this.kV * this.targetVelocity)
                + (this.kP * (this.targetVelocity - this.currentVelocity));
        this.flywheel_motor.setPower(power);
    }

    public void openGate(Telemetry telemetry) {
        if (this.targetVelocity == this.currentVelocity && this.targetVelocity != 0) {
            this.gate.setPosition(this.gate_open_position);
            telemetry.addData("Gate status", "should be open");
        }
    }
    public void turn_to_target(List<Double> robot_cor, List<Double> target_cor, GyroSensor imu) {
        double angle = (Math.atan(target_cor.get(0) - robot_cor.get(0)) / (target_cor.get(1) - robot_cor.get(1))) % 360;
        double sign = -2 * Math.round(angle / 360) + 1;
        double refined_angle = (sign * angle) % 360;
        turrets.get( (int) (Math.ceil(angle / 180) - 1)).setPosition(refined_angle / 360 + 0.5 + imu.getHeading());
        turrets.get( (int) (Math.ceil(angle / 180) % 2)).setPosition(0.5 - refined_angle / 360 + imu.getHeading());
    }

}
