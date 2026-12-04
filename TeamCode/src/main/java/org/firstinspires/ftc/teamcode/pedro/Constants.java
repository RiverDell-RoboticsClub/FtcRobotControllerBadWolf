package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.follower.Follower;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.Encoder;
import com.pedropathing.revhub.localizers.RevHubIMU;
import com.pedropathing.revhub.localizers.TwoWheelConfig;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

public class Constants {

    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("frontLeft");
        c.frontRightName.set("frontRight");
        c.backLeftName.set("backLeft");
        c.backRightName.set("backRight");
        c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.frontRightDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backRightDirection.set(DcMotorSimple.Direction.FORWARD);
    });

    /*
    public static TwoWheelConfig localizerConfig = new TwoWheelConfig(c -> {
        c.xPodName.set("frontLeft");
        c.yPodName.set("backRight");
        c.imuName.set("imu");
        //c.xPodOffset.set(-0.2832265469783272);
        //c.yPodOffset.set(-3.4521370112848433);
        //c.forwardTicksToInches.set(1.414864523611509);
        //c.strafeTicksToInches.set(0.0028001941634651422);
        /*
        c.xPodOffset.set(11.286648581212052);
        c.yPodOffset.set(-18.53405409681919);
        c.forwardTicksToInches.set(33.15370647009644);
        c.strafeTicksToInches.set(0.008210460844801409);
        c.xPodOffset.set(-0.5648708415930825);
        c.yPodOffset.set(-0.302445499618643);
        c.forwardTicksToInches.set(0.0029732456762061910);
        c.strafeTicksToInches.set(0.002973245676206191);
        c.xPodDirection.set(Encoder.REVERSE);
        c.yPodDirection.set(Encoder.FORWARD);
        c.imu.set(new RevHubIMU(new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.LEFT,
                RevHubOrientationOnRobot.UsbFacingDirection.UP
        )));
    });
    */
//

    public static Follower create(HardwareMap h) {
        // return new Follower(Drivetrain, Localizer, Foresight);
        return null;
    }


}