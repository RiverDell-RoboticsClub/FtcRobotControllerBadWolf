package org.firstinspires.ftc.teamcode.tuning.autotune;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.subsystems.FlywheelController;

/** FtcAutoTune on the nectar flywheel (FAR gain set). See {@link FlywheelAutoTuneOpMode}. */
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
