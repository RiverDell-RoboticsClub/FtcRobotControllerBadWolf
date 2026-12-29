package org.firstinspires.ftc.teamcode.aim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PoseSanityTest {

    private static final double MAX_SPEED = 60.0;
    private static final double LOOP_S = 0.02;

    private final PoseSanity sanity = new PoseSanity(MAX_SPEED);

    @Test
    public void drivingAtTopSpeedPasses() {
        for (int i = 0; i < 50; i++) {
            double t = i * LOOP_S;
            assertTrue("loop " + i, sanity.check(-30 + MAX_SPEED * t, 10, t));
        }
        assertEquals("", sanity.fault());
    }

    @Test
    public void jumpLatchesUntilReset() {
        assertTrue(sanity.check(0, 0, 0));
        assertFalse(sanity.check(20, 0, LOOP_S));
        assertEquals("POSE JUMPED", sanity.fault());
        // Staying still at the new place, or going back, must not clear it.
        assertFalse(sanity.check(20, 0, 2 * LOOP_S));
        assertFalse(sanity.check(0, 0, 3 * LOOP_S));

        sanity.reset();
        assertEquals("", sanity.fault());
        // The first position after a reset may be anywhere.
        assertTrue(sanity.check(-60, -60, 4 * LOOP_S));
        assertFalse(sanity.check(-30, -60, 5 * LOOP_S));
    }

    @Test
    public void sidewaysJumpIsCaught() {
        assertTrue(sanity.check(0, 0, 0));
        assertFalse(sanity.check(0, -20, LOOP_S));
    }

    @Test
    public void jumpLimitGrowsWithElapsedTime() {
        // 60 in/s x 0.1 s x 1.5 + 3 in = 12 in.
        assertTrue(sanity.check(0, 0, 0));
        assertTrue(sanity.check(11.9, 0, 0.1));
        sanity.reset();
        assertTrue(sanity.check(0, 0, 0));
        assertFalse(sanity.check(12.1, 0, 0.1));
    }

    @Test
    public void offFieldIsIgnoredByDefault() {
        assertTrue(sanity.check(200, 0, 0));
        assertEquals("", sanity.fault());
    }

    @Test
    public void offFieldLatchesWhenEnabled() {
        sanity.checkOffField = true;
        assertTrue("touching the wall is fine", sanity.check(70, -70, 0));
        sanity.reset();
        assertFalse(sanity.check(0, -80, 0));
        assertEquals("OFF FIELD", sanity.fault());
        assertFalse(sanity.check(0, 0, 10));
        sanity.reset();
        assertTrue(sanity.check(0, 0, 11));
    }

    @Test
    public void missingReadingFailsWithoutLatching() {
        assertTrue(sanity.check(0, 0, 0));
        assertFalse(sanity.check(Double.NaN, 0, 0.5));
        assertFalse(sanity.check(0, Double.POSITIVE_INFINITY, 0.8));
        assertEquals("", sanity.fault());
        // The robot drove 50 inches in the whole second: possible, so not a jump.
        assertTrue(sanity.check(50, 0, 1.0));
    }

    @Test
    public void missingReadingDoesNotHideAJump() {
        assertTrue(sanity.check(0, 0, 0));
        assertFalse(sanity.check(Double.NaN, Double.NaN, LOOP_S));
        assertFalse(sanity.check(60, 0, 2 * LOOP_S));
        assertEquals("POSE JUMPED", sanity.fault());
    }
}
