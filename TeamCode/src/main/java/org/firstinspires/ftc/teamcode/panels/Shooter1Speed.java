package org.firstinspires.ftc.teamcode.panels;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.configurables.annotations.Sorter;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.Shooter;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;

/** Panels page 1: how fast the flywheel spins. The real numbers are in RobotConstants: see PanelsSync. */
@Configurable
public final class Shooter1Speed {
    private Shooter1Speed() { }

    /** Shooting speed and waiting speed, rpm. */
    @Sorter(sort = 1) public static double shootRpm = Shooter.SHOOT_RPM;
    @Sorter(sort = 2) public static double idleRpm = Shooter.IDLE_RPM;
    /** This close to the target counts as ready, rpm. */
    @Sorter(sort = 3) public static double readyWithinRpm = ShooterGains.SHOOTER.rpmTolerance;
    /** Shoot anyway after waiting this long, seconds. */
    @Sorter(sort = 4) public static double spinUpTimeoutS = Shooter.SPIN_UP_TIMEOUT_S;
    /** Extra rpm for each pollen after the first, the most it adds up to, and the time between pollen. */
    @Sorter(sort = 5) public static double boostRpmPerShot = Shooter.BOOST_RPM_PER_SHOT;
    @Sorter(sort = 6) public static double boostMaxRpm = Shooter.BOOST_MAX_RPM;
    @Sorter(sort = 7) public static double boostSpacingS = Shooter.BOOST_SHOT_SPACING_S;
    /** One D-pad left / right press, rpm. */
    @Sorter(sort = 8) public static double dpadStepRpm = Shooter.RPM_TRIM_STEP;
}
