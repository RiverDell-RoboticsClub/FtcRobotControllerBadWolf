package org.firstinspires.ftc.teamcode.statemachine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.subsystems.Gate;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.ShooterController;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;

/** Runs the state machine with pretend motors and a pretend clock. */
public class RobotStateMachineTest {

    private static final double SHOOT_RPM = 3000.0;
    private static final double IDLE_RPM = RobotConstants.Shooter.IDLE_RPM;
    private static final double TIMEOUT_S = RobotConstants.Shooter.SPIN_UP_TIMEOUT_S;
    private static final double SHOOT_TIME_S = RobotConstants.Shooter.SHOOT_TIME_S;

    /** The speed the pretend shooter encoder reads, rpm. */
    private double wheelRpm = IDLE_RPM;

    private Intake intake;
    private Transfer transfer;
    private Gate gate;
    private ShooterController shooter;
    private RobotStateMachine machine;
    private RobotStateMachine.Inputs in;

    @Before
    public void setUp() {
        intake = new Intake(fakeMotor());
        transfer = new Transfer(fakeMotor());
        gate = new Gate(fakeServo());
        shooter = new ShooterController(shooterConfig(), fakeMotor(), () -> 12.0);
        machine = new RobotStateMachine(intake, transfer, gate, shooter);
        in = new RobotStateMachine.Inputs();
        in.shootRpm = SHOOT_RPM;
    }

    @Test
    public void nextStatePutsTheSequenceFirstThenOuttakeThenIntake() {
        for (boolean i : new boolean[] {false, true}) {
            for (boolean o : new boolean[] {false, true}) {
                assertEquals(RobotState.SHOOTING,
                        RobotStateMachine.nextState(ShootSequence.Phase.SHOOT, i, o));
                assertEquals(RobotState.SPINNING_UP,
                        RobotStateMachine.nextState(ShootSequence.Phase.SPIN_UP, i, o));
            }
        }
        ShootSequence.Phase idle = ShootSequence.Phase.IDLE;
        assertEquals(RobotState.IDLE, RobotStateMachine.nextState(idle, false, false));
        assertEquals(RobotState.INTAKING, RobotStateMachine.nextState(idle, true, false));
        assertEquals(RobotState.OUTTAKING, RobotStateMachine.nextState(idle, false, true));
        assertEquals(RobotState.OUTTAKING, RobotStateMachine.nextState(idle, true, true));
    }

    @Test
    public void idlesAtIdleRpmWithTheGateShut() {
        loop(0.0);
        assertState(RobotState.IDLE, false);
        assertEquals(IDLE_RPM, shooter.getTargetRpm(), 1e-9);
        assertTrue(shooter.isShooterOn());
        assertFeedStopped();
    }

    @Test
    public void intakeAndOuttakeRunBothMotorsWithTheGateShut() {
        in.intake = true;
        loop(0.0);
        assertState(RobotState.INTAKING, false);
        assertTrue(intake.power() > 0 && transfer.power() > 0);

        in.outtake = true;
        loop(0.1);
        assertState(RobotState.OUTTAKING, false);
        assertTrue(intake.power() < 0 && transfer.power() < 0);
    }

    @Test
    public void beingAtIdleSpeedDoesNotCountAsReadyToShoot() {
        loop(0.0);
        assertTrue("the wheel is at its idle target", shooter.isAtTarget());

        pressY(0.1);
        assertState(RobotState.SPINNING_UP, false);
        assertEquals(SHOOT_RPM, shooter.getTargetRpm(), 1e-9);
        loop(0.2);
        assertState(RobotState.SPINNING_UP, false);

        // Cancel, settle at idle, and try again: the second time must be just as safe.
        pressY(0.3);
        assertState(RobotState.IDLE, false);
        loop(0.4);
        pressY(0.5);
        assertState(RobotState.SPINNING_UP, false);
    }

    @Test
    public void shootsOnceAtSpeedThenGoesBackToIdle() {
        loop(0.0);
        pressY(0.1);
        wheelRpm = SHOOT_RPM;
        loop(0.2);   // the shooter measures its new speed at the end of this loop
        assertState(RobotState.SPINNING_UP, false);

        loop(0.3);
        assertState(RobotState.SHOOTING, true);
        assertTrue(intake.power() > 0 && transfer.power() > 0);

        loop(0.3 + SHOOT_TIME_S - 0.05);
        assertState(RobotState.SHOOTING, true);
        assertTrue("later pollen get a boost", shooter.getTargetRpm() > SHOOT_RPM);

        loop(0.3 + SHOOT_TIME_S + 0.05);
        assertState(RobotState.IDLE, false);
        assertEquals(IDLE_RPM, shooter.getTargetRpm(), 1e-9);
        assertFeedStopped();
    }

    @Test
    public void shootsAnywayAfterTheTimeout() {
        pressY(0.0);
        loop(TIMEOUT_S - 0.05);
        assertState(RobotState.SPINNING_UP, false);
        loop(TIMEOUT_S + 0.05);
        assertState(RobotState.SHOOTING, true);
    }

