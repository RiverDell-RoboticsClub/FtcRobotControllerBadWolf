package org.firstinspires.ftc.teamcode.aim;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VelocityFilterTest {

    private static final double EPS = 1e-9;

    @Test
    public void movesPartOfTheWayEachLoop() {
        VelocityFilter filter = new VelocityFilter(0.5, 100);
        assertVelocity(20, -10, filter.update(40, -20));
        assertVelocity(30, -15, filter.update(40, -20));
        assertVelocity(35, -17.5, filter.update(40, -20));
    }

    @Test
    public void alphaOneDoesNotSmooth() {
        VelocityFilter filter = new VelocityFilter(1.0, 100);
        filter.update(-50, 5);
        assertVelocity(12, 34, filter.update(12, 34));
    }

    @Test
    public void badAlphaMeansNoSmoothing() {
        for (double alpha : new double[] {0, -0.5, 1.5, Double.NaN}) {
            assertVelocity(12, 34, new VelocityFilter(alpha, 100).update(12, 34));
        }
    }

    @Test
    public void spikeIsLimitedToTopSpeedInTheSameDirection() {
        VelocityFilter filter = new VelocityFilter(1.0, 50);
        double[] v = filter.update(300, -400);
        assertVelocity(30, -40, v);
        assertEquals(50, Math.hypot(v[0], v[1]), EPS);
    }

    @Test
    public void spikeIsNotRememberedAboveTopSpeed() {
        VelocityFilter filter = new VelocityFilter(0.5, 50);
        filter.update(10000, 0);
        assertVelocity(25, 0, filter.update(0, 0));
    }

    @Test
    public void nanGivesZeroAndDoesNotPoisonLaterLoops() {
        VelocityFilter filter = new VelocityFilter(0.5, 100);
        filter.update(40, 40);
        assertVelocity(0, 0, filter.update(Double.NaN, 40));
        assertVelocity(20, 0, filter.update(40, 0));
        assertVelocity(0, 0, filter.update(40, Double.NEGATIVE_INFINITY));
        assertVelocity(0, 20, filter.update(0, 40));
    }

    @Test
    public void badTopSpeedGivesZero() {
        for (double maxSpeed : new double[] {0, -10, Double.NaN}) {
            assertVelocity(0, 0, new VelocityFilter(1.0, maxSpeed).update(10, 10));
        }
    }

    @Test
    public void resetForgetsHistory() {
        VelocityFilter filter = new VelocityFilter(0.5, 100);
        filter.update(80, 80);
        filter.reset();
        assertVelocity(5, 10, filter.update(10, 20));
    }

    private static void assertVelocity(double vx, double vy, double[] actual) {
        assertArrayEquals(new double[] {vx, vy}, actual, EPS);
    }
}
