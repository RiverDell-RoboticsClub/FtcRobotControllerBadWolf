package org.firstinspires.ftc.teamcode.tuning.autotune;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.subsystems.FlywheelController;

/** FtcAutoTune on the pollen flywheel (CLOSE gain set). See {@link FlywheelAutoTuneOpMode}. */
@TeleOp(name = "AutoTune Pollen Flywheel", group = "Tuning")
public class PollenFlywheelAutoTune extends FlywheelAutoTuneOpMode {

    @Override
    String label() {
        return "Pollen";
    }

    @Override
    String gainPrefix() {
        return "CLOSE";
    }

    @Override
    String motorName() {
        return "flywheel_motor_pollen"; // same name TeleOpBadWolf uses
    }

    @Override
    DcMotorSimple.Direction direction() {
        return DcMotorSimple.Direction.FORWARD; // same direction TeleOpBadWolf sets
    }

    @Override
    double targetRpm() {
        return FlywheelController.closeRPM;
    }
}
