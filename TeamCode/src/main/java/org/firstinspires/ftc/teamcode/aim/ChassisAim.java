package org.firstinspires.ftc.teamcode.aim;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * Aims by turning the whole robot, for MANUAL mode when the turret is locked forward.
 * TeleOp passes the answer to Drivetrain.drive as turnRight.
 * Ported from team 33950 (BioHORS).
 */
public final class ChassisAim {
    private ChassisAim() { }

    /** Turn power that faces the robot's front at the target. Positive turns right (clockwise). */
    public static double turnCommand(Pose pose, double targetX, double targetY) {
        double bearing = AimMath.bearingTo(pose.x(), pose.y(), targetX, targetY);
        double errorRad = AimMath.wrap(bearing - pose.heading());   // positive = target is to our left
        if (Math.abs(errorRad) <= Math.toRadians(RobotConstants.Drive.AIM_TOLERANCE_DEG)) return 0.0;

        // The further off we are, the harder we turn. Below the minimum the wheels would not move.
        double power = Math.abs(errorRad) * RobotConstants.Drive.AIM_TURN_P;
        power = Math.max(power, RobotConstants.Drive.AIM_TURN_MIN);
        power = Math.min(power, RobotConstants.Drive.AIM_TURN_MAX);

        return errorRad > 0 ? -power : power;
    }
}
