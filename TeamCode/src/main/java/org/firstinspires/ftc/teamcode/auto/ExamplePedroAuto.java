package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.aim.FieldTargets;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Auto;

/**
 * An example auto with Pedro Pathing: shoot, collect more pollen, come back, and shoot again.
 *
 * THE POSITIONS ARE MADE UP. Change them in RobotConstants.Auto, check that nothing on the field is
 * in the way, then delete the @Disabled line to show this auto on the Driver Station.
 *
 * Start in the reset corner, the same place as when you hold X in TeleOp.
 */
@Disabled
@Autonomous(name = "Example Pedro Auto", group = "Robot")
public class ExamplePedroAuto extends PedroAutoBase {

    @Override
    public void runAuto() {
        startAt(FieldTargets.resetPose(Alliance.RED));

        // Shoot the pollen we start with.
        driveTo(Auto.SHOOT_SPOT);
        shoot();

        // Collect more while driving.
        startIntake();
        driveTo(Auto.COLLECT_SPOT);
        waitSeconds(Auto.COLLECT_S);
        stopIntake();

        // Come back in a curve and shoot again.
        curveTo(Auto.CURVE_POINT, Auto.SHOOT_SPOT);
        shoot();

        driveTo(Auto.PARK_SPOT);
    }
}
