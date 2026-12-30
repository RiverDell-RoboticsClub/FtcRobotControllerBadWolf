package org.firstinspires.ftc.teamcode.tuning.shooter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Checks the tuner's arithmetic with small made-up recordings. */
public class FlywheelMetricsTest {

    @Test
    public void holdStatistics() {
        double[] rpm = {3090, 3110, 3090, 3110, 3200};
        FlywheelMetrics.Hold h = FlywheelMetrics.hold(rpm, 0, 4, 3100, 15);
        assertEquals(0.0, h.meanErrorRpm, 1e-9);
        assertEquals(10.0, h.stdRpm, 1e-6);
        assertEquals(20.0, h.peakToPeakRpm, 1e-9);
        assertEquals(1.0, h.inWindow, 1e-9);
        assertEquals("3200 is out", 0.8, FlywheelMetrics.hold(rpm, 0, 5, 3100, 15).inWindow, 1e-9);
    }

    @Test
    public void stepRiseOvershootSettleAndSaturation() {
        double[] t = {0.0, 0.1, 0.2, 0.3, 0.4, 0.5};
        double[] rpm = {500, 2000, 3080, 3180, 3120, 3100};
        double[] power = {1, 1, 0.5, 0.2, 0.6, 0.7};
        FlywheelMetrics.Step s = FlywheelMetrics.step(t, rpm, power, 0, 6, 3100, 50);
        assertEquals("first inside +-50 at 0.2 s", 0.2, s.riseS, 1e-9);
        assertEquals(80.0, s.overshootRpm, 1e-9);
        assertEquals("out at 0.3 s (3180), in for good from 0.4 s", 0.4, s.settleS, 1e-9);
        assertEquals(2.0 / 6.0, s.saturated, 1e-9);
    }

    @Test
    public void recoveryAndOscillation() {
        double[] t = {0.0, 0.1, 0.2, 0.3, 0.4};
        double[] rpm = {2900, 3000, 3080, 3100, 3100};
        double[] stuck = {2900, 2900, 2900, 2900, 2900};
        assertEquals(0.2, FlywheelMetrics.recoveryS(t, rpm, 0, 5, 3100, 50), 1e-9);
        assertTrue(Double.isNaN(FlywheelMetrics.recoveryS(t, stuck, 0, 5, 3100, 50)));

        double[] ring = {3200, 3000, 3200, 3000, 3200, 3000};
        double[] noise = {3120, 3080, 3120, 3080, 3120, 3080};
        assertTrue("5 swings past +-50", FlywheelMetrics.oscillating(ring, 0, 6, 3100, 50, 4));
        assertFalse("inside +-50 is only noise", FlywheelMetrics.oscillating(noise, 0, 6, 3100, 50, 4));
    }

    /** Points made from a known flywheel, with the battery sagging, must give that flywheel back. */
    @Test
    public void feedforwardFitFindsTheFlywheel() {
        double kS = 0.05, topSpeed = 1900.0, vRef = 12.0;
        double[] power = {0.2, 0.5, 0.8, 1.0};
        double[] volts = {12.9, 12.6, 12.2, 11.9};
        double[] speed = new double[4];
        for (int i = 0; i < 4; i++) speed[i] = (power[i] * volts[i] / vRef - kS) * topSpeed;

        FlywheelMetrics.Feedforward ff = FlywheelMetrics.fitFeedforward(power, volts, speed, vRef);
        assertEquals(kS, ff.kS, 1e-9);
        assertEquals(topSpeed, ff.maxTicksPerSec, 1e-6);
        assertEquals(1.0, ff.r2, 1e-9);
    }
}
