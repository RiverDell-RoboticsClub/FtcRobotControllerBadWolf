package org.firstinspires.ftc.teamcode.statemachine;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.aim.AimMath;
import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.aim.FieldTargets;
import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;

/**
 * The auto aim: decides where the turret points. Ported from team 33950 (BioHORS).
 *
 * Call update() once every loop, before robot.update(). The other methods are for the buttons.
 * Angles are turret degrees: 0 is straight ahead, positive is left.
 */
public final class TurretStateMachine {

    public enum State {
        /** We know where the robot is: follow our hive. */
        TRACKING,
        /** We do not know where the robot is: keep the last aim. */
        HOLDING,
        /** MANUAL is on: point straight ahead while the driver aims the whole robot. */
        LOCKED_FORWARD,
        /** The position was just reset: point straight ahead for a moment. */
        RESETTING
    }

    private final Turret turret;

    private State state = State.HOLDING;
    private boolean manual = false;
    private double nudgeDeg = 0.0;
    private double lastAimDeg = 0.0;       // does not include the nudge
    private double resetEndsS = -1.0;      // in the past, so we do not start in RESETTING

    private Alliance lastAlliance = null;
    private FieldTargets.Cell cell = FieldTargets.upCellAtKickoff(Alliance.RED);
    private double distanceIn = Double.NaN;

    public TurretStateMachine(Turret turret) {
        this.turret = turret;
    }

    /** Pass null for the pose when the robot's position is unknown. vx and vy are in inches per second. */
    public void update(Pose poseOrNull, double vx, double vy, Alliance alliance, double nowS) {
        // Do this in every state: in MANUAL the driver still aims the robot at cell().
        updateCell(poseOrNull, alliance);

        state = chooseState(poseOrNull, nowS);
        switch (state) {
            case LOCKED_FORWARD:
            case RESETTING:
                turret.setAngleDeg(0.0);
                break;
            case TRACKING:
                lastAimDeg = angleToCellDeg(poseOrNull, vx, vy, alliance);
                turret.setAngleDeg(lastAimDeg + nudgeDeg);
                break;
            case HOLDING:
                turret.setAngleDeg(lastAimDeg + nudgeDeg);
                break;
        }
    }

    /** The order matters: the first match wins. */
    private State chooseState(Pose poseOrNull, double nowS) {
        if (manual) return State.LOCKED_FORWARD;
        if (nowS < resetEndsS) return State.RESETTING;
        if (poseOrNull != null) return State.TRACKING;
        return State.HOLDING;
    }

    /** Picks the hive cell on the robot's half of the field, and measures how far away it is. */
    private void updateCell(Pose poseOrNull, Alliance alliance) {
        if (alliance != lastAlliance) {
            cell = FieldTargets.upCellAtKickoff(alliance);
            lastAlliance = alliance;
        }
        if (poseOrNull == null) {
            distanceIn = Double.NaN;
            return;
        }
        cell = FieldTargets.cellForHalf(poseOrNull.y(), cell);
        double[] target = FieldTargets.cellAimPoint(alliance, cell);
        distanceIn = Turret.distanceToTargetIn(poseOrNull.x(), poseOrNull.y(), poseOrNull.heading(),
                target[0], target[1]);
    }

    private double angleToCellDeg(Pose pose, double vx, double vy, Alliance alliance) {
        double[] target = FieldTargets.cellAimPoint(alliance, cell);
        // Pollen keeps the robot's speed as it flies, so while driving we aim a little to one side.
        double[] aim = AimMath.leadAimPoint(pose.x(), pose.y(), vx, vy, target[0], target[1],
                RobotConstants.Turret.BALL_GROUND_SPEED_IN_PER_S);
        return Turret.angleToTargetDeg(pose.x(), pose.y(), pose.heading(), aim[0], aim[1]);
    }

    /** Moves the aim one step: +1 is left, -1 is right. It stays until startReset(). */
    public void nudge(int direction) {
        double max = RobotConstants.Turret.NUDGE_MAX_DEG;
        nudgeDeg += direction * RobotConstants.Turret.NUDGE_STEP_DEG;
        nudgeDeg = Math.max(-max, Math.min(max, nudgeDeg));
    }

    /** Turns MANUAL on or off. */
    public void toggleManual() {
        manual = !manual;
    }

    /** Call when the robot's position is reset: clears the nudge and centres the turret for a moment. */
    public void startReset(double nowS) {
        nudgeDeg = 0.0;
        lastAimDeg = 0.0;   // the old aim came from the old position
        resetEndsS = nowS + RobotConstants.Turret.RESET_HOLD_S;
    }

    public State state() {
        return state;
    }

    public boolean manual() {
        return manual;
    }

    public double nudgeDeg() {
        return nudgeDeg;
    }

    /** The hive cell we are aiming at. */
    public FieldTargets.Cell cell() {
        return cell;
    }

    /** Distance from the turret to the cell, inches. NaN when the position is unknown. */
    public double distanceIn() {
        return distanceIn;
    }
}
