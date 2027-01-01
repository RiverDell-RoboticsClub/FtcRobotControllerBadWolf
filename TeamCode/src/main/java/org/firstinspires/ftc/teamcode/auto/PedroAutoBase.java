package org.firstinspires.ftc.teamcode.auto;

import static com.pedropathing.api.Paths.curve;
import static com.pedropathing.api.Paths.line;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.aim.AimMath;
import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.robot.RobotConstants;

import java.util.Locale;

/**
 * An auto that drives to positions on the field with Pedro Pathing. It has every action from
 * AutoBase, and these: startAt(), driveTo(), curveTo() and turnTo(). The turret aims by itself.
 *
 * All three Pedro tuners must be done first. Before that, INIT stops with a message that says so.
 *
 * Write every position for RED. For BLUE they are turned half way round the field automatically.
 * Positions are inches from the field centre: +X toward BLUE, +Y away from the audience. Heading is
 * the way the robot faces: 0 is toward BLUE, 90 is away from the audience.
 */
public abstract class PedroAutoBase extends AutoBase {

    /** Moves shorter than this are only a turn, inches. A path needs some length. */
    private static final double SHORTEST_PATH_IN = 1.0;

    private Follower follower;

    /** A position for RobotConstants.Auto: x and y in inches, heading in DEGREES. */
    public static Pose position(double x, double y, double headingDeg) {
        return new Pose(x, y, Math.toRadians(headingDeg));
    }

    // ----- Actions -----

    /** Call this first: tells the robot where it was placed. */
    public void startAt(Pose redPose) {
        follower.setPose(forAlliance(redPose));
        waitSeconds(0.1);   // the Pinpoint needs a moment to take the new position
    }

    /** Drives in a straight line, turning to the new heading on the way. */
    public void driveTo(Pose redPose) {
        Pose from = follower.pose();
        Pose to = forAlliance(redPose);
        if (from.distance(to) < SHORTEST_PATH_IN) {
            holdUntilTurned(to);
            return;
        }
        follow(line(from, to).linear(from, to));
    }

    /** Drives in a curve that bends toward a point, to go around something. */
    public void curveTo(Pose redBendToward, Pose redPose) {
        Pose from = follower.pose();
        Pose to = forAlliance(redPose);
        follow(curve(from, forAlliance(redBendToward), to).linear(from, to));
    }

    /** Turns on the spot to a heading in degrees, written for RED. */
    public void turnTo(double redHeadingDeg) {
        double heading = forAlliance(position(0, 0, redHeadingDeg)).heading();
        holdUntilTurned(follower.pose().withHeading(heading));
    }

    // ----- How it works. You do not need to change anything below here. -----

    /** Follows a path until it is finished, takes too long, or we no longer know where we are. */
    private void follow(Path path) {
        if (!running() || pose() == null) return;
        double endS = nowS() + RobotConstants.Auto.DRIVE_TIMEOUT_S;
        Pose end = path.endPose();
        log.event(String.format(Locale.ROOT, "drive to x %.1f, y %.1f, heading %.0f",
                end.x(), end.y(), Math.toDegrees(end.heading())));
        follower.follow(path);
        while (running() && follower.following()) {
            loopOnce();
            if (pose() == null || nowS() >= endS) {
                log.event(pose() == null ? "GAVE UP driving: position lost" : "GAVE UP driving: took too long");
                follower.stop();   // something is wrong: do not keep pushing
                loopOnce();
                return;
            }
        }
    }

    private void holdUntilTurned(Pose target) {
        if (!running() || pose() == null) return;
        double endS = nowS() + RobotConstants.Auto.TURN_TIMEOUT_S;
        double closeEnough = Math.toRadians(RobotConstants.Auto.TURN_TOLERANCE_DEG);
        log.event(String.format(Locale.ROOT, "turn to heading %.0f", Math.toDegrees(target.heading())));
        follower.hold(target);
        while (running() && nowS() < endS) {
            loopOnce();
            if (pose() == null) {
                follower.stop();
                loopOnce();
                return;
            }
            if (Math.abs(AimMath.wrap(target.heading() - follower.pose().heading())) <= closeEnough) return;
        }
    }

    /** BLUE's side is RED's side turned half way round the middle of the field. */
    private Pose forAlliance(Pose redPose) {
        if (alliance == Alliance.RED) return redPose;
        return new Pose(-redPose.x(), -redPose.y(), AimMath.wrap(redPose.heading() + Math.PI));
    }

    /** The tests replace this with a pretend one. */
    Follower createFollower() {
        return Constants.createFollower(hardwareMap);
    }

    @Override
    void setUp() {
        follower = createFollower();   // first, so an untuned robot stops before anything moves
        super.setUp();
    }

    @Override
    void showInitHelp() {
        telemetry.addData("Pinpoint", robot.pinpointStatus());
        telemetry.addLine("Place the robot exactly on its start position. Keep it still.");
    }

    @Override
    void updateDriving() {
        // Without a position Pedro cannot steer, so make sure it is not trying to.
        if (pose() == null && !follower.manual()) follower.stop();
        follower.update();   // reads the Pinpoint and moves the wheels
    }

    @Override
    void drive(double forward, double strafeRight, double turnRight) {
        follower.manual(forward, -strafeRight, -turnRight);   // Pedro's plus is left
    }

    @Override
    void stopDriving() {
        follower.stop();
        follower.update();
    }

    @Override
    Pose pose() {
        Pose p = follower.pose();
        boolean usable = robot.pinpointReady() && Double.isFinite(p.x())
                && Double.isFinite(p.y()) && Double.isFinite(p.heading());
        return usable ? p : null;
    }
}
