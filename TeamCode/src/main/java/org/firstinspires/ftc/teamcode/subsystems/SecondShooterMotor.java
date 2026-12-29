package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The shooter's second motor. It turns the same flywheel as the first motor, so it just copies the
 * first motor's power. Only the first motor's encoder controls the speed.
 *
 * If one motor's direction is set wrong, the two push against each other, draw a huge current and
 * overheat. So this class watches for a fight and switches the second motor off for the rest of the
 * OpMode. The first motor then runs alone, and fault() is true so the driver can be told.
 *
 * ShooterController calls update() every loop. Robot sets both motor directions.
 * Ported from team 33950 (BioHORS).
 */
public final class SecondShooterMotor {

    /**
     * How long the motors may fight before this one is cut, seconds. It is shorter than
     * ShooterController.ENCODER_DEAD_S, so the wheel is free again before that check trips.
     */
    static final double FIGHT_S = 0.25;

    /** The most time one loop can add, seconds, so a single slow loop never looks like a fight. */
    static final double MAX_LOOP_S = 0.05;

    private final DcMotorEx first;
    private final DcMotorEx second;
    private final double ticksPerRev;

    private double lastPower = Double.NaN;
    private double fightingS = 0.0;
    private boolean fault = false;

    public SecondShooterMotor(DcMotorEx first, DcMotorEx second, double ticksPerRev) {
        this.first = first;
        this.second = second;
        this.ticksPerRev = ticksPerRev;
        second.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        second.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
    }

    /** Call once a loop with the power just given to the first motor. */
    public void update(double firstPower, double dt) {
        if (isFighting(firstPower)) {
            fightingS += Math.min(dt, MAX_LOOP_S);
        } else {
            fightingS = 0.0;
        }
        if (fightingS >= FIGHT_S) fault = true;

        double share = Math.max(0.0, Math.min(1.0, RobotConstants.Shooter.SHOOTER_2_POWER));
        setPower(fault ? 0.0 : firstPower * share);
    }

    public void stop() {
        setPower(0.0);
    }

    /** True once this motor was cut for fighting the first. It stays true until the OpMode ends. */
    public boolean fault() {
        return fault;
    }

    private boolean isFighting(double firstPower) {
        // At low power a slow wheel is normal, so only judge when it is driven hard enough.
        if (firstPower < ShooterController.ENCODER_CHECK_POWER) return false;

        double stoppedTicksPerS = ShooterController.ENCODER_DEAD_RPM * ticksPerRev / 60.0;
        double v1 = first.getVelocity();
        double v2 = second.getVelocity();

        // Driven but not turning: the motors are holding each other still.
        if (Math.abs(v1) < stoppedTicksPerS) return true;

        // They share a wheel, so opposite readings mean one direction is set wrong.
        return Math.abs(v2) > stoppedTicksPerS && v1 * v2 < 0;
    }

    /** Skips repeats, because every write to a motor takes loop time. */
    private void setPower(double power) {
        if (power == lastPower) return;
        second.setPower(power);
        lastPower = power;
    }
}
