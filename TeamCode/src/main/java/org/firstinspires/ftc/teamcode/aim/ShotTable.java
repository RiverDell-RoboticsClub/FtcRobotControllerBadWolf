package org.firstinspires.ftc.teamcode.aim;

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
 *   3. If only some distances miss, change those rows of RPM or HOOD_DEG.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class ShotTable {

    // The three lists line up: entry 0 of each is one row, entry 1 the next, and so on.
    // Keep them the same length, with the distances going up.

    /** Turret centre to the cell's aim point, inches. */
    public static double[] DISTANCE_IN = {36, 40, 44, 48, 52, 56, 60, 64, 68, 72};
    /** Hood angle at each distance, degrees back from vertical. Simulated: needs real shots. */
    public static double[] HOOD_DEG = {15, 15, 17, 18, 19, 21, 23, 24, 25, 25};
    /** Flywheel speed at each distance, rpm, before RPM_SCALE. Simulated: needs real shots. */
    public static double[] RPM = {3180, 3180, 3190, 3220, 3250, 3270, 3280, 3320, 3330, 3350};

    /** Multiplies every speed in the table. This is the first number to change after real shots. */
    public static double RPM_SCALE = 1.0;

    /** The distance used when we do not know where the robot is (NaN), inches. */
    public static double DEFAULT_DISTANCE_IN = 52.0;

    /** Speeds are rounded to this, so a slowly moving robot does not change the target every loop. */
    private static final double RPM_STEP = 10.0;

    private ShotTable() { }

    /** Hood angle for a shot from this far, degrees back from vertical. NaN = default distance. */
    public static double hoodDegAt(double distanceIn) {
        return interpolate(HOOD_DEG, distanceIn);
    }

    /** Flywheel speed for a shot from this far, to the nearest 10 rpm. NaN = default distance. */
    public static double rpmAt(double distanceIn) {
        double rpm = interpolate(RPM, distanceIn) * RPM_SCALE;
        return Math.round(rpm / RPM_STEP) * RPM_STEP;
    }

    /** Reads one column of the table at a distance, on the straight line between its two rows. */
    private static double interpolate(double[] column, double distanceIn) {
        double distance = Double.isNaN(distanceIn) ? DEFAULT_DISTANCE_IN : distanceIn;
        if (distance <= DISTANCE_IN[0]) return column[0];
        for (int i = 1; i < DISTANCE_IN.length; i++) {
            if (distance <= DISTANCE_IN[i]) {
                double rowGap = DISTANCE_IN[i] - DISTANCE_IN[i - 1];
                double fraction = (distance - DISTANCE_IN[i - 1]) / rowGap;
                return column[i - 1] + fraction * (column[i] - column[i - 1]);
            }
        }
        return column[column.length - 1];
    }
}
