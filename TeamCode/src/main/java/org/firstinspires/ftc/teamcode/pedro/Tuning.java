package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.tuning.autotune.Procedure;
import com.pedropathing.tuning.autotune.Tuner;

import org.firstinspires.ftc.teamcode.pedro.procedures.ForesightTuner;
import org.firstinspires.ftc.teamcode.pedro.procedures.MecanumTuner;
import org.firstinspires.ftc.teamcode.pedro.procedures.PinpointTuner;
import org.firstinspires.ftc.teamcode.pedro.procedures.Tests;

/**
 * The Pedro auto-tuners, as listed on the tuning web page. Run them in number order.
 * The first two results go in RobotConstants, the third in Constants.java. Build and install again after each one.
 */
public final class Tuning {
    private Tuning() { }

    /** Which way each drive motor spins. Copy the directions into RobotConstants.Drive. */
    @Tuner(name = "1. Mecanum Tuner")
    public static Procedure mecanumTuner() {
        return new MecanumTuner();
    }

    /** Odometry pod directions and offsets. Choose SWING_ARM pods. Copy them into RobotConstants.Odometry. */
    @Tuner(name = "2. Pinpoint Tuner")
    public static Procedure pinpointTuner() {
        return new PinpointTuner();
    }

    /** Speed, braking and heading. The robot drives itself, so give it plenty of room. */
    @Tuner(name = "3. Foresight Tuner")
    public static Procedure foresightTuner() {
        return new ForesightTuner(Constants::createLocalizer, Constants::createDrivetrain);
    }

    /** Checks the result. The tests that follow a path need the Foresight Tuner done first. */
    @Tuner(name = "4. Tests")
    public static Procedure tests() {
        return new Tests(Constants::createDrivetrain, Constants::createLocalizer, Constants::createForesight);
    }
}
