package org.firstinspires.ftc.teamcode.FlywheelAdvanced;


import static org.firstinspires.ftc.robotcore.external.BlocksOpModeCompanion.hardwareMap;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.Telemetry;


public class Flywheel {
    //Clicks per rotation on encoder
    private double encoderCPM = 28; //change depending on motor later
    private double gearRatio = 1; //change depending on actual gearratio for badwolf

    //velocity feed forward constant, static friction, and proportional constant

    public double kS;
    public double kV;
    public double kP;

    //initialize motors again
    public DcMotorEx flywheel_motor;
    public Servo gate;

    //Because we're building custom loop, we don't want encoder.
        //This allows us to still read the motor encoder, but no run at speed it wants


    //tell our motors how fast to go:
    public double currentVelocity;
    public double targetVelocity;

    public double gate_open_position;

    public void setMotorPower(DcMotorEx transfer_motor) {
        transfer_motor.setVelocity(this.targetVelocity);
        double power = (this.kS * Math.signum(this.targetVelocity))
                + (this.kV * this.targetVelocity)
                + (this.kP * (this.targetVelocity - this.currentVelocity));

        this.flywheel_motor.setPower(power);
    }

    public void openGate(Telemetry telemetry) {
        if (this.targetVelocity == this.currentVelocity && this.targetVelocity != 0) {
            this.gate.setPosition(this.gate_open_position);
        }
        telemetry.addData("current velocity", this.currentVelocity);
        telemetry.update();
    }
}
