package org.firstinspires.ftc.teamcode.panels;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.configurables.annotations.Sorter;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.Shooter;

import static org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains.SHOOTER;

/** Panels page 2: how the flywheel holds its speed. Shooter Auto Tune finds most of these for you. */
@Configurable
public final class Shooter2Gains {
    private Shooter2Gains() { }

    /** The power the speed should need. Always too slow: raise it. Always too fast: lower it. */
    @Sorter(sort = 1) public static double kF = SHOOTER.kF;
    /** Extra power that only beats friction. */
    @Sorter(sort = 2) public static double kS = SHOOTER.kS;
    /** How hard it fixes an error. Too high and the speed wobbles. */
    @Sorter(sort = 3) public static double kP = SHOOTER.kP;
    @Sorter(sort = 4) public static double kI = SHOOTER.kI;
    @Sorter(sort = 5) public static double kD = SHOOTER.kD;
    /** Full power while the wheel is more than this many rpm too slow. 0 = off. */
    @Sorter(sort = 6) public static double bangBangRpm = SHOOTER.bangBangRpm;
    /** Measured top speed, encoder ticks per second. Only the auto tune should change it. */
    @Sorter(sort = 7) public static double topSpeedTicksPerSec = SHOOTER.ffReferenceMaxTicksPerSec;
    /** Smoothing, 0 to 1. */
    @Sorter(sort = 8) public static double rpmFilter = SHOOTER.rpmFilterAlpha;
    @Sorter(sort = 9) public static double powerFilter = SHOOTER.powerSmoothingAlpha;
    /** shooter2's power as a fraction of shooter's, 0 to 1. */
    @Sorter(sort = 10) public static double shooter2Power = Shooter.SHOOTER_2_POWER;
}
