package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.localization.Localizer;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * Pedro Pathing setup: where the robot is (Pinpoint) and how it follows paths (Foresight).
 * NOT TUNED YET. Run the tuners in Tuning.java in order. Each result has a marked place below.
 *
 * Keep the imports that look unused (Controller, Matrix, Vector2D): the Foresight Tuner's code
 * needs them.
 */
public final class Constants {
    private Constants() { }

    // ===== 1. MECANUM TUNER: do not paste here. =====
    // Copy the four directions it finds into RobotConstants.Drive, because TeleOp uses them too.
    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set(RobotConstants.Names.FRONT_LEFT);
        c.frontRightName.set(RobotConstants.Names.FRONT_RIGHT);
        c.backLeftName.set(RobotConstants.Names.BACK_LEFT);
        c.backRightName.set(RobotConstants.Names.BACK_RIGHT);
        c.frontLeftDirection.set(RobotConstants.Drive.FRONT_LEFT_DIRECTION);
        c.frontRightDirection.set(RobotConstants.Drive.FRONT_RIGHT_DIRECTION);
        c.backLeftDirection.set(RobotConstants.Drive.BACK_LEFT_DIRECTION);
        c.backRightDirection.set(RobotConstants.Drive.BACK_RIGHT_DIRECTION);
    });

    // ===== 2. PINPOINT TUNER: paste its code over this block. UNTUNED =====
    // To measure by hand instead, in inches from the robot's turning centre:
    //   xPodOffset: how far LEFT the forward pod is (negative if it is on the right)
    //   yPodOffset: how far FORWARD the sideways pod is (negative if it is behind)
    // Directions: x must go up when pushed forward, y must go up when pushed left.
    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set(RobotConstants.Names.PINPOINT);
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_SWINGARM_POD);
        c.xPodOffset.set(0.0); // UNTUNED
        c.yPodOffset.set(0.0); // UNTUNED
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD); // UNTUNED
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD); // UNTUNED
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });
    // ===== end of Pinpoint block =====

    // ===== 3. FORESIGHT TUNER: paste its code over the next line. UNTUNED =====
    public static ForesightConfig foresightConfig = null;
    // ===== end of Foresight block =====

    /** Reads the robot's position. Before tuning it works, but drifts when the robot turns. */
    public static Localizer createLocalizer(HardwareMap hardwareMap) {
        return new PinpointLocalizer(hardwareMap, localizerConfig);
    }

    public static Mecanum createDrivetrain(HardwareMap hardwareMap) {
        return new Mecanum(hardwareMap, drivetrainConfig);
    }

    /** The path following maths. Stops with a clear message if it is not tuned yet. */
    public static Foresight createForesight() {
        if (foresightConfig == null) {
            throw new IllegalStateException("Foresight is not tuned. Run the Foresight Tuner and "
                    + "paste its code over foresightConfig in pedro/Constants.java.");
        }
        return new Foresight(foresightConfig);
    }

    /** Follows paths in autonomous. Needs all three tuners done first. */
    public static Follower createFollower(HardwareMap hardwareMap) {
        Foresight foresight = createForesight(); // first, so an untuned robot stops right away
        return new Follower(createLocalizer(hardwareMap), createDrivetrain(hardwareMap), foresight);
    }
}
