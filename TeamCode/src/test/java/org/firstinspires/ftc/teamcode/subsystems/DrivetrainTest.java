package org.firstinspires.ftc.teamcode.subsystems;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** Checks the power each wheel gets, using fake motors that remember what they were told. */
public class DrivetrainTest {

    private final FakeMotor fl = new FakeMotor();
    private final FakeMotor fr = new FakeMotor();
    private final FakeMotor bl = new FakeMotor();
    private final FakeMotor br = new FakeMotor();
    private final Drivetrain drive =
            new Drivetrain(fl.motor(), fr.motor(), bl.motor(), br.motor());

    @Test
    public void constructorSetsUpEveryMotor() {
        assertEquals(RobotConstants.Drive.FRONT_LEFT_DIRECTION, fl.last("setDirection"));
        assertEquals(RobotConstants.Drive.FRONT_RIGHT_DIRECTION, fr.last("setDirection"));
        assertEquals(RobotConstants.Drive.BACK_LEFT_DIRECTION, bl.last("setDirection"));
        assertEquals(RobotConstants.Drive.BACK_RIGHT_DIRECTION, br.last("setDirection"));
        for (FakeMotor motor : new FakeMotor[] {fl, fr, bl, br}) {
            assertEquals(DcMotor.ZeroPowerBehavior.BRAKE, motor.last("setZeroPowerBehavior"));
            assertEquals(DcMotor.RunMode.RUN_WITHOUT_ENCODER, motor.last("setMode"));
        }
    }

    @Test
    public void fullForwardIsFullPowerOnEveryWheel() {
        drive.drive(1, 0, 0, 1);
        assertPowers(1, 1, 1, 1);
    }

    @Test
    public void strafeRightTurnsTheDiagonalsAgainstEachOther() {
        drive.drive(0, 1, 0, 1);
        assertPowers(1, -1, -1, 1);
    }

    @Test
    public void turnRightRunsLeftSideForwardAndRightSideBack() {
        drive.drive(0, 0, 1, 1);
        assertPowers(1, -1, 1, -1);
    }

    @Test
    public void tooMuchPowerIsScaledDownKeepingProportions() {
        // Before scaling: fl 1.75, fr 0.25, bl 0.75, br 1.25.
        drive.drive(1, 0.5, 0.25, 1);
        assertPowers(1, 0.25 / 1.75, 0.75 / 1.75, 1.25 / 1.75);
    }

    @Test
    public void smallInputsAreNotScaledUp() {
        drive.drive(0.3, 0, 0, 1);
        assertPowers(0.3, 0.3, 0.3, 0.3);
    }

    @Test
    public void speedLimitIsAppliedAfterScaling() {
        // fl asks for 2 and is scaled to 1 first, so the limit still slows it to 0.6.
        drive.drive(1, 1, 0, 0.6);
        assertPowers(0.6, 0, 0, 0.6);
    }

    @Test
    public void stickDriftIsIgnored() {
        drive.drive(0.04, -0.04, 0.04, 1);
        assertPowers(0, 0, 0, 0);
    }

    @Test
    public void smallestAimingTurnStillReachesTheWheels() {
        double turn = RobotConstants.Drive.AIM_TURN_MIN;
        assertTrue(turn > RobotConstants.Controls.DRIVE_DEADBAND);
        drive.drive(0, 0, turn, 1);
        assertPowers(turn, -turn, turn, -turn);
    }

    @Test
    public void stopZeroesEveryWheel() {
        drive.drive(1, 0.2, 0.1, 1);
        drive.stop();
        assertPowers(0, 0, 0, 0);
    }

    private void assertPowers(double frontLeft, double frontRight, double backLeft,
                              double backRight) {
        assertEquals("front left", frontLeft, fl.power(), 1e-9);
        assertEquals("front right", frontRight, fr.power(), 1e-9);
        assertEquals("back left", backLeft, bl.power(), 1e-9);
        assertEquals("back right", backRight, br.power(), 1e-9);
    }

    /** Remembers the last value passed to each setter. */
    private static final class FakeMotor {
        private final Map<String, Object> lastValues = new HashMap<>();

        DcMotor motor() {
            return (DcMotor) Proxy.newProxyInstance(
                    DcMotor.class.getClassLoader(),
                    new Class<?>[] {DcMotor.class},
                    (proxy, method, args) -> {
                        if (!method.getName().startsWith("set")) {
                            throw new UnsupportedOperationException(method.getName());
                        }
                        lastValues.put(method.getName(), args[0]);
                        return null;
                    });
        }

        Object last(String setter) {
            return lastValues.get(setter);
        }

        double power() {
            return (Double) last("setPower");
        }
    }
}
