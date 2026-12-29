package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The four mecanum wheels. Driving is robot-centric: "forward" is always the front of the robot.
 *
 * Call drive() once every loop with the stick values, and stop() at the end of the match.
 */
public final class Drivetrain {

    /**
     * Inputs smaller than this count as zero, so a stick that does not rest exactly at center
     * cannot make the robot creep. Bigger inputs are used as they are. This must stay below
     * RobotConstants.Drive.AIM_TURN_MIN, or small aiming turns would be thrown away.
     */
    static final double DEADBAND = 0.05;

    private final DcMotor frontLeft;
    private final DcMotor frontRight;
    private final DcMotor backLeft;
    private final DcMotor backRight;

    public Drivetrain(DcMotor frontLeft, DcMotor frontRight, DcMotor backLeft, DcMotor backRight) {
        this.frontLeft = frontLeft;
        this.frontRight = frontRight;
        this.backLeft = backLeft;
        this.backRight = backRight;

        // The left and right motors are mirror images, so one side has to be reversed.
        frontLeft.setDirection(RobotConstants.Drive.FRONT_LEFT_DIRECTION);
        frontRight.setDirection(RobotConstants.Drive.FRONT_RIGHT_DIRECTION);
        backLeft.setDirection(RobotConstants.Drive.BACK_LEFT_DIRECTION);
        backRight.setDirection(RobotConstants.Drive.BACK_RIGHT_DIRECTION);

        for (DcMotor motor : new DcMotor[] {frontLeft, frontRight, backLeft, backRight}) {
            // BRAKE makes the robot stop when the sticks are released instead of coasting.
            motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            // The Pinpoint tracks the robot, so the wheels do not need their encoders.
            motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }
    }

    /**
     * Drives the robot. The first three inputs go from -1 to 1.
     *
     * @param forward     positive drives forward
     * @param strafeRight positive slides right
     * @param turnRight   positive turns clockwise
     * @param speedLimit  0 to 1, slows everything down (1 = full speed)
     */
    public void drive(double forward, double strafeRight, double turnRight, double speedLimit) {
        double f = deadband(forward);
        double s = deadband(strafeRight);
        double t = deadband(turnRight);

        double fl = f + s + t;
        double bl = f - s + t;
        double fr = f - s - t;
        double br = f + s - t;

        // Adding inputs can ask a wheel for more than 1. Divide all four by the biggest one:
        // cutting off only the wheel that is too big would change the driving direction.
        double biggest = Math.max(
                Math.max(Math.abs(fl), Math.abs(bl)),
                Math.max(Math.abs(fr), Math.abs(br)));
        double scale = speedLimit / Math.max(1.0, biggest);

        setPowers(fl * scale, fr * scale, bl * scale, br * scale);
    }

    /** Stops all four wheels. */
    public void stop() {
        setPowers(0, 0, 0, 0);
    }

    private void setPowers(double fl, double fr, double bl, double br) {
        frontLeft.setPower(fl);
        frontRight.setPower(fr);
        backLeft.setPower(bl);
        backRight.setPower(br);
    }

    private static double deadband(double input) {
        return Math.abs(input) < DEADBAND ? 0 : input;
    }
}
