package org.firstinspires.ftc.teamcode.aim;

/**
 * The geometry behind auto aim: angles, and where to aim while the robot is moving.
 * Only maths, no hardware, so it can be tested on a laptop.
 *
 * Positions are field inches. Angles are radians, counter-clockwise from the field's +X.
 * Ported from team 33950 (BioHORS).
 */
public final class AimMath {
    private AimMath() { }

    /** The most a lead may turn the aim, so one bad speed reading cannot swing the turret far. */
    public static double MAX_LEAD_RAD = Math.toRadians(10.0);

    /** Each pass of the lead calculation gets closer to the answer. Three is close enough. */
    private static final int LEAD_PASSES = 3;
    /** Closer to the target than this, its direction means nothing. */
    private static final double MIN_DISTANCE_IN = 1.0;

    /** The same angle, written between -180 and +180 degrees (in radians), so turns go the short way. */
    public static double wrap(double rad) {
        double angle = rad % (2.0 * Math.PI);
        if (angle <= -Math.PI) angle += 2.0 * Math.PI;
        if (angle > Math.PI) angle -= 2.0 * Math.PI;
        return angle;
    }

    /** The field direction from the robot to the target. */
    public static double bearingTo(double robotX, double robotY, double targetX, double targetY) {
        return Math.atan2(targetY - robotY, targetX - robotX);
    }

    /**
     * Where to aim, {x, y}, so a pollen shot from a moving robot still lands on the target.
     * Pollen keeps the robot's own speed as it flies, so we aim the opposite way to our motion.
     *
     * @param vx        robot speed along field X, inches per second
     * @param vy        robot speed along field Y, inches per second
     * @param ballSpeed pollen's speed over the ground, inches per second. 0 = not measured, no lead
     */
    public static double[] leadAimPoint(double robotX, double robotY, double vx, double vy,
                                        double targetX, double targetY, double ballSpeed) {
        double[] target = {targetX, targetY};
        double distance = Math.hypot(targetX - robotX, targetY - robotY);
        if (ballSpeed <= 0.0 || distance < MIN_DISTANCE_IN) return target;

        // The flight time depends on the aim point, and the aim point on the flight time, so repeat.
        double aimX = targetX;
        double aimY = targetY;
        for (int i = 0; i < LEAD_PASSES; i++) {
            double flightTimeS = Math.hypot(aimX - robotX, aimY - robotY) / ballSpeed;
            aimX = targetX - vx * flightTimeS;
            aimY = targetY - vy * flightTimeS;
        }
        // A broken reading (not a number) must never reach the turret: aim at the target instead.
        if (!Double.isFinite(aimX) || !Double.isFinite(aimY)) return target;

        return limitLead(robotX, robotY, target, aimX, aimY);
    }

    /** Keeps the aim point within MAX_LEAD_RAD of the target's direction, at the same distance. */
    private static double[] limitLead(double robotX, double robotY, double[] target,
                                      double aimX, double aimY) {
        double targetBearing = bearingTo(robotX, robotY, target[0], target[1]);
        double lead = wrap(bearingTo(robotX, robotY, aimX, aimY) - targetBearing);
        if (Math.abs(lead) <= MAX_LEAD_RAD) return new double[] {aimX, aimY};

        double distance = Math.hypot(aimX - robotX, aimY - robotY);
        double bearing = targetBearing + Math.signum(lead) * MAX_LEAD_RAD;
        return new double[] {
                robotX + distance * Math.cos(bearing),
                robotY + distance * Math.sin(bearing)
        };
    }
}
