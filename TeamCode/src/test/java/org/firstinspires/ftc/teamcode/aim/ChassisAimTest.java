package org.firstinspires.ftc.teamcode.aim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.junit.Test;

public class ChassisAimTest {
    private static final double EPS = 1e-9;

    /** Turn power for a robot at (0, 0) whose target is this many degrees to its left. */
    private static double turnFor(double degreesLeft) {
        double angle = Math.toRadians(degreesLeft);
        return ChassisAim.turnCommand(new Pose(0, 0, 0), 50 * Math.cos(angle), 50 * Math.sin(angle));
    }

    @Test
    public void turnsTowardTheTarget() {
        assertTrue("target on the left turns left", turnFor(20) < 0);
        assertTrue("target on the right turns right", turnFor(-20) > 0);
        assertEquals(Math.toRadians(20) * RobotConstants.Drive.AIM_TURN_P, turnFor(-20), EPS);
    }

    @Test
    public void stopsInsideTheTolerance() {
        double tolerance = RobotConstants.Drive.AIM_TOLERANCE_DEG;
        assertEquals(0.0, turnFor(tolerance * 0.9), 0.0);
        assertEquals(0.0, turnFor(-tolerance * 0.9), 0.0);
        assertTrue(turnFor(-tolerance * 1.1) > 0);
    }

    @Test
    public void powerStaysBetweenTheMinimumAndMaximum() {
        assertEquals(-RobotConstants.Drive.AIM_TURN_MAX, turnFor(170), EPS);
        assertEquals(RobotConstants.Drive.AIM_TURN_MAX, turnFor(-170), EPS);

        double oldMin = RobotConstants.Drive.AIM_TURN_MIN;
        RobotConstants.Drive.AIM_TURN_MIN = 0.3;
        try {
            assertEquals(-0.3, turnFor(5), EPS);
            assertEquals(0.3, turnFor(-5), EPS);
        } finally {
            RobotConstants.Drive.AIM_TURN_MIN = oldMin;
        }
    }

    @Test
    public void usesHeadingAndTurnsTheShortWay() {
        // Facing 170 degrees with the target at -170: 20 degrees to the left, not 340 to the right.
        double angle = Math.toRadians(-170);
        double turn = ChassisAim.turnCommand(new Pose(10, 5, Math.toRadians(170)),
                10 + 50 * Math.cos(angle), 5 + 50 * Math.sin(angle));
        assertEquals(-Math.toRadians(20) * RobotConstants.Drive.AIM_TURN_P, turn, EPS);
    }
}
