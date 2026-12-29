package org.firstinspires.ftc.teamcode.statemachine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.aim.FieldTargets;
import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.statemachine.TurretStateMachine.State;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;

/**
 * Checks the auto aim against angles worked out by hand.
 * The RED hive is at x = -12.75 and the BLUE hive at x = +12.75. Their cells are at y = +-9.264.
 */
public class TurretStateMachineTest {
    private static final double STEP = RobotConstants.Turret.NUDGE_STEP_DEG;
    private static final double MAX = RobotConstants.Turret.NUDGE_MAX_DEG;
    private static final double HOLD = RobotConstants.Turret.RESET_HOLD_S;

    private final double savedXOffset = RobotConstants.Turret.X_OFFSET_IN;
    private final double savedYOffset = RobotConstants.Turret.Y_OFFSET_IN;
    private final double savedBallSpeed = RobotConstants.Turret.BALL_GROUND_SPEED_IN_PER_S;

    private final double[] leftPosition = new double[1];
    private final double[] rightPosition = new double[1];
    private Turret turret;
    private TurretStateMachine machine;

    @Before
    public void setUp() {
        // The angles below are for a turret in the robot's centre and no lead.
        RobotConstants.Turret.X_OFFSET_IN = 0.0;
        RobotConstants.Turret.Y_OFFSET_IN = 0.0;
        RobotConstants.Turret.BALL_GROUND_SPEED_IN_PER_S = 0.0;
        turret = new Turret(fakeServo(leftPosition), fakeServo(rightPosition));
        machine = new TurretStateMachine(turret);
    }

    @After
    public void restoreConstants() {
        RobotConstants.Turret.X_OFFSET_IN = savedXOffset;
        RobotConstants.Turret.Y_OFFSET_IN = savedYOffset;
        RobotConstants.Turret.BALL_GROUND_SPEED_IN_PER_S = savedBallSpeed;
    }

    @Test
    public void redTracksTheRedHive() {
        update(belowRedHive(0.0), Alliance.RED, 0.0);
        assertEquals(State.TRACKING, machine.state());
        assertEquals(FieldTargets.Cell.SOUTH, machine.cell());
        assertEquals(40.0 - 9.264, machine.distanceIn(), 1e-6);
        assertAimed(90.0);
    }

    @Test
    public void blueTracksTheBlueHive() {
        update(new Pose(12.75, 40.0, 0.0), Alliance.BLUE, 0.0);
        assertEquals(FieldTargets.Cell.NORTH, machine.cell());
        assertAimed(-90.0);
    }

    @Test
    public void startsOnTheKickoffCellOfEachAlliance() {
        update(null, Alliance.RED, 0.0);
        assertEquals(FieldTargets.Cell.SOUTH, machine.cell());
        update(null, Alliance.BLUE, 0.1);
        assertEquals(FieldTargets.Cell.NORTH, machine.cell());
    }

    @Test
    public void cellFollowsTheRobotEvenInManual() {
        machine.toggleManual();
        update(new Pose(-50.0, 30.0, 0.0), Alliance.RED, 0.0);
        assertEquals(FieldTargets.Cell.NORTH, machine.cell());
        update(new Pose(-50.0, -30.0, 0.0), Alliance.RED, 0.1);
        assertEquals(FieldTargets.Cell.SOUTH, machine.cell());
        assertEquals(State.LOCKED_FORWARD, machine.state());
    }

    @Test
    public void turretTurnsBackAsTheRobotTurns() {
        update(belowRedHive(60.0), Alliance.RED, 0.0);
        assertAimed(30.0);
        update(belowRedHive(120.0), Alliance.RED, 0.1);
        assertAimed(-30.0);
    }

    @Test
    public void leadsAgainstTheRobotsMotion() {
        RobotConstants.Turret.BALL_GROUND_SPEED_IN_PER_S = 200.0;
        machine.update(belowRedHive(0.0), 20.0, 0.0, Alliance.RED, 0.0);
        // Moving +X, so aim toward -X, which is further left, by about atan(20 / 200) = 5.71 degrees.
        assertEquals(95.71, turret.commandDeg(), 0.1);
    }

