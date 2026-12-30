package org.firstinspires.ftc.teamcode.subsystems;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;

/** Checks the flywheel controller with a pretend motor whose speed the test chooses. */
public class ShooterControllerTest {
    private static final double TICKS_PER_REV = 28.0;

    private final FakeMotor fake = new FakeMotor();
    private double volts = 12.0;
    private double savedDeadS;

    @Before
    public void shortenEncoderCheck() {
        savedDeadS = RobotConstants.ShooterSafety.ENCODER_DEAD_S;
        RobotConstants.ShooterSafety.ENCODER_DEAD_S = 0.08; // so the tests do not wait half a second each
    }

    @After
    public void restoreEncoderCheck() {
        RobotConstants.ShooterSafety.ENCODER_DEAD_S = savedDeadS;
    }

    @Test
    public void noPowerWhenNeverSwitchedOn() {
        ShooterController shooter = shooter(ShooterGains.SHOOTER);
        shooter.setTargetRpm(3000);
        shooter.update();
        assertEquals(0.0, fake.power, 0.0);
    }

    @Test
    public void powerFallsToExactlyZeroWhenSwitchedOff() {
        ShooterController shooter = shooter(ShooterGains.SHOOTER);
        shooter.setTargetRpm(3000);
        shooter.setShooterOn(true);
        shooter.update();
        assertEquals(1.0, fake.power, 0.0);

        shooter.setShooterOn(false);
        for (int i = 0; i < 20; i++) shooter.update();
        assertEquals(0.0, fake.power, 0.0);
    }

    /** The auto-tuner runs one update after switching off, then waits. Leftover power would look like a dead encoder. */
    @Test
    public void oneUpdateAfterSwitchingOffForgetsTheOldPower() throws Exception {
        ShooterController.Config config = plainConfig();
        config.powerSmoothingAlpha = 0.5;
        ShooterController shooter = shooter(config);
        shooter.setTargetRpm(5000);   // needs about 0.83 power, so half of it is still over the check's 0.3
        shooter.setShooterOn(true);
        fake.setRpm(5000);
        for (int i = 0; i < 20; i++) shooter.update();
        assertTrue(fake.power > 0.3);

        shooter.setShooterOn(false);
        shooter.update();

        fake.setRpm(0);      // the wheel coasts to a stop while nobody calls update()
        Thread.sleep(100);   // longer than the shortened encoder check
        shooter.setShooterOn(true);
        shooter.update();
        assertFalse(shooter.encoderFault());
    }

    @Test
    public void neverNegativeWhenFarAboveTarget() {
        ShooterController.Config config = plainConfig(); // no bang-bang: tests the PID's own limit
        config.kP = 0.01;
        ShooterController shooter = shooter(config);
        shooter.setTargetRpm(500);
        shooter.setShooterOn(true);
        fake.setRpm(3000);
        for (int i = 0; i < 10; i++) shooter.update();
        assertEquals(0.0, fake.power, 0.0);
        assertTrue("lowest power sent was " + fake.lowestPower, fake.lowestPower >= 0.0);
    }

    @Test
    public void bangBangGivesFullPowerAtOnceWhenFarBelow() {
        ShooterController.Config config = plainConfig();
        config.bangBangRpm = 100;
        config.bangBangMinTargetRpm = 1000;
        config.powerSmoothingAlpha = 0.5; // smoothing must not slow bang-bang down
        ShooterController shooter = shooter(config);
        shooter.setTargetRpm(3000);
        shooter.setShooterOn(true);
        fake.setRpm(2000);
        shooter.update();
        assertEquals(1.0, fake.power, 0.0);
    }

    @Test
    public void noBangBangAtASlowTarget() {
        ShooterController.Config config = plainConfig();
        config.bangBangRpm = 50;
        config.bangBangMinTargetRpm = 1000;
        ShooterController shooter = shooter(config);
        shooter.setTargetRpm(100);
        shooter.setShooterOn(true);
        shooter.update();
        assertTrue("power was " + fake.power, fake.power > 0 && fake.power < 0.1);
    }

    @Test
    public void feedforwardGoesUpWhenTheBatteryIsLow() {
        ShooterController.Config config = plainConfig();
        config.kS = 0.05;
        ShooterController shooter = shooter(config);
        shooter.setTargetRpm(3000); // half of the 6000 rpm top speed
        shooter.setShooterOn(true);
        fake.setRpm(3000);
        shooter.update();
        assertEquals(0.55, fake.power, 1e-6);

        volts = 10.0;
        shooter.update();
        assertEquals(0.55 * 12.0 / 10.0, fake.power, 1e-6);
    }

