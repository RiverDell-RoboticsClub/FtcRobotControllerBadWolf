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

import java.util.List;
import java.util.ArrayList;

//hello
@TeleOp (name = "TeleOpBad2")
public class TeleOp2 extends LinearOpMode {

    private Servo turret1;
    private Servo turret2;


    @Override
    public void runOpMode() throws InterruptedException {
        turret1 = hardwareMap.get(Servo.class, "servo1");
        turret2 = hardwareMap.get(Servo.class, "servo2");

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            turret1.setPosition(0.5);
            turret2.setPosition(0.5);

        }
    }
}
