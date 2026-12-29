package org.firstinspires.ftc.teamcode.aim;

/**
 * Smooths the robot's measured velocity, so small jitters in the reading do not twitch the turret
 * when it leads a shot while driving.
 *
 * How to use it: call {@link #update} once per loop with the raw velocity and use what it returns.
 * Each loop the output moves part of the way (alpha) toward the raw value. An alpha of 1 means no
 * smoothing; a smaller alpha is smoother but reacts later. The result is never faster than the
 * robot's top speed, so a spike cannot throw the aim far off.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class VelocityFilter {

    private final double alpha;
    private final double maxSpeed;
    private double vx = 0.0;
    private double vy = 0.0;

    /**
     * @param alpha    smoothing, above 0 and up to 1. Anything else is treated as 1 (no smoothing)
     * @param maxSpeed the robot's top speed, inches per second. If it is not above 0, output is zero
     */
    public VelocityFilter(double alpha, double maxSpeed) {
        this.alpha = alpha > 0.0 && alpha <= 1.0 ? alpha : 1.0;
        this.maxSpeed = maxSpeed;
    }

    /** Takes one loop's raw velocity and returns the smoothed velocity {vx, vy}, inches per second. */
    public double[] update(double rawVx, double rawVy) {
        boolean usable = Double.isFinite(rawVx) && Double.isFinite(rawVy)
                && Double.isFinite(maxSpeed) && maxSpeed > 0.0;
        if (!usable) {
            // Zero velocity means "aim as if standing still", which is safe. One NaN kept in the
            // history would make every later output NaN too, so forget the history.
            reset();
            return new double[] {0.0, 0.0};
        }
        vx += alpha * (rawVx - vx);
        vy += alpha * (rawVy - vy);
        limitToMaxSpeed();
        return new double[] {vx, vy};
    }

    /** Forgets the history: the next update starts from zero. */
    public void reset() {
        vx = 0.0;
        vy = 0.0;
    }

    /** Scales both parts by the same amount, so the direction stays the same. */
    private void limitToMaxSpeed() {
        double speed = Math.hypot(vx, vy);
        if (speed > maxSpeed) {
            double scale = maxSpeed / speed;
            vx *= scale;
            vy *= scale;
        }
    }
}
