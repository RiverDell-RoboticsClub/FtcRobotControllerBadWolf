package org.firstinspires.ftc.teamcode.config;

import org.firstinspires.ftc.teamcode.subsystems.ShooterController;

/**
 * The flywheel's tuning numbers. ShooterController reads them.
 *
 * WARNING: THESE ARE NOT OUR NUMBERS YET. They are team 33950's (BioHORS), tuned on THEIR robot
 * with ONE shooter motor. We have TWO motors, so the wheel will speed up and hold differently.
 * Run the "Shooter Auto Tune" OpMode on this robot, then paste the block it prints between the
 * two PASTE lines below. Tune again if the wheel, motors or gearing change.
 *
 * The shooting and idle speeds are not here. They are in RobotConstants.Shooter.
 */
public final class ShooterGains {
    private ShooterGains() { }

    public static final ShooterController.Config SHOOTER = new ShooterController.Config();

    static {
        // ----- Facts and choices. The tuner does not print these, so leave them here. -----
        SHOOTER.label = "Shooter";
        SHOOTER.targetRpm = RobotConstants.Shooter.SHOOT_RPM;
        // goBILDA 6000 rpm motor: 28 ticks per turn. CHECK: only right if the motor turns the
        // flywheel 1:1. With gears or pulleys, use 28 x (motor turns per flywheel turn).
        SHOOTER.ticksPerRev = 28.0;
        SHOOTER.allowReverse = false;
        SHOOTER.bangBangMinTargetRpm = 1000.0; // above our idle, below any shooting speed

        // ===== PASTE START: replace everything from here to PASTE END with the tuner's block =====
        SHOOTER.ffReferenceVoltage = 12.0;
        SHOOTER.ffReferenceMaxTicksPerSec = 1889.1;
        SHOOTER.kF = 1.0;
        SHOOTER.kS = 0.0;
        SHOOTER.kP = 0.02;
        SHOOTER.kI = 0.0;
        SHOOTER.kD = 0.000602;
        SHOOTER.bangBangRpm = 100.0;
        SHOOTER.integralLimit = 50.0;
        SHOOTER.derivativeAlpha = 0.9;
        SHOOTER.rpmFilterAlpha = 0.72;
        SHOOTER.powerSmoothingAlpha = 0.5;
        SHOOTER.rpmTolerance = 75.0;
        // Soft gains at 500 rpm and below, the plain gains (NaN) from 2500 rpm up, a blend between.
        // Our idle is 100 rpm, below the first point, so it uses the soft 500 rpm gains.
        SHOOTER.gainScheduleRpm = new double[] {500.0, 2500.0};
        SHOOTER.gainScheduleKp = new double[] {0.006, Double.NaN};
        SHOOTER.gainScheduleKi = new double[] {0.0, Double.NaN};
        SHOOTER.gainScheduleKd = new double[] {0.0, Double.NaN};
        // ===== PASTE END =====
    }
}
