package org.firstinspires.ftc.teamcode.teleop.tests;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;


/**
 * OLD manual flywheel tuning test (nectar wheel, raw kS/kV/kP power).
 * Superseded by the AutoTune OpModes (group "Tuning"), which measure the
 * gains automatically. Kept for reference / hand-checking.
 * Buttons: B release = kS +0.001, A release = kP +0.00001, Y release = kP +0.0001.
 */
@TeleOp(name = "TuningTestingFlywheels (old)", group = "Tuning")
public class TuningTestingFlywheels extends LinearOpMode {

    private DcMotorEx flywheel;

    private boolean isB = false;
    private boolean wasB = false;

    private boolean isA = false;
    private boolean wasA = false;
    private boolean isY = false;

    private boolean wasY = false;

    @Override
    public void runOpMode() {
        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_nectar");
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        double kS = 0.044;
        double kV = 0.0003665;

        //kV = 0.000365
        //kV = 0.000368
        //kV =
        double kP = 0;

        double power = 0;

        double targetVelocity = 1350;
        telemetry.addLine("Flywheel PID Ready");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {

            wasA = isA;
            isA = gamepad1.a;

            wasB = isB;
            isB = gamepad1.b;

            double currentVelocity = flywheel.getVelocity();
            telemetry.addData("Power", power);
            telemetry.addData("Velocity", currentVelocity);
            telemetry.addData("Velocity constant", kV * 1000);
            telemetry.addData("Static constant", kS);
            telemetry.addData("Proportional constant", kP * 100);
            if (currentVelocity != 0) {
                telemetry.addData("Static constant achieved", kS);
            }
            telemetry.update();


            if (!isB && wasB) {
                kS = kS + 0.001;
            }

            if (!isA && wasA) {
                kP = kP + 0.00001;
            }
            // double power = controller.update(targetVelocity, currentVelocity);
            wasY = isY;
            isY = gamepad1.y;

            if (!isY && wasY) {
                kP  = kP + 0.0001;
            }

            power = (kS * Math.signum(targetVelocity))
                    + (kV * targetVelocity)
                    + (kP * (targetVelocity - currentVelocity));

            // Clamp to legal motor power; button-mashing kP up could exceed 1.
            flywheel.setPower(Math.max(-1.0, Math.min(1.0, power)));

        }

    }
}