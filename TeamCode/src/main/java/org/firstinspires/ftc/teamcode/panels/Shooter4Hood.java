package org.firstinspires.ftc.teamcode.panels;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.configurables.annotations.Sorter;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.Hood;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShotData;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Shooter;

/** Panels page 4: the hood and the shot table. Servo positions go from 0 to 1. */
@Configurable
public final class Shooter4Hood {
    private Shooter4Hood() { }

    /** Where the hood sits while the shot table is off. Change it in SMALL steps: it moves at once. */
    @Sorter(sort = 1) public static double hoodPosition = Hood.DEFAULT_POS;
    /** How fast gamepad 2's right stick moves the hood. */
    @Sorter(sort = 2) public static double hoodStickSpeed = Hood.TRIM_PER_S;
    /** The servo position at the steepest and the flattest angle. MEASURE both before shotTableOn. */
    @Sorter(sort = 3) public static double positionAtSteepest = Hood.POS_AT_STEEP;
    @Sorter(sort = 4) public static double positionAtFlattest = Hood.POS_AT_FLAT;
    /** true: the hood and the shooting speed follow the distance, and shootRpm is not used. */
    @Sorter(sort = 5) public static boolean shotTableOn = Shooter.SHOT_TABLE_ENABLED;
    /** Multiplies every speed in the shot table. */
    @Sorter(sort = 6) public static double shotTableSpeedScale = ShotData.RPM_SCALE;
}
