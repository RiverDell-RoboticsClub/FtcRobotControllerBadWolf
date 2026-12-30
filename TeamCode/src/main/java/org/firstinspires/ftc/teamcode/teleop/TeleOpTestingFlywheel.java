//This imports all the ftc commands and stuff
package org.firstinspires.ftc.teamcode.teleop;

//This is to import the teleop and opMode stuff
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//hlo
import static org.firstinspires.ftc.teamcode.MyTeamUtil.all_the_if_statements;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.move_servos;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.openMotorGate;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.FlywheelAdvanced.Flywheel;
import org.firstinspires.ftc.teamcode.FlywheelAdvanced.FlywheelPID;

import java.util.List;
import java.util.ArrayList;

//hello
@TeleOp (name = "Flywheel Testing")
public class TeleOpTestingFlywheel extends LinearOpMode {



    @Override
    public void runOpMode() throws InterruptedException {

        FlywheelPID flywheel = new FlywheelPID(1500,0.0001, 0, 0, hardwareMap.get(DcMotorEx.class, "topShooter"), hardwareMap.get(DcMotorEx.class, "bottomShooter"));

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        boolean isA = false;

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            boolean wasA = isA;
            isA = gamepad1.a;

            flywheel.useOutput(System.nanoTime(), flywheel.flywheel_motor_1.getVelocity(), telemetry);

            if (wasA && !isA) {
                flywheel.setkP(flywheel.getkP() + 0.00002);
            }
        }
    }
}