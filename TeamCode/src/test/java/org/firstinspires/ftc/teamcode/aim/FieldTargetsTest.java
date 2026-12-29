package org.firstinspires.ftc.teamcode.aim;

import static org.junit.Assert.assertEquals;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.aim.FieldTargets.Cell;
import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Checks the aim points, the choice of cell and the reset corner for both alliances. */
public class FieldTargetsTest {
    private static final double EPS = 1e-9;

    private double savedBack;
    private double savedWidth;

    /** Fixed robot size, so measuring the real robot later does not break these tests. */
    @Before
    public void useKnownRobotSize() {
        savedBack = RobotConstants.Field.ROBOT_CENTRE_TO_BACK_IN;
        savedWidth = RobotConstants.Field.ROBOT_WIDTH_IN;
        RobotConstants.Field.ROBOT_CENTRE_TO_BACK_IN = 7.8;
        RobotConstants.Field.ROBOT_WIDTH_IN = 17.84;
    }

    @After
    public void restoreRobotSize() {
        RobotConstants.Field.ROBOT_CENTRE_TO_BACK_IN = savedBack;
        RobotConstants.Field.ROBOT_WIDTH_IN = savedWidth;
    }

    @Test
    public void redAimPointsAreOnTheRedSide() {
        assertPoint(-12.75, 9.264, FieldTargets.cellAimPoint(Alliance.RED, Cell.NORTH));
        assertPoint(-12.75, -9.264, FieldTargets.cellAimPoint(Alliance.RED, Cell.SOUTH));
    }

    @Test
    public void blueAimPointsAreRedTurnedHalfWayRound() {
        for (Cell cell : Cell.values()) {
            double[] red = FieldTargets.cellAimPoint(Alliance.RED, cell);
            double[] blue = FieldTargets.cellAimPoint(Alliance.BLUE, cell.other());
            assertPoint(-red[0], -red[1], blue);
        }
    }

    @Test
    public void kickoffCellsAreOpposite() {
        assertEquals(Cell.SOUTH, FieldTargets.upCellAtKickoff(Alliance.RED));
        assertEquals(Cell.NORTH, FieldTargets.upCellAtKickoff(Alliance.BLUE));
    }

    @Test
    public void robotsHalfChoosesTheCell() {
        assertEquals(Cell.NORTH, FieldTargets.cellForHalf(30, Cell.SOUTH));
        assertEquals(Cell.SOUTH, FieldTargets.cellForHalf(-30, Cell.NORTH));
    }

    @Test
    public void nearTheCentreLineTheCellIsKept() {
        for (double y : new double[] {-2.0, -1.0, 0.0, 1.0, 2.0}) {
            assertEquals(Cell.NORTH, FieldTargets.cellForHalf(y, Cell.NORTH));
            assertEquals(Cell.SOUTH, FieldTargets.cellForHalf(y, Cell.SOUTH));
        }
        assertEquals(Cell.NORTH, FieldTargets.cellForHalf(2.01, Cell.SOUTH));
        assertEquals(Cell.SOUTH, FieldTargets.cellForHalf(-2.01, Cell.NORTH));
    }

    @Test
    public void redResetsInTheNorthWestCornerFacingTheField() {
        assertPose(-62.874, 61.754, 0.0, FieldTargets.resetPose(Alliance.RED));
    }

    @Test
    public void blueResetsInTheSouthEastCornerFacingTheField() {
        assertPose(62.874, -61.754, Math.PI, FieldTargets.resetPose(Alliance.BLUE));
    }

    @Test
    public void resetPoseFollowsTheMeasuredRobotSize() {
        RobotConstants.Field.ROBOT_CENTRE_TO_BACK_IN = 9.0;
        RobotConstants.Field.ROBOT_WIDTH_IN = 16.0;
        assertPose(-61.674, 62.674, 0.0, FieldTargets.resetPose(Alliance.RED));
        assertPose(61.674, -62.674, Math.PI, FieldTargets.resetPose(Alliance.BLUE));
    }

    private static void assertPoint(double x, double y, double[] actual) {
        assertEquals(x, actual[0], EPS);
        assertEquals(y, actual[1], EPS);
    }

    /** Compares headings by direction, because +180 and -180 degrees are the same way. */
    private static void assertPose(double x, double y, double heading, Pose actual) {
        assertEquals(x, actual.x(), EPS);
        assertEquals(y, actual.y(), EPS);
        assertEquals(Math.cos(heading), Math.cos(actual.heading()), EPS);
        assertEquals(Math.sin(heading), Math.sin(actual.heading()), EPS);
    }
}