    @Test
    public void noPoseHoldsTheLastAimAndStillNudges() {
        update(belowRedHive(60.0), Alliance.RED, 0.0);
        update(null, Alliance.RED, 0.1);
        assertEquals(State.HOLDING, machine.state());
        assertTrue(Double.isNaN(machine.distanceIn()));
        assertAimed(30.0);

        machine.nudge(+1);
        update(null, Alliance.RED, 0.2);
        update(null, Alliance.RED, 0.3);   // the nudge must not add up every loop
        assertAimed(30.0 + STEP);
    }

    @Test
    public void nudgeLeftIsPositiveAndStopsAtTheMaximum() {
        machine.nudge(+1);
        update(belowRedHive(90.0), Alliance.RED, 0.0);
        assertAimed(STEP);

        for (int i = 0; i < 100; i++) machine.nudge(+1);
        assertEquals(MAX, machine.nudgeDeg(), 1e-6);
        for (int i = 0; i < 200; i++) machine.nudge(-1);
        assertEquals(-MAX, machine.nudgeDeg(), 1e-6);
    }

    @Test
    public void manualLocksForwardThenReturnsToTracking() {
        machine.nudge(+1);
        machine.toggleManual();
        update(belowRedHive(0.0), Alliance.RED, 0.0);
        assertEquals(State.LOCKED_FORWARD, machine.state());
        assertAimed(0.0);

        machine.toggleManual();
        update(belowRedHive(0.0), Alliance.RED, 0.1);
        assertEquals(State.TRACKING, machine.state());
        assertAimed(90.0 + STEP);
    }

    @Test
    public void resetCentresForItsHoldTimeAndClearsTheNudge() {
        machine.nudge(+1);
        update(belowRedHive(0.0), Alliance.RED, 10.0);
        machine.startReset(10.0);

        update(belowRedHive(0.0), Alliance.RED, 10.0);
        assertAimed(0.0);
        update(belowRedHive(0.0), Alliance.RED, 10.0 + HOLD - 0.01);
        assertEquals(State.RESETTING, machine.state());

        update(belowRedHive(0.0), Alliance.RED, 10.0 + HOLD + 0.01);
        assertEquals(State.TRACKING, machine.state());
        assertAimed(90.0);
    }

    @Test
    public void manualWinsOverAReset() {
        machine.startReset(0.0);
        machine.toggleManual();
        update(belowRedHive(0.0), Alliance.RED, 0.1);
        assertEquals(State.LOCKED_FORWARD, machine.state());
    }

    private void update(Pose pose, Alliance alliance, double nowS) {
        machine.update(pose, 0.0, 0.0, alliance, nowS);
    }

    /** From here the RED south cell is at a field bearing of exactly 90 degrees. */
    private static Pose belowRedHive(double headingDeg) {
        return new Pose(-12.75, -40.0, Math.toRadians(headingDeg));
    }

    /** Checks the commanded angle, and that both servos are really sent there. */
    private void assertAimed(double expectedDeg) {
        assertEquals(expectedDeg, turret.commandDeg(), 1e-6);
        turret.finishMove();
        double expectedPosition = Turret.servoPositionFor(expectedDeg);
        assertEquals(expectedPosition, leftPosition[0], 1e-3);
        assertEquals(expectedPosition, rightPosition[0], 1e-3);
    }

    /** A servo that only remembers the last position it was sent. */
    private static Servo fakeServo(double[] position) {
        return (Servo) Proxy.newProxyInstance(Servo.class.getClassLoader(), new Class<?>[] {Servo.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setPosition")) position[0] = (Double) args[0];
                    if (method.getReturnType() == double.class) return position[0];
                    if (method.getReturnType() == int.class) return 0;
                    return null;
                });
    }
}
