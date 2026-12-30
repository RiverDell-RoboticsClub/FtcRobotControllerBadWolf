package org.firstinspires.ftc.teamcode.tuning.shooter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;
import org.firstinspires.ftc.teamcode.subsystems.ShooterController;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;

/**
 * Runs the tuner on a pretend flywheel with a pretend clock, so a 2 minute tune takes a moment.
 *
 * ShooterController times itself with the REAL clock, which hardly moves here. Only kI and kD use
 * that time, so these tests leave out the kI and kD searches. Everything else is really tested.
 */
public class FlywheelTunerCoreTest {

    private static final double LOOP_S = 0.02;
    private static final double TOP_SPEED_TPS = 1889.1;   // ticks per second at 12 V
    private static final double FRICTION = 0.04;          // kS of the pretend flywheel

    private double[] savedKd, savedKi;
    private double savedMaxTune;

    @Before
    public void leaveOutTheSearchesThatNeedRealTime() {
        savedKd = TunerSettings.KD_TAUS_S;
        savedKi = TunerSettings.KI_RATES;
        savedMaxTune = TunerSettings.MAX_TUNE_S;
        TunerSettings.KD_TAUS_S = new double[0];
        TunerSettings.KI_RATES = new double[0];
    }

    @After
    public void restoreSettings() {
        TunerSettings.KD_TAUS_S = savedKd;
        TunerSettings.KI_RATES = savedKi;
        TunerSettings.MAX_TUNE_S = savedMaxTune;
    }

    /** A flywheel whose speed closes 3/s of the gap to the speed its power would hold. */
    private static final class Flywheel implements FlywheelTunerCore.Host {
        double power, speed, position, seconds;
        double volts = 12.6;
        boolean encoderWorks = true;
        int loops, stopAfter = Integer.MAX_VALUE;

        final DcMotorEx motor = (DcMotorEx) Proxy.newProxyInstance(
                DcMotorEx.class.getClassLoader(), new Class<?>[] {DcMotorEx.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setPower": power = (Double) args[0]; return null;
                        case "getPower": return power;
                        case "getVelocity": return encoderWorks ? speed : 0.0;
                        case "getCurrentPosition": return encoderWorks ? (int) position : 0;
                        default: return null;   // setMode and friends
                    }
                });

        @Override public boolean keepGoing() { return loops < stopAfter; }
        @Override public double seconds() { return seconds; }
        @Override public double volts() { return volts; }

        @Override public void loop(FlywheelTunerCore core) {
            double steady = Math.max(0.0, power * volts / 12.0 - FRICTION) * TOP_SPEED_TPS;
            speed += (steady - speed) * (1.0 - Math.exp(-3.0 * LOOP_S));
            position += speed * LOOP_S;
            seconds += LOOP_S;
            loops++;
        }

        FlywheelTunerCore newTuner() {
            return new FlywheelTunerCore(motor, FlywheelTunerCore.copy(ShooterGains.SHOOTER), this, "SHOOTER");
        }
    }

    @Test
    public void aGoodFlywheelPassesAndIsMeasuredRight() {
        Flywheel wheel = new Flywheel();
        FlywheelTunerCore core = wheel.newTuner();
        FlywheelTunerCore.Result r = core.autoTune("test");

        assertTrue("should pass: " + r.failure + "\n" + String.join("\n", r.report), r.pass);
        assertEquals("top speed", TOP_SPEED_TPS, r.ff.maxTicksPerSec, 0.02 * TOP_SPEED_TPS);
        assertEquals("friction", FRICTION, r.ff.kS, 0.01);
        assertTrue("it found a kP", core.config().kP > 0);
        assertEquals("one gain point per speed", TunerSettings.SETPOINTS_RPM.length, core.config().gainScheduleRpm.length);
        assertEquals("the wheel is left switched off", 0.0, wheel.power, 1e-9);
    }

    /** Students paste these lines into RobotConstants.ShooterGains, so each one must be valid Java there. */
    @Test
    public void thePasteBlockIsJavaForShooterGains() throws Exception {
        FlywheelTunerCore.Result r = new Flywheel().newTuner().autoTune("test");
        assertFalse("nothing to paste: " + r.failure, r.paste.isEmpty());
        assertTrue(r.paste.get(0).contains("robot/RobotConstants.java (ShooterGains)"));
        String number = "(-?[0-9.]+|Double\\.NaN)";
        for (String line : r.paste) {
            if (line.startsWith("//")) continue;
            assertTrue("not a setting: " + line,
                    line.matches("SHOOTER\\.\\w+ = (" + number + "|new double\\[\\] \\{" + number + "(, " + number + ")*\\});"));
            String name = line.substring("SHOOTER.".length(), line.indexOf(' '));
            assertNotNull(ShooterController.Config.class.getField(name));   // throws if there is no such setting
        }
    }

    @Test
    public void anAbortMidTrialStopsRecordingAndCutsThePower() {
        Flywheel wheel = new Flywheel();
        wheel.stopAfter = 800;   // 16 s: the sweep is over and the kP search is running
        FlywheelTunerCore core = wheel.newTuner();
        FlywheelTunerCore.Result r = core.autoTune("test");
        assertTrue(r.aborted);
        assertFalse(r.pass);
        assertTrue("it was in a trial: " + r.failure, r.failure.contains("kP search"));
        assertFalse("no trial left recording", core.isRecording());
        assertEquals("power off", 0.0, wheel.power, 1e-9);

        core.hold(1000.0);
        for (int i = 0; i < 300; i++) core.step();   // 6 s: long enough to coast down from 3120 rpm
        assertEquals("manual mode still works after an abort", 1000.0, core.scoreRpm(), 50.0);
        assertFalse("manual mode does not record", core.isRecording());
    }

    @Test
    public void theTuneEndsAtItsTimeLimit() {
        TunerSettings.MAX_TUNE_S = 16.0;
        Flywheel wheel = new Flywheel();
        FlywheelTunerCore.Result r = wheel.newTuner().autoTune("test");
        assertFalse("a failure, not a pass or an abort", r.pass || r.aborted);
        assertTrue("it says why: " + r.failure, r.failure.contains("not done in 16 s"));
        assertEquals(16.0, r.tookS, 0.05);
        assertEquals("power off", 0.0, wheel.power, 1e-9);
    }

    @Test
    public void aDeadEncoderFailsAndSaysToCheckTheCable() {
        Flywheel wheel = new Flywheel();
        wheel.encoderWorks = false;
        FlywheelTunerCore.Result r = wheel.newTuner().autoTune("test");
        assertFalse(r.pass || r.aborted);
        assertTrue("says to check the cable: " + r.failure, r.failure.contains("encoder cable"));
        assertEquals("power off", 0.0, wheel.power, 1e-9);
    }

    @Test
    public void aLowBatteryStopsTheTuneBeforeTheWheelTurns() {
        Flywheel wheel = new Flywheel();
        wheel.volts = 11.0;
        FlywheelTunerCore.Result r = wheel.newTuner().autoTune("test");
        assertFalse(r.pass);
        assertTrue(r.failure, r.failure.contains("battery"));
        assertEquals("the wheel never moved", 0.0, wheel.position, 1e-9);
    }
}
