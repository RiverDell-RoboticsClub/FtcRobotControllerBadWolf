package org.firstinspires.ftc.teamcode.subsystems;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;

/** The second motor copies the first, and is cut when the two fight over the flywheel. */
public class SecondShooterMotorTest {

    private static final double DT = 0.02;
    private static final double TICKS_PER_REV = 28.0;
    private static final double FAST = 1500.0;   // ticks per second, about 3200 rpm

    private final FakeMotor first = new FakeMotor();
    private final FakeMotor second = new FakeMotor();
    private SecondShooterMotor secondShooter;
    private double savedShare;

    @Before
    public void setUp() {
        savedShare = RobotConstants.Shooter.SHOOTER_2_POWER;
        RobotConstants.Shooter.SHOOTER_2_POWER = 1.0;
        secondShooter = new SecondShooterMotor(first.motor, second.motor, TICKS_PER_REV);
    }

    @After
    public void restoreConstants() {
        RobotConstants.Shooter.SHOOTER_2_POWER = savedShare;
    }

    @Test
    public void copiesTheFirstMotorsPower() {
        spin(FAST, FAST);
        run(0.8, 1);
        assertEquals(0.8, second.power, 1e-9);
        run(0.5, 1);
        assertEquals(0.5, second.power, 1e-9);
        secondShooter.stop();
        assertEquals(0.0, second.power, 1e-9);
    }

    @Test
    public void usesItsShareOfThePower() {
        RobotConstants.Shooter.SHOOTER_2_POWER = 0.5;
        spin(FAST, FAST);
        run(0.8, 1);
        assertEquals(0.4, second.power, 1e-9);
    }

    @Test
    public void healthySpinningIsNeverAFault() {
        spin(FAST, FAST);
        run(0.8, 1000);
        assertFalse(secondShooter.fault());
        assertEquals(0.8, second.power, 1e-9);
    }

    @Test
    public void oppositeEncodersCutItAfterAQuarterSecond() {
        spin(FAST, -FAST);
        run(0.8, 11);   // 0.22 s
        assertFalse("too early", secondShooter.fault());
        run(0.8, 3);    // 0.28 s
        assertTrue(secondShooter.fault());
        assertEquals(0.0, second.power, 1e-9);
    }

    @Test
    public void bothStalledCutsIt() {
        spin(0.0, 0.0);
        run(0.8, 14);
        assertTrue(secondShooter.fault());
        assertEquals(0.0, second.power, 1e-9);
    }

    @Test
    public void staysOffAfterAFault() {
        spin(FAST, -FAST);
        run(0.8, 14);
        spin(FAST, FAST);
        run(0.8, 100);
        assertTrue(secondShooter.fault());
        assertEquals(0.0, second.power, 1e-9);
    }

    @Test
    public void aStoppedWheelAtLowPowerIsNotAFight() {
        spin(0.0, 0.0);
        run(0.0, 100);
        run(0.1, 100);
        assertFalse(secondShooter.fault());
    }

    @Test
    public void oneLongLoopIsNotAFight() {
        spin(0.0, 0.0);
        secondShooter.update(0.8, 5.0);
        assertFalse(secondShooter.fault());
        assertEquals(0.8, second.power, 1e-9);
    }

    private void spin(double firstTicksPerS, double secondTicksPerS) {
        first.velocity = firstTicksPerS;
        second.velocity = secondTicksPerS;
    }

    private void run(double power, int loops) {
        for (int i = 0; i < loops; i++) secondShooter.update(power, DT);
    }

    /** Remembers its power and reports whatever speed the test gives it. */
    private static final class FakeMotor {
        double power = Double.NaN;
        double velocity = 0.0;

        final DcMotorEx motor = (DcMotorEx) Proxy.newProxyInstance(
                DcMotorEx.class.getClassLoader(), new Class<?>[] {DcMotorEx.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setPower":
                            power = (Double) args[0];
                            return null;
                        case "getVelocity":
                            return velocity;
                        case "setMode":
                        case "setZeroPowerBehavior":
                            return null;
                        default:
                            throw new UnsupportedOperationException(method.getName());
                    }
                });
    }
}
