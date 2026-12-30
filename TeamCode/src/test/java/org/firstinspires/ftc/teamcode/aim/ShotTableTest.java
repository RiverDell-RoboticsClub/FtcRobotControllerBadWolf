package org.firstinspires.ftc.teamcode.aim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShotData;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Checks how the shot table is read. Most tests use a small made-up table that is easy to check. */
public class ShotTableTest {
    private static final double EPS = 1e-9;

    private double[] savedDistance;
    private double[] savedHood;
    private double[] savedRpm;
    private double savedScale;
    private double savedDefault;

    @Before
    public void useSmallTable() {
        savedDistance = ShotData.DISTANCE_IN;
        savedHood = ShotData.HOOD_DEG;
        savedRpm = ShotData.RPM;
        savedScale = ShotData.RPM_SCALE;
        savedDefault = ShotData.DEFAULT_DISTANCE_IN;

        ShotData.DISTANCE_IN = new double[] {40, 50, 70};
        ShotData.HOOD_DEG = new double[] {15, 19, 25};
        ShotData.RPM = new double[] {3000, 3100, 3500};
        ShotData.RPM_SCALE = 1.0;
        ShotData.DEFAULT_DISTANCE_IN = 60;
    }

    @After
    public void restoreTable() {
        ShotData.DISTANCE_IN = savedDistance;
        ShotData.HOOD_DEG = savedHood;
        ShotData.RPM = savedRpm;
        ShotData.RPM_SCALE = savedScale;
        ShotData.DEFAULT_DISTANCE_IN = savedDefault;
    }

    @Test
    public void onARowGivesThatRow() {
        assertShot(15, 3000, 40);
        assertShot(19, 3100, 50);
        assertShot(25, 3500, 70);
    }

    @Test
    public void betweenRowsFollowsAStraightLine() {
        assertShot(17, 3050, 45);
        assertShot(20.5, 3200, 55);
    }

    @Test
    public void beyondTheEndsHoldsTheEndRow() {
        assertShot(15, 3000, 0);
        assertShot(25, 3500, 500);
    }

    @Test
    public void unknownDistanceUsesTheDefault() {
        assertShot(22, 3300, Double.NaN);
    }

    @Test
    public void speedIsRoundedToTenRpm() {
        assertEquals(3010, ShotTable.rpmAt(41.4), EPS);
        assertEquals(3020, ShotTable.rpmAt(41.6), EPS);
    }

    @Test
    public void scaleChangesTheSpeedButNotTheHood() {
        ShotData.RPM_SCALE = 1.1;
        assertShot(19, 3410, 50);
    }

    @Test
    public void realTableIsWellFormed() {
        assertEquals(savedDistance.length, savedHood.length);
        assertEquals(savedDistance.length, savedRpm.length);
        for (int i = 1; i < savedDistance.length; i++) {
            assertTrue("distances must go up at row " + i, savedDistance[i] > savedDistance[i - 1]);
        }
    }

    private static void assertShot(double hoodDeg, double rpm, double distanceIn) {
        assertEquals(hoodDeg, ShotTable.hoodDegAt(distanceIn), EPS);
        assertEquals(rpm, ShotTable.rpmAt(distanceIn), EPS);
    }
}
