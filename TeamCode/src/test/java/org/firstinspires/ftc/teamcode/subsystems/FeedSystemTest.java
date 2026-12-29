package org.firstinspires.ftc.teamcode.subsystems;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Checks the parts that move pollen to the shooter: the intake, the transfer and the gate. */
public class FeedSystemTest {

    private final double oldIntake = RobotConstants.Feed.INTAKE_POWER;
    private final double oldOuttake = RobotConstants.Feed.OUTTAKE_POWER;
    private final double oldTransferIntake = RobotConstants.Feed.TRANSFER_INTAKE_POWER;
    private final double oldIntakeShoot = RobotConstants.Feed.INTAKE_SHOOT_POWER;
    private final double oldTransferShoot = RobotConstants.Feed.TRANSFER_SHOOT_POWER;

    /** Every call the fake motor or servo received, for example "setPower 1.0". */
    private final List<String> calls = new ArrayList<>();

    /** The real powers are all 1.0. Make them different so a mixed-up constant fails a test. */
    @Before
    public void makePowersDifferent() {
        RobotConstants.Feed.INTAKE_POWER = 0.9;
        RobotConstants.Feed.OUTTAKE_POWER = 0.8;
        RobotConstants.Feed.TRANSFER_INTAKE_POWER = 0.7;
        RobotConstants.Feed.INTAKE_SHOOT_POWER = 0.6;
        RobotConstants.Feed.TRANSFER_SHOOT_POWER = 0.5;
    }

    @After
    public void restorePowers() {
        RobotConstants.Feed.INTAKE_POWER = oldIntake;
        RobotConstants.Feed.OUTTAKE_POWER = oldOuttake;
        RobotConstants.Feed.TRANSFER_INTAKE_POWER = oldTransferIntake;
        RobotConstants.Feed.INTAKE_SHOOT_POWER = oldIntakeShoot;
        RobotConstants.Feed.TRANSFER_SHOOT_POWER = oldTransferShoot;
    }

    @Test
    public void intakeSendsTheRightPowers() {
        Intake intake = new Intake(fake(DcMotorEx.class, calls));

        intake.intake();
        checkPower(RobotConstants.Feed.INTAKE_POWER, intake.power());
        intake.outtake();
        checkPower(-RobotConstants.Feed.OUTTAKE_POWER, intake.power());
        intake.feedShooter();
        checkPower(RobotConstants.Feed.INTAKE_SHOOT_POWER, intake.power());
        intake.stop();
        checkPower(0.0, intake.power());
    }

    @Test
    public void transferSendsTheRightPowers() {
        Transfer transfer = new Transfer(fake(DcMotorEx.class, calls));

        transfer.intake();
        checkPower(RobotConstants.Feed.TRANSFER_INTAKE_POWER, transfer.power());
        transfer.outtake();
        checkPower(-RobotConstants.Feed.OUTTAKE_POWER, transfer.power());
        transfer.feedShooter();
        checkPower(RobotConstants.Feed.TRANSFER_SHOOT_POWER, transfer.power());
        transfer.stop();
        checkPower(0.0, transfer.power());
    }

    @Test
    public void motorsAreSetUpAndStopped() {
        new Intake(fake(DcMotorEx.class, calls));
        checkMotorSetUp(RobotConstants.Feed.INTAKE_DIRECTION);

        calls.clear();
        new Transfer(fake(DcMotorEx.class, calls));
        checkMotorSetUp(RobotConstants.Feed.TRANSFER_DIRECTION);
    }

    @Test
    public void samePowerIsSentOnlyOnceButAnEditIsSent() {
        Intake intake = new Intake(fake(DcMotorEx.class, calls));
        Transfer transfer = new Transfer(fake(DcMotorEx.class, calls));
        calls.clear();

        intake.intake();
        intake.intake();
        transfer.intake();
        transfer.intake();
        assertEquals(Arrays.asList("setPower 0.9", "setPower 0.7"), calls);

        RobotConstants.Feed.INTAKE_POWER = 0.4;
        intake.intake();
        checkPower(0.4, intake.power());
    }

    @Test
    public void gateStartsClosed() {
        Gate gate = new Gate(fake(Servo.class, calls));

        assertFalse(gate.isOpen());
        assertEquals(Arrays.asList("setPosition " + RobotConstants.Gate.CLOSED), calls);
    }

    @Test
    public void gateOpensAndClosesWithoutRepeats() {
        Gate gate = new Gate(fake(Servo.class, calls));
        calls.clear();

        gate.open();
        gate.open();
        assertTrue(gate.isOpen());
        gate.close();
        gate.close();
        assertFalse(gate.isOpen());
        assertEquals(Arrays.asList(
                "setPosition " + RobotConstants.Gate.OPEN,
                "setPosition " + RobotConstants.Gate.CLOSED), calls);
    }

    /** Checks the power the motor received and the power the class reports. */
    private void checkPower(double expected, double reported) {
        assertEquals("setPower " + expected, calls.get(calls.size() - 1));
        assertEquals(expected, reported, 0.0);
    }

    private void checkMotorSetUp(DcMotor.Direction direction) {
        assertTrue(calls.contains("setDirection " + direction));
        assertTrue(calls.contains("setMode " + DcMotor.RunMode.RUN_WITHOUT_ENCODER));
        assertTrue(calls.contains("setZeroPowerBehavior " + DcMotor.ZeroPowerBehavior.BRAKE));
        assertTrue(calls.contains("setPower 0.0"));
    }

    /** Makes a pretend motor or servo that writes down every call. It only supports setters. */
    private static <T> T fake(Class<T> type, List<String> calls) {
        InvocationHandler writeDown = (proxy, method, args) -> {
            calls.add(method.getName() + " " + args[0]);
            return null;
        };
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type}, writeDown));
    }
}
