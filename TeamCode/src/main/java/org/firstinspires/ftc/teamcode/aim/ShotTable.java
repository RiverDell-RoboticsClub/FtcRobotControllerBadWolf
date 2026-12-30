package org.firstinspires.ftc.teamcode.aim;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShotData;

/**
 * The shot table: turns the distance to the hive into a hood angle and a flywheel speed. Distance
 * is from the turret's centre to the cell's aim point, in inches. Between two rows we draw a
 * straight line; closer than the first row or farther than the last row, that end row is used.
 *
 * Only used when RobotConstants.Shooter.SHOT_TABLE_ENABLED is true.
 *
 * WARNING: THESE NUMBERS ARE NOT MEASURED ON OUR ROBOT. They come from team 33950's computer
 * simulation of THEIR shooter. Before trusting them, take real shots with this robot:
 *   1. Measure the hood first (RobotConstants.Hood.POS_AT_STEEP and POS_AT_FLAT).
 *   2. Shoot from two or three distances. If every shot is short, raise RPM_SCALE a little; if
 *      every shot is long, lower it.
 *   3. If only some distances miss, change those rows of ShotData.RPM or ShotData.HOOD_DEG.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class ShotTable {

    /** Speeds are rounded to this, so a slowly moving robot does not change the target every loop. */
    private static final double RPM_STEP = 10.0;

    private ShotTable() { }

    /** Hood angle for a shot from this far, degrees back from vertical. NaN = default distance. */
    public static double hoodDegAt(double distanceIn) {
        return interpolate(ShotData.HOOD_DEG, distanceIn);
    }

    /** Flywheel speed for a shot from this far, to the nearest 10 rpm. NaN = default distance. */
    public static double rpmAt(double distanceIn) {
        double rpm = interpolate(ShotData.RPM, distanceIn) * ShotData.RPM_SCALE;
        return Math.round(rpm / RPM_STEP) * RPM_STEP;
    }

    /** Reads one column of the table at a distance, on the straight line between its two rows. */
    private static double interpolate(double[] column, double distanceIn) {
        double distance = Double.isNaN(distanceIn) ? ShotData.DEFAULT_DISTANCE_IN : distanceIn;
        if (distance <= ShotData.DISTANCE_IN[0]) return column[0];
        for (int i = 1; i < ShotData.DISTANCE_IN.length; i++) {
            if (distance <= ShotData.DISTANCE_IN[i]) {
                double rowGap = ShotData.DISTANCE_IN[i] - ShotData.DISTANCE_IN[i - 1];
                double fraction = (distance - ShotData.DISTANCE_IN[i - 1]) / rowGap;
                return column[i - 1] + fraction * (column[i] - column[i - 1]);
            }
        }
        return column[column.length - 1];
    }
}
