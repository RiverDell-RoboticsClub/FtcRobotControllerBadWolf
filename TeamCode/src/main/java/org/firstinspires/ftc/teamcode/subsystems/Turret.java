package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.aim.AimMath;
import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The turret, turned by two REV servos that always get the same position.
 *
 * How to use it: call setAngleDeg() to say where to point, then update(dt) once every loop.
 * Angles are turret degrees: 0 is straight ahead, positive is left.
 *
 * GEARS: the servo's 40 tooth gear turns a 15 tooth gear, so the axle turns 40/15 as far as the
 * servo. A 21 tooth gear on that axle turns the 45 tooth turret, 21/45 as far as the axle.
 * Together: 40/15 x 21/45 = 1.2444 turret degrees for every servo degree.
 *
 * DEAD ZONE: the servos turn 270 degrees, and 270 x 1.2444 = 336 turret degrees, which is 168 each
 * side of straight ahead. The last 24 degrees, straight behind the robot, cannot be reached. The
 * turret waits at its limit there, and the driver has to turn the robot.
 *
 * SMOOTH MOVES: a big jump speeds up and slows down (see MotionProfile) so it does not slam the
 * gears. Small changes, like following the hive while driving, are sent straight away.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class Turret {

    private final Servo left;
    private final Servo right;

    /** How far the servos still have to go to reach the command, degrees. The profile brings it to 0. */
    private final MotionProfile behind = new MotionProfile();

    private double commandDeg = 0.0;       // where we were asked to point
    private double lastCommandDeg = 0.0;   // the command update() used last loop
    private double estimatedDeg = 0.0;     // where we think the turret is (servos cannot tell us)
    private boolean reachable = true;

    public Turret(Servo left, Servo right) {
        this.left = left;
        this.right = right;
        left.setDirection(RobotConstants.Turret.LEFT_DIRECTION);
        right.setDirection(RobotConstants.Turret.RIGHT_DIRECTION);
        setFullRange(left);
        setFullRange(right);
        writeServos();
    }

    /** The SDK's normal pulse range is narrower and would not give the full 270 degrees. */
    private static void setFullRange(Servo servo) {
        if (servo instanceof PwmControl) {
            ((PwmControl) servo).setPwmRange(new PwmControl.PwmRange(
                    RobotConstants.Turret.SERVO_PWM_LOW_US, RobotConstants.Turret.SERVO_PWM_HIGH_US));
        }
    }

    /** Choose where to point. Out of reach: returns false and goes to the limit instead. */
    public boolean setAngleDeg(double deg) {
        double clamped = clampToLimits(deg);
        reachable = clamped == deg;
        // A target straight behind flips between +180 and -180. Stay on the side we are already on,
        // or the turret would swing almost all the way round each time it flips.
        if (!reachable && Math.abs(commandDeg) > 90.0) {
            clamped = commandDeg > 0 ? maxDeg() : minDeg();
        }
        commandDeg = clamped;
        return reachable;
    }

    /** Call once every loop. dt is the time since the last loop, seconds. */
    public void update(double dt) {
        double maxSpeed = RobotConstants.Turret.MAX_SPEED_DEG_PER_S;
        double change = commandDeg - lastCommandDeg;
        lastCommandDeg = commandDeg;

        // A big jump: keep the servos where they are and let the profile close the gap.
        double canFollow = maxSpeed * Math.min(dt, MotionProfile.MAX_STEP_S);
        if (Math.abs(change) > canFollow) {
            behind.shift(-change);
        }
        behind.step(0.0, dt, maxSpeed, RobotConstants.Turret.MAX_ACCEL_DEG_PER_S2);
        writeServos();

        // The real turret follows the servos no faster than its top speed.
        double maxStep = maxSpeed * dt;
        double error = setpointDeg() - estimatedDeg;
        estimatedDeg += Math.max(-maxStep, Math.min(maxStep, error));
    }

    /** Send the servos all the way now. For when the OpMode ends and no more loops will run. */
    public void finishMove() {
        lastCommandDeg = commandDeg;
        behind.jumpTo(0.0);
        writeServos();
    }

    private void writeServos() {
        double position = servoPositionFor(setpointDeg());
        position = Math.max(0.0, Math.min(1.0, position));
        left.setPosition(position);
        right.setPosition(position);
    }

    /** Where the turret was asked to point, inside the limits. */
    public double commandDeg() {
        return commandDeg;
    }

    /** Where the servos are being sent right now, on the way to the command. */
    public double setpointDeg() {
        return clampToLimits(lastCommandDeg + behind.position());
    }

    /** Our best guess of where the turret really is. */
    public double estimatedAngleDeg() {
        return estimatedDeg;
    }

    /** True when the target is in reach and the turret should have got there. */
    public boolean isOnTarget() {
        return reachable && Math.abs(commandDeg - estimatedDeg) <= RobotConstants.Turret.ON_TARGET_DEG;
    }

    /** False when the last angle asked for was past a limit. */
    public boolean isReachable() {
        return reachable;
    }

    // ----- Limits and servo maths -----

    /** The right limit: MIN_DEG, or where the servos run out of travel if that comes first. */
    public static double minDeg() {
        double servoLimit = -RobotConstants.Turret.CENTRE_POS * fullTravelDeg();
        return Math.max(RobotConstants.Turret.MIN_DEG, servoLimit);
    }

    /** The left limit: MAX_DEG, or where the servos run out of travel if that comes first. */
    public static double maxDeg() {
        double servoLimit = (1.0 - RobotConstants.Turret.CENTRE_POS) * fullTravelDeg();
        return Math.min(RobotConstants.Turret.MAX_DEG, servoLimit);
    }

    /** How far the turret turns when the servos go from 0 to 1: about 336 degrees. */
    private static double fullTravelDeg() {
        return RobotConstants.Turret.SERVO_RANGE_DEG * RobotConstants.Turret.TURRET_DEG_PER_SERVO_DEG;
    }

    private static double clampToLimits(double deg) {
        return Math.max(minDeg(), Math.min(maxDeg(), deg));
    }

    /** The servo position for a turret angle. */
    public static double servoPositionFor(double turretDeg) {
        return RobotConstants.Turret.CENTRE_POS + turretDeg / fullTravelDeg();
    }

    // ----- Aiming maths: inches, and headings in radians counter-clockwise -----

    /** The turret angle that points at a field position, -180 to 180 degrees. */
    public static double angleToTargetDeg(double robotX, double robotY, double headingRad,
                                          double targetX, double targetY) {
        double bearing = AimMath.bearingTo(turretX(robotX, headingRad), turretY(robotY, headingRad),
                targetX, targetY);
        // The bearing is measured on the field. Take away the heading to measure it from the robot.
        return Math.toDegrees(AimMath.wrap(bearing - headingRad));
    }

    /** Distance along the floor from the turret's centre to a field position, inches. */
    public static double distanceToTargetIn(double robotX, double robotY, double headingRad,
                                            double targetX, double targetY) {
        return Math.hypot(targetX - turretX(robotX, headingRad), targetY - turretY(robotY, headingRad));
    }

    // The turret may not be at the robot's centre, and its offset turns with the robot.

    private static double turretX(double robotX, double headingRad) {
        return robotX + Math.cos(headingRad) * RobotConstants.Turret.X_OFFSET_IN
                - Math.sin(headingRad) * RobotConstants.Turret.Y_OFFSET_IN;
    }

    private static double turretY(double robotY, double headingRad) {
        return robotY + Math.sin(headingRad) * RobotConstants.Turret.X_OFFSET_IN
                + Math.cos(headingRad) * RobotConstants.Turret.Y_OFFSET_IN;
    }
}