    @Test
    public void atTargetUsesTheTolerance() {
        ShooterController shooter = shooter(plainConfig()); // tolerance 75 rpm
        shooter.setTargetRpm(3000);
        fake.setRpm(2930);
        shooter.update();
        assertTrue(shooter.isAtTarget());
        fake.setRpm(2920);
        shooter.update();
        assertFalse(shooter.isAtTarget());
    }

    @Test
    public void scheduledGainBlendsBetweenPointsAndHoldsTheEnds() {
        double[] rpms = {500, 2500};
        double[] gains = {0.006, Double.NaN}; // NaN = the plain gain, 0.02
        assertEquals(0.006, ShooterController.scheduledGain(rpms, gains, 0.02, 100), 1e-12);
        assertEquals(0.006, ShooterController.scheduledGain(rpms, gains, 0.02, 500), 1e-12);
        assertEquals(0.013, ShooterController.scheduledGain(rpms, gains, 0.02, 1500), 1e-12);
        assertEquals(0.02, ShooterController.scheduledGain(rpms, gains, 0.02, 2500), 1e-12);
        assertEquals(0.02, ShooterController.scheduledGain(rpms, gains, 0.02, 4000), 1e-12);
        assertEquals(0.02, ShooterController.scheduledGain(null, null, 0.02, 1500), 1e-12);
    }

    @Test
    public void deadEncoderFaultsStaysFaultedAndUsesFeedforwardOnly() throws Exception {
        ShooterController.Config config = plainConfig();
        config.kP = 0.01;
        ShooterController shooter = shooter(config);
        shooter.setTargetRpm(3000);
        shooter.setShooterOn(true);
        fake.setRpm(0);
        shooter.update();
        assertFalse("must not fault at once", shooter.encoderFault());
        runFor(shooter, 0.15);
        assertTrue(shooter.encoderFault());
        assertFalse(shooter.encoderReversed());
        assertEquals("feedforward only", 0.5, fake.power, 1e-6);

        fake.setRpm(3000);
        shooter.update();
        assertTrue("the fault must stay", shooter.encoderFault());
    }

    @Test
    public void backwardsEncoderFaults() throws Exception {
        ShooterController shooter = shooter(plainConfig());
        shooter.setTargetRpm(3000);
        shooter.setShooterOn(true);
        fake.setRpm(-1000);
        runFor(shooter, 0.15);
        assertTrue(shooter.encoderFault());
        assertTrue(shooter.encoderReversed());
    }

    @Test
    public void workingEncoderDoesNotFault() throws Exception {
        ShooterController shooter = shooter(plainConfig());
        shooter.setTargetRpm(3000);
        shooter.setShooterOn(true);
        fake.setRpm(2900);
        runFor(shooter, 0.15);
        assertFalse(shooter.encoderFault());
    }

    // ----- Helpers -----

    private ShooterController shooter(ShooterController.Config config) {
        return new ShooterController(config, fake.motor(), () -> volts);
    }

    /** Feedforward only, no smoothing, top speed 6000 rpm at 12 V: easy to work out by hand. */
    private static ShooterController.Config plainConfig() {
        ShooterController.Config config = new ShooterController.Config();
        config.label = "Test";
        config.ticksPerRev = TICKS_PER_REV;
        config.kF = 1.0;
        config.integralLimit = 50;
        config.derivativeAlpha = 0.9;
        config.rpmFilterAlpha = 1.0;
        config.powerSmoothingAlpha = 1.0;
        config.rpmTolerance = 75;
        config.ffReferenceVoltage = 12.0;
        config.ffReferenceMaxTicksPerSec = 2800;
        return config;
    }

    /** The controller times itself with a real clock, so this really waits. Keep it short. */
    private static void runFor(ShooterController shooter, double seconds) throws InterruptedException {
        long end = System.nanoTime() + (long) (seconds * 1e9);
        while (System.nanoTime() < end) {
            shooter.update();
            Thread.sleep(10);
        }
        shooter.update();
    }

    /** Remembers the power it was sent and reports the speed the test set. */
    private static final class FakeMotor {
        double power = Double.NaN;
        double lowestPower = Double.POSITIVE_INFINITY;
        private double ticksPerSecond = 0;

        void setRpm(double rpm) {
            ticksPerSecond = rpm * TICKS_PER_REV / 60.0;
        }

        DcMotorEx motor() {
            return (DcMotorEx) Proxy.newProxyInstance(DcMotorEx.class.getClassLoader(),
                    new Class<?>[] {DcMotorEx.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "setPower":
                                power = (Double) args[0];
                                lowestPower = Math.min(lowestPower, power);
                                return null;
                            case "getVelocity":
                                return ticksPerSecond;
                            case "setMode":
                            case "setZeroPowerBehavior":
                                return null;
                            default:
                                throw new UnsupportedOperationException(method.getName());
                        }
                    });
        }
    }
}
