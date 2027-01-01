package org.firstinspires.ftc.teamcode.subsystems;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.junit.After;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public class TurretTest {

    private static final double DT = 0.02;
    /** Written out here, not read from RobotConstants, so a wrong gear there fails the test. */
    private static final double RATIO = (59.0 / 12.0) * (44.0 / 90.0);
    private static final double FACING_UP = Math.toRadians(90.0);

    private final double savedXOffset = RobotConstants.Turret.X_OFFSET_IN;
    private final double savedYOffset = RobotConstants.Turret.Y_OFFSET_IN;

    private final List<Double> leftWrites = new ArrayList<>();
    private final List<Double> rightWrites = new ArrayList<>();
    private final List<PwmControl.PwmRange> pwmRanges = new ArrayList<>();
    private final Turret turret = new Turret(fakeServo(leftWrites, pwmRanges), fakeServo(rightWrites, pwmRanges));

    /** A servo that only remembers the positions and pulse ranges it was given. */
    private static Servo fakeServo(List<Double> writes, List<PwmControl.PwmRange> ranges) {
        return (Servo) Proxy.newProxyInstance(TurretTest.class.getClassLoader(),
                new Class<?>[]{Servo.class, PwmControl.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setPosition")) writes.add((Double) args[0]);
                    if (method.getName().equals("setPwmRange")) ranges.add((PwmControl.PwmRange) args[0]);
                    return null;
                });
    }

    @After
    public void restoreOffsets() {
        setOffsets(savedXOffset, savedYOffset);
    }

    private static void setOffsets(double x, double y) {
        RobotConstants.Turret.X_OFFSET_IN = x;
        RobotConstants.Turret.Y_OFFSET_IN = y;
    }

    private void runLoops(int loops) {
        for (int i = 0; i < loops; i++) turret.update(DT);
    }

    private static double last(List<Double> writes) {
        return writes.get(writes.size() - 1);
    }

    @Test
    public void gearRatioIsAbout2Point4() {
        assertEquals(RATIO, RobotConstants.Turret.TURRET_DEG_PER_SERVO_DEG, 1e-9);
        assertEquals(2.4037, RATIO, 1e-4);
    }

    @Test
    public void startsCentredWithTheFullPulseRange() {
        assertEquals(0.5, last(leftWrites), 1e-9);
        assertEquals(0.5, last(rightWrites), 1e-9);
        assertEquals("both servos", 2, pwmRanges.size());
        for (PwmControl.PwmRange range : pwmRanges) {
            assertEquals(500.0, range.usPulseLower, 1e-9);
            assertEquals(2500.0, range.usPulseUpper, 1e-9);
        }
    }

    @Test
    public void servoPositionUsesTheGearRatio() {
        assertEquals(0.5 + (90.0 / RATIO) / 270.0, Turret.servoPositionFor(90.0), 1e-9);
        assertEquals(0.5 - (90.0 / RATIO) / 270.0, Turret.servoPositionFor(-90.0), 1e-9);
    }

    @Test
    public void limitsKeepTheWiresFromWindingUp() {
        assertEquals(-170.0, Turret.minDeg(), 0.01);
        assertEquals(170.0, Turret.maxDeg(), 0.01);
    }

    @Test
    public void bothServosAlwaysGetTheSamePosition() {
        double[] targets = {90.0, -120.0, 179.0, 3.0};
        for (double target : targets) {
            turret.setAngleDeg(target);
            runLoops(15);
        }
        turret.finishMove();
        assertTrue(leftWrites.size() > 60);
        assertEquals(leftWrites, rightWrites);
        assertEquals(Turret.servoPositionFor(3.0), last(leftWrites), 1e-9);
    }

    @Test
    public void settingAnAngleMovesNothingUntilUpdate() {
        int writesBefore = leftWrites.size();
        turret.setAngleDeg(45.0);
        assertEquals(writesBefore, leftWrites.size());
        assertEquals(0.0, turret.setpointDeg(), 1e-9);
        assertEquals(45.0, turret.commandDeg(), 1e-9);
    }

    @Test
    public void pastTheLimitStopsAtTheLimitAndIsNeverOnTarget() {
        assertFalse(turret.setAngleDeg(175.0));
        runLoops(200);
        assertEquals(Turret.maxDeg(), turret.commandDeg(), 1e-9);
        assertEquals("it did reach the limit", Turret.maxDeg(), turret.estimatedAngleDeg(), 0.01);
        assertEquals(0.5 + (170.0 / RATIO) / 270.0, last(leftWrites), 1e-6);
        assertFalse(turret.isReachable());
        assertFalse(turret.isOnTarget());
    }

    @Test
    public void targetCrossingBehindStaysOnTheSameSide() {
        turret.setAngleDeg(179.0);
        assertFalse(turret.setAngleDeg(-179.0));
        assertEquals(Turret.maxDeg(), turret.commandDeg(), 1e-9);

        turret.setAngleDeg(-100.0);
        assertFalse(turret.setAngleDeg(179.0));
        assertEquals(Turret.minDeg(), turret.commandDeg(), 1e-9);
    }

    @Test
    public void aBigJumpIsGradual() {
        double topSpeedStep = RobotConstants.Turret.MAX_SPEED_DEG_PER_S * DT;
        turret.setAngleDeg(90.0);
        turret.update(DT);
        double previous = turret.setpointDeg();
        assertTrue("starts slowly, moved " + previous, previous > 0.0 && previous < 1.0);
        for (int i = 0; i < 100; i++) {
            turret.update(DT);
            double step = turret.setpointDeg() - previous;
            assertTrue("step was " + step, step >= -1e-9 && step <= topSpeedStep + 1e-6);
            previous = turret.setpointDeg();
        }
        assertEquals(90.0, turret.setpointDeg(), 1e-9);
    }

    @Test
    public void followingASlowTargetHasNoLag() {
        for (int i = 1; i <= 40; i++) {
            turret.setAngleDeg(3.6 * i);   // 180 degrees per second, under the top speed
            turret.update(DT);
            assertEquals(3.6 * i, turret.setpointDeg(), 1e-9);
        }
    }

    @Test
    public void estimateReachesTheTargetAndThenItIsOnTarget() {
        assertTrue(turret.setAngleDeg(90.0));
        turret.update(DT);
        assertFalse("cannot be there after one loop", turret.isOnTarget());
        runLoops(100);
        assertEquals(90.0, turret.estimatedAngleDeg(), 0.01);
        assertTrue(turret.isOnTarget());
    }

    @Test
    public void finishMoveSendsTheServosAllTheWay() {
        turret.setAngleDeg(90.0);
        turret.finishMove();
        assertEquals(Turret.servoPositionFor(90.0), last(leftWrites), 1e-9);
        turret.update(DT);
        assertEquals("the next loop does not start the move again", 90.0, turret.setpointDeg(), 1e-9);
    }

    @Test
    public void angleToTargetAllowsForTheHeading() {
        setOffsets(0.0, 0.0);
        assertEquals(90.0, Turret.angleToTargetDeg(0, 0, 0, 0, 10), 1e-9);
        assertEquals(0.0, Turret.angleToTargetDeg(5, 5, FACING_UP, 5, 20), 1e-9);
        assertEquals(-90.0, Turret.angleToTargetDeg(0, 0, FACING_UP, 10, 0), 1e-9);
    }

    @Test
    public void angleToTargetTakesTheShortWayRound() {
        setOffsets(0.0, 0.0);
        // Heading 170, target at bearing -170: 20 degrees to the left, not 340 to the right.
        double bearing = Math.toRadians(-170.0);
        assertEquals(20.0, Turret.angleToTargetDeg(0, 0, Math.toRadians(170.0),
                10 * Math.cos(bearing), 10 * Math.sin(bearing)), 1e-9);
    }

    @Test
    public void distanceAndAngleAreMeasuredFromTheTurretNotTheRobotCentre() {
        // 3 in forward and 4 in left. With the robot facing +Y, that puts the turret at (-4, 3).
        setOffsets(3.0, 4.0);
        assertEquals(10.0, Turret.distanceToTargetIn(0, 0, FACING_UP, -4, 13), 1e-9);
        assertEquals(0.0, Turret.angleToTargetDeg(0, 0, FACING_UP, -4, 13), 1e-9);
    }
}
