package org.firstinspires.ftc.teamcode.tuning.autotune;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.subsystems.FlywheelController;

/**
 * FtcAutoTune on the nectar flywheel (FAR gain set). See {@link FlywheelAutoTuneOpMode} for how the test works.
 *
 * This file only says WHICH wheel to tune. If the motor's config name or
 * direction ever changes in TeleOpBadWolf, change it here too — the tuner
 * must spin the same motor the same way TeleOp does, or the gains are
 * for a wheel that doesn't exist.
 */
@TeleOp(name = "AutoTune Nectar Flywheel", group = "Tuning")
public class NectarFlywheelAutoTune extends FlywheelAutoTuneOpMode {

    @Override
    String label() {
        return "Nectar";
    }

    @Override
    String gainPrefix() {
        return "FAR";
    }

    @Override
    String motorName() {
        return "flywheel_motor_nectar"; // same name TeleOpBadWolf uses
    }

    @Override
    DcMotorSimple.Direction direction() {
        return DcMotorSimple.Direction.FORWARD; // same direction TeleOpBadWolf sets
    }

    @Override
    double targetRpm() {
        return FlywheelController.farRPM;
    }
}
