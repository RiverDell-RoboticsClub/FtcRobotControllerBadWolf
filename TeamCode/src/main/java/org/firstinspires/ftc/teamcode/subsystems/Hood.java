package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;

/**
 * The hood above the shooter. Its angle decides how high the pollen flies.
 * It starts at RobotConstants.Hood.DEFAULT_POS. Call update(dt) every loop or it does not move.
 */
public final class Hood {

    private final ProfiledServo servo;
    private double defaultPos = RobotConstants.Hood.DEFAULT_POS;

    public Hood(Servo hoodServo) {
        servo = new ProfiledServo(
                () -> RobotConstants.Hood.MAX_SPEED,
                () -> RobotConstants.Hood.MAX_ACCEL,
                hoodServo);
        setPosition(defaultPos);
    }

    /** Go to a servo position, 0 to 1. */
    public void setPosition(double position) {
        servo.setPosition(clamp(position, 0.0, 1.0));
    }

    /** Move a little from where the hood is going now. Used by the driver's hood trim. */
    public void nudge(double delta) {
        setPosition(position() + delta);
    }

    /** Go to an angle, in degrees back from vertical. Used by the shot table. */
    public void setAngleDeg(double degBackFromVertical) {
        double steep = RobotConstants.Hood.STEEP_DEG;
        double flat = RobotConstants.Hood.FLAT_DEG;
        // Never go past the two angles we measured: the hood could hit its end stop.
        double angle = clamp(degBackFromVertical, steep, flat);

        // 0 at the steep end, 1 at the flat end, then the same fraction between the two positions.
        double fraction = (angle - steep) / (flat - steep);
        double posAtSteep = RobotConstants.Hood.POS_AT_STEEP;
        double posAtFlat = RobotConstants.Hood.POS_AT_FLAT;
        setPosition(posAtSteep + fraction * (posAtFlat - posAtSteep));
    }

    /** The servo position the hood is going to. */
    public double position() {
        return servo.goal();
    }

    /** Call every loop. dt is the loop time in seconds. */
    public void update(double dt) {
        // A new default typed into Panels moves the hood right away.
        if (RobotConstants.Hood.DEFAULT_POS != defaultPos) {
            defaultPos = RobotConstants.Hood.DEFAULT_POS;
            setPosition(defaultPos);
        }
        servo.update(dt);
    }

    /** Go all the way now. Use it when no more loops are coming. */
    public void finishMove() {
        servo.finishMove();
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
