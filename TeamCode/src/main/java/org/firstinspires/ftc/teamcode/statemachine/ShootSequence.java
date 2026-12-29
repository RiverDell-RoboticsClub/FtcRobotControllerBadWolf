package org.firstinspires.ftc.teamcode.statemachine;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The Y button's shoot sequence: spin the shooter up, feed pollen for a fixed time, stop.
 * Ported from team 33950 (BioHORS).
 *
 * <pre>
 *            press            at speed, or 2 s passed
 *   IDLE ------------> SPIN_UP ------------> SHOOT
 *    ^                    |                    |
 *    |   press or cancel  |                    |  1.8 s passed,
 *    +--------------------+--------------------+  press or cancel
 * </pre>
 *
 * This class only decides WHICH phase we are in. RobotStateMachine reads phase() and moves the
 * gate and motors. Call update() once per loop. nowS is the current time in seconds.
 */
public final class ShootSequence {

    public enum Phase { IDLE, SPIN_UP, SHOOT }

    private Phase phase = Phase.IDLE;
    private double phaseStartS = 0.0;
    private boolean readyWhenShootBegan = false;

    /** Y was pressed: start if idle, cancel if already running. */
    public void press(double nowS) {
        if (running()) {
            cancel();
        } else {
            enter(Phase.SPIN_UP, nowS);
        }
    }

    /** Stop now, whatever the phase. */
    public void cancel() {
        phase = Phase.IDLE;
    }

    /** Move to the next phase when it is time. shooterReady means the flywheel is at its target. */
    public void update(boolean shooterReady, double nowS) {
        double secondsInPhase = nowS - phaseStartS;

        switch (phase) {
            case SPIN_UP:
                // Shoot after the timeout even if not ready: a badly tuned shooter may never
                // settle at its target, and a Y press that does nothing looks broken.
                if (shooterReady || secondsInPhase >= RobotConstants.Shooter.SPIN_UP_TIMEOUT_S) {
                    readyWhenShootBegan = shooterReady;
                    enter(Phase.SHOOT, nowS);
                }
                break;
            case SHOOT:
                // Speed is not checked here: every pollen slows the flywheel for a moment.
                if (secondsInPhase >= RobotConstants.Shooter.SHOOT_TIME_S) {
                    cancel();
                }
                break;
            case IDLE:
                break;
        }
    }

    public Phase phase() {
        return phase;
    }

    public boolean running() {
        return phase != Phase.IDLE;
    }

    /** True during SHOOT if the shooter was at speed when it began, false if the timeout began it. */
    public boolean startedAtSpeed() {
        return phase == Phase.SHOOT && readyWhenShootBegan;
    }

    /** Extra rpm to add to the shooter's target right now. Zero unless we are in SHOOT. */
    public double boostRpm(double nowS) {
        if (phase != Phase.SHOOT) {
            return 0.0;
        }
        return boostRpmAt(nowS - phaseStartS);
    }

    /**
     * The extra rpm this many seconds into SHOOT. Each pollen takes speed out of the flywheel, so
     * each later one gets a higher target. It goes up in steps, not smoothly, because changing the
     * target resets part of the shooter's speed control: we want that once per pollen, not every loop.
     */
    public static double boostRpmAt(double shootSeconds) {
        double spacingS = RobotConstants.Shooter.BOOST_SHOT_SPACING_S;
        if (spacingS <= 0 || shootSeconds < 0) {
            return 0.0;
        }
        // The tiny extra stops rounding (1.2 / 0.4 = 2.9999...) from making a step one loop late.
        double pollenAlreadyShot = Math.floor(shootSeconds / spacingS + 1e-6);
        double boost = RobotConstants.Shooter.BOOST_RPM_PER_SHOT * pollenAlreadyShot;
        return Math.max(0.0, Math.min(RobotConstants.Shooter.BOOST_MAX_RPM, boost));
    }

    private void enter(Phase next, double nowS) {
        phase = next;
        phaseStartS = nowS;
    }
}