    @Test
    public void outtakeCancelsTheSequence() {
        startShooting();
        in.outtake = true;
        loop(TIMEOUT_S + 0.2);
        assertState(RobotState.OUTTAKING, false);
        assertEquals(IDLE_RPM, shooter.getTargetRpm(), 1e-9);

        in.outtake = false;
        loop(TIMEOUT_S + 0.3);
        assertState(RobotState.IDLE, false);
    }

    @Test
    public void intakeStillRunsDuringSpinUpWithTheGateShut() {
        in.intake = true;
        pressY(0.0);
        assertState(RobotState.SPINNING_UP, false);
        assertTrue(intake.power() > 0 && transfer.power() > 0);

        in.intake = false;
        loop(0.1);
        assertState(RobotState.SPINNING_UP, false);
        assertFeedStopped();
    }

    @Test
    public void theGateToggleMovesOnlyTheGate() {
        in.gateOpen = true;
        loop(0.0);
        assertState(RobotState.IDLE, true);
        assertFeedStopped();
        assertEquals(IDLE_RPM, shooter.getTargetRpm(), 1e-9);

        in.outtake = true;
        loop(0.1);
        assertState(RobotState.OUTTAKING, true);

        in.outtake = false;
        in.gateOpen = false;
        loop(0.2);
        assertState(RobotState.IDLE, false);
    }

    @Test
    public void shooterOffStopsTheIdleButYStillShoots() {
        in.shooterOff = true;
        loop(0.0);
        assertFalse(shooter.isShooterOn());
        pressY(0.1);
        assertTrue(shooter.isShooterOn());
        assertState(RobotState.SPINNING_UP, false);
    }

    @Test
    public void aDeadEncoderCancelsTheSequenceButTheGateToggleStillWorks() {
        double oldDeadTime = RobotConstants.ShooterSafety.ENCODER_DEAD_S;
        RobotConstants.ShooterSafety.ENCODER_DEAD_S = 0.0;   // report the fault at once
        try {
            wheelRpm = 0.0;   // driven hard, but the encoder reads nothing
            pressY(0.0);
            assertState(RobotState.SPINNING_UP, false);
            for (int i = 0; i < 5; i++) shooter.update();
            assertTrue(shooter.encoderFault());

            loop(0.1);
            assertState(RobotState.IDLE, false);
            pressY(0.2);
            assertState(RobotState.IDLE, false);

            in.gateOpen = true;
            loop(0.3);
            assertState(RobotState.IDLE, true);
        } finally {
            RobotConstants.ShooterSafety.ENCODER_DEAD_S = oldDeadTime;
        }
    }

    @Test
    public void stopShutsEverythingDown() {
        startShooting();
        machine.stop();
        assertState(RobotState.IDLE, false);
        assertFalse(machine.sequence().running());
        assertFalse(shooter.isShooterOn());
        assertFeedStopped();
    }

    // ----- Helpers -----

    /** One loop in the same order as the OpModes: decide, then run the shooter. */
    private void loop(double nowS) {
        in.nowS = nowS;
        machine.update(in);
        shooter.update();
    }

    private void pressY(double nowS) {
        in.shootPressed = true;
        loop(nowS);
        in.shootPressed = false;
    }

    /** Gets to SHOOTING by the timeout. */
    private void startShooting() {
        pressY(0.0);
        loop(TIMEOUT_S + 0.1);
        assertState(RobotState.SHOOTING, true);
    }

    private void assertState(RobotState expected, boolean gateOpen) {
        assertEquals(expected, machine.state());
        assertEquals("gate open", gateOpen, gate.isOpen());
    }

    private void assertFeedStopped() {
        assertEquals(0.0, intake.power(), 1e-9);
        assertEquals(0.0, transfer.power(), 1e-9);
    }

    /** 60 ticks per turn makes ticks per second equal rpm. No filtering, so readings are instant. */
    private static ShooterController.Config shooterConfig() {
        ShooterController.Config c = new ShooterController.Config();
        c.label = "Test";
        c.ticksPerRev = 60.0;
        c.kF = 1.0;
        c.ffReferenceVoltage = 12.0;
        c.ffReferenceMaxTicksPerSec = 6000.0;
        c.rpmFilterAlpha = 1.0;
        c.powerSmoothingAlpha = 1.0;
        c.rpmTolerance = 75.0;
        c.targetRpm = SHOOT_RPM;
        return c;
    }

    private DcMotorEx fakeMotor() {
        return (DcMotorEx) Proxy.newProxyInstance(DcMotorEx.class.getClassLoader(),
                new Class<?>[] {DcMotorEx.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getVelocity")) return wheelRpm;
                    return zeroFor(method.getReturnType());
                });
    }

    private static Servo fakeServo() {
        return (Servo) Proxy.newProxyInstance(Servo.class.getClassLoader(),
                new Class<?>[] {Servo.class}, (proxy, method, args) -> zeroFor(method.getReturnType()));
    }

    /** A proxy must return a value of the right type, or null for void and objects. */
    private static Object zeroFor(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == double.class) return 0.0;
        return null;
    }
}
