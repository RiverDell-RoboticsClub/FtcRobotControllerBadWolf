package org.firstinspires.ftc.teamcode.aim;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AimMathTest {
    private static final double EPS = 1e-9;

    /** How far the aim point is turned from a target seen from (0, 0), radians. */
    private static double leadAngle(double targetX, double targetY, double[] aim) {
        return AimMath.wrap(AimMath.bearingTo(0, 0, aim[0], aim[1])
                - AimMath.bearingTo(0, 0, targetX, targetY));
    }

    @Test
    public void wrapKeepsAnglesWithinHalfATurn() {
        assertEquals(0.5, AimMath.wrap(0.5), EPS);
        assertEquals(Math.toRadians(-170), AimMath.wrap(Math.toRadians(190)), EPS);
        assertEquals(Math.toRadians(170), AimMath.wrap(Math.toRadians(-190)), EPS);
        assertEquals(Math.toRadians(10), AimMath.wrap(Math.toRadians(730)), EPS);
        assertEquals(Math.PI, AimMath.wrap(-Math.PI), EPS);
    }

    @Test
    public void bearingIsCounterClockwiseFromPlusX() {
        assertEquals(0.0, AimMath.bearingTo(10, 5, 20, 5), EPS);
        assertEquals(Math.PI / 2, AimMath.bearingTo(10, 5, 10, 15), EPS);
        assertEquals(Math.PI, AimMath.bearingTo(10, 5, 0, 5), EPS);
        assertEquals(-3 * Math.PI / 4, AimMath.bearingTo(10, 5, 0, -5), EPS);
    }

    @Test
    public void unmeasuredBallSpeedGivesNoLead() {
        double[] aim = AimMath.leadAimPoint(0, 0, 40, 30, 60, 20, 0);
        assertArrayEquals(new double[] {60, 20}, aim, 0.0);
    }

    @Test
    public void leadIsOppositeToTheRobotsMotion() {
        // The flight takes about 100 / 200 = 0.5 s, so 10 in/s carries the pollen about 5 inches.
        double[] drivingUp = AimMath.leadAimPoint(0, 0, 0, 10, 100, 0, 200);
        double[] drivingDown = AimMath.leadAimPoint(0, 0, 0, -10, 100, 0, 200);
        assertEquals(-5.0, drivingUp[1], 0.05);
        assertEquals(5.0, drivingDown[1], 0.05);
    }

    @Test
    public void movingShotLandsOnTheTarget() {
        double[] aim = AimMath.leadAimPoint(-20, 10, 12, -9, 50, 40, 200);
        double flightTimeS = Math.hypot(aim[0] + 20, aim[1] - 10) / 200;
        assertEquals(50, aim[0] + 12 * flightTimeS, 0.05);
        assertEquals(40, aim[1] - 9 * flightTimeS, 0.05);
    }

    @Test
    public void leadStopsAtTheLimitOnBothSides() {
        double[] fastUp = AimMath.leadAimPoint(0, 0, 0, 100, 100, 0, 200);
        double[] fastDown = AimMath.leadAimPoint(0, 0, 0, -100, 100, 0, 200);
        assertEquals(-AimMath.MAX_LEAD_RAD, leadAngle(100, 0, fastUp), EPS);
        assertEquals(AimMath.MAX_LEAD_RAD, leadAngle(100, 0, fastDown), EPS);
    }

    @Test
    public void leadLimitWorksWhenTheTargetIsBehind() {
        // This target is at 180 degrees, where angles jump from +180 to -180.
        double[] slow = AimMath.leadAimPoint(0, 0, 0, 10, -100, 0, 200);
        double[] fast = AimMath.leadAimPoint(0, 0, 0, 100, -100, 0, 200);
        assertEquals(-5.0, slow[1], 0.05);
        assertEquals(AimMath.MAX_LEAD_RAD, leadAngle(-100, 0, fast), EPS);
        assertTrue(fast[0] < 0);
    }

    @Test
    public void brokenSpeedReadingAimsAtTheTarget() {
        double[] aim = AimMath.leadAimPoint(0, 0, Double.NaN, 0, 60, 20, 200);
        assertArrayEquals(new double[] {60, 20}, aim, 0.0);
    }
}
