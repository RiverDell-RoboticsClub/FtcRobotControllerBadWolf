package org.firstinspires.ftc.teamcode.statemachine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.statemachine.ShootSequence.Phase;
import org.junit.Test;

/** Checks when the Y shoot sequence changes phase, using made-up times instead of a real clock. */
public class ShootSequenceTest {

    /** Not zero, so a test fails if the code forgets to subtract the start time. */
    private static final double START_S = 50.0;

    private final ShootSequence sequence = new ShootSequence();

    /** Press Y, then report the shooter ready straight away, so SHOOT begins at START_S. */
    private void startShooting() {
        sequence.press(START_S);
        sequence.update(true, START_S);
        assertEquals(Phase.SHOOT, sequence.phase());
    }

    @Test
    public void nothingHappensUntilYIsPressed() {
        sequence.update(true, START_S);
        assertEquals(Phase.IDLE, sequence.phase());
        assertFalse(sequence.running());
    }

    @Test
    public void pressStartsSpinUp() {
        sequence.press(START_S);
        assertEquals(Phase.SPIN_UP, sequence.phase());
        assertTrue(sequence.running());
    }

    @Test
    public void staysInSpinUpWhileNotReady() {
        sequence.press(START_S);
        sequence.update(false, START_S + 0.5);
        sequence.update(false, START_S + 1.99);
        assertEquals(Phase.SPIN_UP, sequence.phase());
    }

    @Test
    public void shootsAsSoonAsReady() {
        sequence.press(START_S);
        sequence.update(false, START_S + 0.5);
        assertFalse(sequence.startedAtSpeed());
        sequence.update(true, START_S + 0.52);
        assertEquals(Phase.SHOOT, sequence.phase());
        assertTrue(sequence.startedAtSpeed());
    }

    @Test
    public void shootsAnywayAfterTwoSeconds() {
        sequence.press(START_S);
        sequence.update(false, START_S + 2.01);
        assertEquals(Phase.SHOOT, sequence.phase());
        assertFalse(sequence.startedAtSpeed());
    }

    @Test
    public void shootLastsItsFullTimeEvenIfSpeedDrops() {
        sequence.press(START_S);
        double shootStartS = START_S + 1.0;
        sequence.update(true, shootStartS);

        sequence.update(false, shootStartS + 1.79);
        assertEquals(Phase.SHOOT, sequence.phase());
        assertTrue(sequence.startedAtSpeed());

        sequence.update(false, shootStartS + 1.81);
        assertEquals(Phase.IDLE, sequence.phase());
        assertFalse(sequence.startedAtSpeed());
    }

    @Test
    public void secondPressCancelsSpinUp() {
        sequence.press(START_S);
        sequence.press(START_S + 0.3);
        assertEquals(Phase.IDLE, sequence.phase());
        sequence.update(true, START_S + 0.4);
        assertEquals(Phase.IDLE, sequence.phase());
    }

    @Test
    public void secondPressCancelsShoot() {
        startShooting();
        sequence.press(START_S + 0.3);
        assertEquals(Phase.IDLE, sequence.phase());
    }

    @Test
    public void cancelStopsEitherPhase() {
        sequence.press(START_S);
        sequence.cancel();
        assertEquals(Phase.IDLE, sequence.phase());

        startShooting();
        sequence.cancel();
        assertEquals(Phase.IDLE, sequence.phase());
    }

    @Test
    public void pressAfterCancelGetsAFreshTimeout() {
        sequence.press(START_S);
        sequence.press(START_S + 1.5);
        sequence.press(START_S + 1.6);
        sequence.update(false, START_S + 2.5);
        assertEquals(Phase.SPIN_UP, sequence.phase());
    }

    @Test
    public void boostGoesUpOneStepPerPollenThenStopsAtTheCap() {
        assertEquals(0.0, ShootSequence.boostRpmAt(0.0), 1e-9);
        assertEquals(0.0, ShootSequence.boostRpmAt(0.39), 1e-9);
        assertEquals(68.0, ShootSequence.boostRpmAt(0.4), 1e-9);
        assertEquals(68.0, ShootSequence.boostRpmAt(0.79), 1e-9);
        assertEquals(136.0, ShootSequence.boostRpmAt(0.8), 1e-9);
        assertEquals(204.0, ShootSequence.boostRpmAt(1.2), 1e-9);
        assertEquals(220.0, ShootSequence.boostRpmAt(1.6), 1e-9);
        assertEquals(220.0, ShootSequence.boostRpmAt(10.0), 1e-9);
    }

    @Test
    public void boostIsTimedFromTheStartOfShoot() {
        sequence.press(START_S);
        double shootStartS = START_S + 1.0;
        sequence.update(true, shootStartS);
        assertEquals(0.0, sequence.boostRpm(shootStartS), 1e-9);
        assertEquals(204.0, sequence.boostRpm(shootStartS + 1.25), 1e-9);
    }

    @Test
    public void noBoostOutsideShoot() {
        assertEquals(0.0, sequence.boostRpm(START_S + 1.0), 1e-9);

        sequence.press(START_S);
        assertEquals(0.0, sequence.boostRpm(START_S + 1.0), 1e-9);

        sequence.update(true, START_S + 1.0);
        sequence.cancel();
        assertEquals(0.0, sequence.boostRpm(START_S + 2.0), 1e-9);
    }
}
