package org.firstinspires.ftc.teamcode.FlywheelAdvanced;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.robotcore.external.Telemetry;

public class FlywheelPID {
    private double setPoint;
    private double kP, kI, kD;
    private double minLimit = Double.NaN, maxLimit = Double.NaN;
    private double previousTime = Double.NaN;
    private double lastError = 0;
    private double integralError = 0;
    public DcMotorEx flywheel_motor_1;
    public DcMotorEx flywheel_motor_2;

    public FlywheelPID(final double setPoint, double kP, final double kI, final double kD, DcMotorEx flywheel_motor_1, DcMotorEx flywheel_motor_2) {
        this.setSetPoint(setPoint);
        this.kP = kP;
        this.kI = kI;
        this.kD = kD;
        this.flywheel_motor_1 = flywheel_motor_1;
        this.flywheel_motor_2 = flywheel_motor_2;
    }
    public double getOutput(final double currentTime, final double currentValue, Telemetry telemetry) {
        final double error = setPoint - currentValue;
        final double dt = (!Double.isNaN(previousTime)) ?
                (currentTime - previousTime) : 0;
        final double derivativeError = (dt != 0) ? ((error - lastError) / dt) : 0;
        integralError += error * dt;
        previousTime = currentTime;
        lastError = error;
        telemetry.addData("Integral Error", integralError);
        telemetry.addData("Previous Time", previousTime);
        telemetry.addData("Last Error", error);
        telemetry.addData("Current RPM", currentValue);
        telemetry.addData("kP", this.kP);
        telemetry.update();
        return checkLimits((kP * error) + (kI * integralError) + (kD * derivativeError));
    }

    public void useOutput(final double currentTime, final double currentValue, Telemetry telemetry) {
        this.flywheel_motor_1.setPower(getOutput(currentTime, currentValue, telemetry));
        this.flywheel_motor_2.setPower(getOutput(currentTime, currentValue, telemetry));
    }

    public void reset() {
        previousTime = 0;
        lastError = 0;
        integralError = 0;
    }

    private double checkLimits(final double output) {
        if (!Double.isNaN(minLimit) && output < minLimit) {
            return minLimit;
        } else if (!Double.isNaN(maxLimit) && output > maxLimit) {
            return maxLimit;
        } else {
            return output;
        }
    }

    public void setOutputLimits(final double minLimit, final double maxLimit) {
        if (minLimit < maxLimit) {
            this.minLimit = minLimit;
            this.maxLimit = maxLimit;
        } else {
            this.minLimit = maxLimit;
            this.maxLimit = minLimit;
        }
    }

    public void removeOutputLimit() {
        this.minLimit = Double.NaN;
        this.maxLimit = Double.NaN;
    }

    public double getkP() {
        return kP;
    }

    public void setkP(double kP) {
        this.kP = kP;
        reset();
    }
    public double getkI() {
        return kI;
    }

    public void setkI(double kI) {
        this.kI = kI;
        reset();
    }

    public double getkD() {
        return kD;
    }

    public void setkD(double kD) {
        this.kD = kD;
        reset();
    }

    public double getSetPoint() {
        return setPoint;
    }
    public void setSetPoint(final double setPoint) {
        reset();
        this.setPoint = setPoint;
    }
    public void increasekI(double increase) {
        this.kI = this.kI + increase;
    }
    public void increasekP(double increase) {
        this.kP = this.kP + increase;
    }
    public void increasekD(double increase) {
        this.kD = this.kD + increase;
    }
}