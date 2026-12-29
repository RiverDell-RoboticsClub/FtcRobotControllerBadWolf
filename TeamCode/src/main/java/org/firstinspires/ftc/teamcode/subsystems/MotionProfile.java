package org.firstinspires.ftc.teamcode.subsystems;

/**
 * Plans a smooth move: speed up, cruise at a top speed, then slow down in time to stop on the goal.
 * Call step() once every loop, then read position(). The goal may change in the middle of a move.
 * Any unit works (degrees, servo units) as long as every number uses the same one.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class MotionProfile {

    /** A longer loop counts as this long, seconds, so one slow loop does not cause a big jump. */
    public static final double MAX_STEP_S = 0.05;

    private double position;
    private double velocity;

    public double position() {
        return position;
    }

    public double velocity() {
        return velocity;
    }

    /** Be at this position now, not moving. */
    public void jumpTo(double newPosition) {
        position = newPosition;
        velocity = 0.0;
    }

    /** Add this much to the position without changing the speed. */
    public void shift(double by) {
        position += by;
    }

    /** Move one loop toward the goal. dt is the loop time in seconds. */
    public void step(double goal, double dt, double maxSpeed, double maxAccel) {
        if (!(dt > 0.0)) return;
        dt = Math.min(dt, MAX_STEP_S);

        double distanceLeft = goal - position;
        double maxSpeedChange = maxAccel * dt;

        // If this loop can reach the goal at a gentle speed, finish exactly on it.
        // Without this the position would creep toward the goal and never quite arrive.
        double speedToLand = distanceLeft / dt;
        boolean slowEnough = Math.abs(speedToLand) <= maxSpeedChange / 2.0;
        boolean canChangeInTime = Math.abs(speedToLand - velocity) <= maxSpeedChange;
        if (slowEnough && canChangeInTime) {
            jumpTo(goal);
            return;
        }

        // The fastest speed that still leaves room to brake. It comes from solving
        // speed * dt + speed^2 / (2 * maxAccel) = distance left.
        double brakingSpeed = maxAccel
                * (Math.sqrt(dt * dt + 2.0 * Math.abs(distanceLeft) / maxAccel) - dt);
        double wantedSpeed = Math.copySign(Math.min(brakingSpeed, maxSpeed), distanceLeft);

        // Change speed no faster than the acceleration limit allows.
        double speedChange = wantedSpeed - velocity;
        speedChange = Math.max(-maxSpeedChange, Math.min(maxSpeedChange, speedChange));
        velocity += speedChange;
        position += velocity * dt;
    }
}
