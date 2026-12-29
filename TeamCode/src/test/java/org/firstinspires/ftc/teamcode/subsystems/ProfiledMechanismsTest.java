package org.firstinspires.ftc.teamcode.subsystems;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/** Checks the smooth moves, and the hood and flower bar that use them. No robot needed. */
public class ProfiledMechanismsTest {

    private static final double DT = 0.02;
    private static final double EXACT = 1e-9;

    /** Every position written to the fake servo, oldest first. */
    private final List<Double> writes = new ArrayList<>();
    private final Servo servo = fakeServo(writes);

    private double savedPosAtSteep;
    private double savedPosAtFlat;

    @Before
    public void measureHood() {
        savedPosAtSteep = RobotConstants.Hood.POS_AT_STEEP;
        savedPosAtFlat = RobotConstants.Hood.POS_AT_FLAT;
        // Different ends, so the angle mapping has something to show.
        RobotConstants.Hood.POS_AT_STEEP = 0.8;
        RobotConstants.Hood.POS_AT_FLAT = 0.4;
    }

    @After
    public void restoreHood() {
        RobotConstants.Hood.POS_AT_STEEP = savedPosAtSteep;
        RobotConstants.Hood.POS_AT_FLAT = savedPosAtFlat;
    }

    // ----- MotionProfile -----

    @Test
    public void profileReachesGoalWithinLimitsAndWithoutOvershoot() {
        for (double goal : new double[] {0.03, 1.0, 90.0, -90.0}) {
            for (double dt : new double[] {0.005, 0.02, 0.05}) {
                checkMove(goal, dt);
            }
        }
    }

    private static void checkMove(double goal, double dt) {
        double maxSpeed = 100.0;
        double maxAccel = 500.0;
        MotionProfile profile = new MotionProfile();
        double lastVelocity = 0.0;
        for (double t = 0.0; t < 3.0; t += dt) {
            profile.step(goal, dt, maxSpeed, maxAccel);
            String when = "goal " + goal + " dt " + dt + " t " + t;
            assertTrue(when + " too fast", Math.abs(profile.velocity()) <= maxSpeed + EXACT);
            assertTrue(when + " overshot", Math.abs(profile.position()) <= Math.abs(goal) + EXACT);
            assertTrue(when + " sped up too hard",
                    Math.abs(profile.velocity() - lastVelocity) <= maxAccel * dt + EXACT);
            lastVelocity = profile.velocity();
        }
        assertEquals(goal, profile.position(), EXACT);
        assertEquals(0.0, profile.velocity(), EXACT);
    }

    @Test
    public void longMoveReachesTopSpeed() {
        MotionProfile profile = new MotionProfile();
        for (int i = 0; i < 25; i++) profile.step(1000.0, DT, 100.0, 500.0);
        assertEquals(100.0, profile.velocity(), EXACT);
    }

    @Test
    public void goalCanChangeMidway() {
        MotionProfile profile = new MotionProfile();
        for (int i = 0; i < 20; i++) profile.step(90.0, DT, 100.0, 500.0);
        double positionBefore = profile.position();
        double velocityBefore = profile.velocity();
        assertTrue(velocityBefore > 50.0);

        // Turning round must brake first, not reverse instantly.
        profile.step(-90.0, DT, 100.0, 500.0);
        assertEquals(velocityBefore - 500.0 * DT, profile.velocity(), EXACT);
        assertTrue(profile.position() > positionBefore);

        for (int i = 0; i < 200; i++) profile.step(-90.0, DT, 100.0, 500.0);
        assertEquals(-90.0, profile.position(), EXACT);
    }

    @Test
    public void slowLoopIsCappedAndBadLoopTimeIsIgnored() {
        MotionProfile slow = new MotionProfile();
        MotionProfile capped = new MotionProfile();
        slow.step(90.0, 2.0, 100.0, 500.0);
        capped.step(90.0, MotionProfile.MAX_STEP_S, 100.0, 500.0);
        assertEquals(capped.position(), slow.position(), EXACT);

        slow.step(90.0, 0.0, 100.0, 500.0);
        slow.step(90.0, -1.0, 100.0, 500.0);
        slow.step(90.0, Double.NaN, 100.0, 500.0);
        assertEquals(capped.position(), slow.position(), EXACT);
    }

    @Test
    public void shiftMovesPositionAndKeepsSpeed() {
        MotionProfile profile = new MotionProfile();
        profile.step(90.0, DT, 100.0, 500.0);
        double position = profile.position();
        double velocity = profile.velocity();
        profile.shift(-360.0);
        assertEquals(position - 360.0, profile.position(), EXACT);
        assertEquals(velocity, profile.velocity(), EXACT);
    }

