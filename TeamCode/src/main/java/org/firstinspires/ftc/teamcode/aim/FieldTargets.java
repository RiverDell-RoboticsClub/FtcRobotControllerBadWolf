package org.firstinspires.ftc.teamcode.aim;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The fixed places on the BIOBUZZ field that the robot aims at, and the corner used to reset its
 * position. The turret state machine asks for a cell with {@link #cellForHalf}, then for the point
 * to aim at with {@link #cellAimPoint}.
 *
 * Coordinates: inches from the field centre, +X toward the BLUE side, +Y away from the audience,
 * heading in radians counter-clockwise from +X. RED's side is x less than 0.
 *
 * Each alliance scores into its OWN hive, which has a north and a south cell. A shot only scores
 * from the cell's own half of the field, so we aim at the cell on the half the robot is in. The
 * driver chooses the cell simply by where they drive.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class FieldTargets {

    /** Distance of each hive's pivot from the field centre along x, inches (game manual 9.6). */
    public static final double HIVE_PIVOT_X_IN = 12.75;

    /** From the pivot to a cell's open outer face along y, inches (FIRST's field CAD). */
    public static final double CELL_OUTER_FACE_FROM_PIVOT_IN = 18.528;

    /** We aim at the middle of the cell, halfway between the pivot and the outer face. */
    public static final double CELL_CENTRE_FROM_PIVOT_IN = CELL_OUTER_FACE_FROM_PIVOT_IN / 2.0;

    /**
     * How far past the centre line (y = 0) the robot must go before we switch cells, inches.
     * Without this gap the turret would swing back and forth while the robot sits on the line.
     */
    public static final double HALF_SWITCH_HYSTERESIS_IN = 2.0;

    private FieldTargets() { }

    /** The two cells of a hive. */
    public enum Cell {
        NORTH,
        SOUTH;

        public Cell other() {
            return this == NORTH ? SOUTH : NORTH;
        }
    }

    /**
     * The cell on the robot's half of the field: NORTH for positive y, SOUTH for negative y.
     * Close to the centre line it keeps {@code current}.
     */
    public static Cell cellForHalf(double robotY, Cell current) {
        if (robotY > HALF_SWITCH_HYSTERESIS_IN) return Cell.NORTH;
        if (robotY < -HALF_SWITCH_HYSTERESIS_IN) return Cell.SOUTH;
        return current;
    }

    /** The cell that is up when the match starts: SOUTH for RED, NORTH for BLUE (game manual). */
    public static Cell upCellAtKickoff(Alliance alliance) {
        return alliance == Alliance.RED ? Cell.SOUTH : Cell.NORTH;
    }

    /** The point to aim at for one cell of the alliance's own hive, as {x, y} in inches. */
    public static double[] cellAimPoint(Alliance alliance, Cell cell) {
        double x = alliance == Alliance.RED ? -HIVE_PIVOT_X_IN : HIVE_PIVOT_X_IN;
        double y = cell == Cell.NORTH ? CELL_CENTRE_FROM_PIVOT_IN : -CELL_CENTRE_FROM_PIVOT_IN;
        return new double[] {x, y};
    }

    /**
     * Where the robot is when the driver pushes it into the reset corner and holds X. This replaces
     * the Pinpoint's position, which slowly drifts during a match.
     *
     * RED: back flat on the west wall, left side on the north wall, intake facing the field.
     * BLUE: the opposite corner. The field is the same when turned half way round, so both
     * coordinates change sign and the heading turns by 180 degrees.
     */
    public static Pose resetPose(Alliance alliance) {
        // The pose is the robot's CENTRE, so step in from each wall by the part of the robot that
        // is between the wall and the centre.
        double redX = -(RobotConstants.Field.WALL_IN - RobotConstants.Field.ROBOT_CENTRE_TO_BACK_IN);
        double redY = RobotConstants.Field.WALL_IN - RobotConstants.Field.ROBOT_WIDTH_IN / 2.0;
        if (alliance == Alliance.RED) return new Pose(redX, redY, 0.0);
        return new Pose(-redX, -redY, Math.PI);
    }
}
