package org.firstinspires.ftc.teamcode.panels;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.configurables.annotations.Sorter;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.Feed;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Gate;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Shooter;

/** Panels page 3: getting pollen into the flywheel. Powers and servo positions go from 0 to 1. */
@Configurable
public final class Shooter3Feeding {
    private Shooter3Feeding() { }

    /** How long Y feeds pollen, seconds. */
    @Sorter(sort = 1) public static double shootTimeS = Shooter.SHOOT_TIME_S;
    /** Powers while shooting. */
    @Sorter(sort = 2) public static double intakeShootPower = Feed.INTAKE_SHOOT_POWER;
    @Sorter(sort = 3) public static double transferShootPower = Feed.TRANSFER_SHOOT_POWER;
    /** The gate servo's two positions. */
    @Sorter(sort = 4) public static double gateOpen = Gate.OPEN;
    @Sorter(sort = 5) public static double gateClosed = Gate.CLOSED;
    /** Powers while collecting, and for both while pushing pollen back out. */
    @Sorter(sort = 6) public static double intakePower = Feed.INTAKE_POWER;
    @Sorter(sort = 7) public static double transferIntakePower = Feed.TRANSFER_INTAKE_POWER;
    @Sorter(sort = 8) public static double outtakePower = Feed.OUTTAKE_POWER;
}
