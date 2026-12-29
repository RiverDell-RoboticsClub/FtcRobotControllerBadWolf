package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The transfer: one motor that carries pollen from the intake to the gate.
 *
 * Call intake(), outtake(), feedShooter() or stop(). The motor keeps doing the last one called.
 * Positive power moves pollen toward the shooter. The powers are in RobotConstants.Feed.
 */
public final class Transfer {

    private final DcMotorEx motor;
    private double power = 0.0;

    public Transfer(DcMotorEx motor) {
        this.motor = motor;
        motor.setDirection(RobotConstants.Feed.TRANSFER_DIRECTION);
        // We set a power, not a speed, so the encoder is not needed.
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        // BRAKE stops the motor quickly, so pollen does not keep moving.
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor.setPower(0.0);
    }

    /** Carry collected pollen up to the closed gate. */
    public void intake() {
        setPower(RobotConstants.Feed.TRANSFER_INTAKE_POWER);
    }

    /** Push pollen back out, to clear a jam. */
    public void outtake() {
        setPower(-RobotConstants.Feed.OUTTAKE_POWER);
    }

    /** Push pollen through the open gate into the shooter. */
    public void feedShooter() {
        setPower(RobotConstants.Feed.TRANSFER_SHOOT_POWER);
    }

    public void stop() {
        setPower(0.0);
    }

    /** The power the motor was last given, -1 to 1. */
    public double power() {
        return power;
    }

    private void setPower(double newPower) {
        // Every message to the hub takes time, so only send a power that changed.
        if (newPower != power) {
            power = newPower;
            motor.setPower(power);
        }
    }
}
