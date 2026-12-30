package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.Auto;

/**
 * Our autonomous: shoot the preloaded pollen, then strafe left, back up, and strafe left again.
 *
 * PLACE THE ROBOT FACING THE HIVE. The turret stays straight ahead and does not aim here.
 *
 * It drives by time. The times come from our old auto and the rebuilt robot will not move the same
 * distance, so RETIME them on the field in RobotConstants.Auto.
 */
@Autonomous(name = "Autonomous Geetha", group = "Robot")
public class AutonomousGeetha extends AutoBase {

    @Override
    public void runAuto() {
        shoot();
        shooterOff();
        waitSeconds(Auto.PAUSE_S);
        strafeLeft(Auto.STRAFE_LEFT_S);
        driveBackward(Auto.BACK_UP_S);
        strafeLeft(Auto.STRAFE_LEFT_AGAIN_S);
    }
}
