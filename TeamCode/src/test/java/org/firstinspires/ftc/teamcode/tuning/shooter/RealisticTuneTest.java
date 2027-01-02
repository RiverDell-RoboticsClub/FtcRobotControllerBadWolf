package org.firstinspires.ftc.teamcode.tuning.shooter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Runs whole tunes on flywheels that are slow, sagging or slipping, like a real robot's. */
public class RealisticTuneTest {

    @Test
    public void passesOnLightAndHeavyWheels() {
        for (double spinUpS : new double[] {0.4, 1, 2, 3, 5}) {
            for (double sagVolts : new double[] {1.5, 5}) {
                for (double drag : new double[] {0, 0.3}) {
                    RealisticFlywheel wheel = new RealisticFlywheel();
                    wheel.spinUpS = spinUpS;
                    wheel.sagVolts = sagVolts;
                    wheel.drag = drag;
                    assertPasses(wheel, "spin up " + spinUpS + " s, sag " + sagVolts + " V, drag " + drag);
                }
            }
        }
    }

    /** January 1: full power reached only about 3600 rpm instead of 4500, and every tune failed with
     *  "the feedforward fit is poor (r2 0.95)", although we only shoot at 2280 rpm. */
    @Test
    public void aWheelThatSlipsOnlyAboveOurSpeedsStillTunes() {
        for (double spinUpS : new double[] {0.4, 1, 2, 3, 5}) {
            RealisticFlywheel wheel = new RealisticFlywheel();
            wheel.spinUpS = spinUpS;
            wheel.slipsAboveTps = 1680;
            assertPasses(wheel, "slipping, spin up " + spinUpS + " s");
        }
    }

    @Test
    public void aWheelThatCannotReachOurSpeedFailsAndSaysSo() {
        RealisticFlywheel wheel = new RealisticFlywheel();
        wheel.slipsAboveTps = 700;   // 1500 rpm
        FlywheelTunerCore.Result r = wheel.newTuner().autoTune("test");
        assertFalse(r.pass);
        assertTrue(r.failure, r.failure.contains("full power only reached"));
    }

    private static void assertPasses(RealisticFlywheel wheel, String name) {
        FlywheelTunerCore.Result r = wheel.newTuner().autoTune("test");
        assertTrue(name + ": " + r.failure + "\n" + String.join("\n", r.report), r.pass);
    }
}
