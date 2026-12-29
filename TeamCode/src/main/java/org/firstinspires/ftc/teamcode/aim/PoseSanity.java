package org.firstinspires.ftc.teamcode.aim;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * Catches a position the robot cannot really have. The Pinpoint can say it is ready and still give
 * a bad position (a pod knocked loose, a glitch), and the turret would then aim at the wrong place.
 *
 * How to use it: call {@link #check} once per loop with the latest position. It returns false when
 * the robot moved further since the last check than it could possibly have driven. After a failure
 * it keeps returning false, because every later position is built on the bad one, until
 * {@link #reset()} is called when the driver resets the position.
 *
 * Positions are in field inches with the origin at the field centre. Ported from team 33950 (BioHORS).
 */
public class PoseSanity {

    /** How far past a wall is impossible, inches. The slack absorbs small odometry errors. */
    public static double OFF_FIELD_MARGIN_IN = 6.0;
    /** Allow this many times the top speed, so a fast but real move is never rejected. */
    public static double JUMP_SPEED_FACTOR = 1.5;
    /** Extra distance always allowed between two checks, inches, for sensor noise. */
    public static double JUMP_MARGIN_IN = 3.0;

    /** Set true to also reject positions outside the field walls. */
    public boolean checkOffField = false;

    private final double maxSpeedInPerS;
    // NaN means "no earlier position to compare with".
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    private double lastS = Double.NaN;
    private String fault = "";

    /** @param maxSpeedInPerS the robot's top speed, inches per second */
    public PoseSanity(double maxSpeedInPerS) {
        this.maxSpeedInPerS = maxSpeedInPerS;
    }

    /**
     * Checks one position.
     *
     * @param nowS the time now, seconds
     * @return true while the position is believable
     */
    public boolean check(double x, double y, double nowS) {
        if (!fault.isEmpty()) return false;
        // A missing reading is unusable now, but the next one may be fine, so do not latch a fault.
        if (!Double.isFinite(x) || !Double.isFinite(y)) return false;

        if (checkOffField && isOffField(x, y)) {
            fault = "OFF FIELD";
        } else if (hasJumped(x, y, nowS)) {
            fault = "POSE JUMPED";
        }
        lastX = x;
        lastY = y;
        lastS = nowS;
        return fault.isEmpty();
    }

    /** Trust the position again. The next one starts a fresh track, so it cannot count as a jump. */
    public void reset() {
        fault = "";
        lastX = Double.NaN;
        lastY = Double.NaN;
        lastS = Double.NaN;
    }

    /** Why the position is not believed, or "" if it is. */
    public String fault() {
        return fault;
    }

    private static boolean isOffField(double x, double y) {
        double limit = RobotConstants.Field.WALL_IN + OFF_FIELD_MARGIN_IN;
        return Math.abs(x) > limit || Math.abs(y) > limit;
    }

    private boolean hasJumped(double x, double y, double nowS) {
        boolean canCompare = Double.isFinite(lastX) && nowS > lastS;
        if (!canCompare) return false;
        double moved = Math.hypot(x - lastX, y - lastY);
        // Uses the real elapsed time, so driving on while readings were missing is not a jump.
        double furthestPossible = maxSpeedInPerS * (nowS - lastS) * JUMP_SPEED_FACTOR + JUMP_MARGIN_IN;
        return moved > furthestPossible;
    }
}