    // ----- ProfiledServo -----

    @Test
    public void firstPositionIsSentWholeAndTheNextIsSmooth() {
        ProfiledServo profiled = new ProfiledServo(() -> 2.0, () -> 10.0, servo);
        profiled.update(DT);
        assertTrue("moved before it was told to", writes.isEmpty());

        profiled.setPosition(0.7);
        assertEquals(1, writes.size());
        assertEquals(0.7, lastWrite(), EXACT);

        profiled.setPosition(0.2);
        assertEquals(0.2, profiled.goal(), EXACT);
        profiled.update(DT);
        assertTrue("jumped", lastWrite() < 0.7 && lastWrite() > 0.6);

        for (int i = 0; i < 100; i++) profiled.update(DT);
        assertEquals(0.2, lastWrite(), EXACT);
    }

    @Test
    public void repeatWritesAreSkipped() {
        ProfiledServo profiled = new ProfiledServo(() -> 2.0, () -> 10.0, servo);
        profiled.setPosition(0.5);
        for (int i = 0; i < 10; i++) profiled.update(DT);
        assertEquals(1, writes.size());
    }

    @Test
    public void finishMoveGoesStraightToTheGoal() {
        ProfiledServo profiled = new ProfiledServo(() -> 2.0, () -> 10.0, servo);
        profiled.setPosition(0.0);
        profiled.setPosition(1.0);
        profiled.finishMove();
        assertEquals(1.0, lastWrite(), EXACT);
    }

    // ----- Hood -----

    @Test
    public void hoodStartsAtItsDefault() {
        Hood hood = new Hood(servo);
        assertEquals(RobotConstants.Hood.DEFAULT_POS, lastWrite(), EXACT);
        assertEquals(RobotConstants.Hood.DEFAULT_POS, hood.position(), EXACT);
    }

    @Test
    public void hoodAngleMapsBetweenTheMeasuredEndsAndStopsThere() {
        Hood hood = new Hood(servo);
        double steep = RobotConstants.Hood.STEEP_DEG;
        double flat = RobotConstants.Hood.FLAT_DEG;

        hood.setAngleDeg(steep);
        assertEquals(0.8, hood.position(), EXACT);
        hood.setAngleDeg(flat);
        assertEquals(0.4, hood.position(), EXACT);
        hood.setAngleDeg(steep + (flat - steep) / 4.0);
        assertEquals(0.7, hood.position(), EXACT);

        hood.setAngleDeg(steep - 30.0);
        assertEquals(0.8, hood.position(), EXACT);
        hood.setAngleDeg(flat + 30.0);
        assertEquals(0.4, hood.position(), EXACT);
    }

    @Test
    public void hoodNudgeStaysInServoRange() {
        Hood hood = new Hood(servo);
        hood.setPosition(0.5);
        hood.nudge(0.1);
        assertEquals(0.6, hood.position(), EXACT);
        hood.nudge(5.0);
        assertEquals(1.0, hood.position(), EXACT);
        // The extra push must not be remembered, or the hood would feel stuck at the end.
        hood.nudge(-0.1);
        assertEquals(0.9, hood.position(), EXACT);
        hood.nudge(-5.0);
        assertEquals(0.0, hood.position(), EXACT);
    }

    @Test
    public void hoodMovesWhenUpdated() {
        Hood hood = new Hood(servo);
        hood.setPosition(0.1);
        for (int i = 0; i < 200; i++) hood.update(DT);
        assertEquals(0.1, lastWrite(), EXACT);
    }

    // ----- FlowerBar -----

    @Test
    public void flowerBarStartsStowedAndToggles() {
        FlowerBar bar = new FlowerBar(servo);
        assertFalse(bar.isDown());
        assertEquals(RobotConstants.FlowerBar.STOWED, lastWrite(), EXACT);

        bar.toggle();
        assertTrue(bar.isDown());
        for (int i = 0; i < 200; i++) bar.update(DT);
        assertEquals(RobotConstants.FlowerBar.DOWN, lastWrite(), EXACT);

        bar.toggle();
        assertFalse(bar.isDown());
        bar.finishMove();
        assertEquals(RobotConstants.FlowerBar.STOWED, lastWrite(), EXACT);
    }

    // ----- Helpers -----

    private double lastWrite() {
        return writes.get(writes.size() - 1);
    }

    /** A pretend servo that only remembers what setPosition() was given. */
    private static Servo fakeServo(List<Double> writes) {
        return (Servo) Proxy.newProxyInstance(
                Servo.class.getClassLoader(),
                new Class<?>[] {Servo.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setPosition")) {
                        writes.add((Double) args[0]);
                        return null;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
