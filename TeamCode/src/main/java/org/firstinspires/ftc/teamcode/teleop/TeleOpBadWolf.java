//This imports all the ftc commands and stuff
package org.firstinspires.ftc.teamcode.teleop;

//This is to import the teleop and opMode stuff
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//hlo
import static org.firstinspires.ftc.teamcode.MyTeamUtil.all_the_if_statements;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.drive;
import static org.firstinspires.ftc.teamcode.MyTeamUtil.move_servos;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.subsystems.FlywheelController;

import java.util.List;
import java.util.ArrayList;

/**
 * Bad Wolf TeleOp.
 *
 * CONTROLS:
 *   Gamepad 1 (driver):  left stick = drive/strafe, right stick X = turn
 *                        right/left trigger = intake in/out
 *                        left/right bumper = pollen transfer
 *                        A (release) = flower servos
 *   Gamepad 2 (operator): HOLD Y = spin pollen flywheel (2360 RPM)
 *                        HOLD X = spin nectar flywheel (2890 RPM)
 *                        left stick Y = nectar hood, right stick Y = pollen hood
 *
 * FLYWHEELS: each wheel is run by a FlywheelController (custom PIDF loop from
 * MAINHORS26), NOT the hub's setVelocity(). The gate in front of each wheel
 * opens by itself once that wheel is at speed — the operator just holds the
 * button. To change shot speed, edit POLLEN_TARGET_RPM / NECTAR_TARGET_RPM
 * below (and keep closeRPM/farRPM in FlywheelController matching, AutoTune
 * reads those). To change how well the speed is HELD, tune the gains in
 * FlywheelController — or run the AutoTune OpModes (group "Tuning") and
 * paste the numbers they print.
 *
 * Loop order matters and is numbered in the code: inputs -> targets -> drive
 * -> flywheel loops -> gates -> intake/transfer -> hoods -> telemetry.
 */
@TeleOp (name = "TeleOpBadWolf")
public class TeleOpBadWolf extends LinearOpMode {
    private List<DcMotor> wheel_motors = new ArrayList<>();
    private List<Servo> flower_servos = new ArrayList<>();
    private DcMotor frontLeftMotor;
    private DcMotor backLeftMotor;
    private DcMotor frontRightMotor;
    private DcMotor backRightMotor;
    private DcMotorEx intakeMotor;
    private Servo flowerServo1;
    //hello
    private Servo flowerServo2;
    private Servo nectarHood;
    private Servo pollenHood;
    private Servo pollen_gate;
    private Servo nectar_gate;
    private DcMotorEx pollenTransferMotor;

    private DcMotorEx pollen_flywheel;
    private DcMotorEx nectar_flywheel;

    // Custom PIDF flywheel controllers (from MAINHORS26), one per wheel.
    // These replace the old SDK setVelocity() calls, which ran on default
    // REV hub PIDF gains: droopy under load, slow to recover after a shot,
    // and no battery-voltage compensation. See FlywheelController for the
    // tuning procedure — gains are starting points, tune feedforward first.
    private FlywheelController pollenController;
    private FlywheelController nectarController;

    // ===== CHANGE SHOT SPEED HERE =====
    // Flywheel target speeds in RPM (same speeds as before, converted from
    // ticks/sec at 28 ticks/rev: 1100 tps = 2357 RPM, 1350 tps = 2893 RPM).
    // Pollen must stay BELOW 2600 and nectar at/above it, or the wheels swap
    // gain sets (see RPM_SWITCH_THRESHOLD in FlywheelController).
    private static final double POLLEN_TARGET_RPM = 2360;
    private static final double NECTAR_TARGET_RPM = 2890;

    // Gate servo positions (unchanged from before). If a gate opens when it
    // should be closed (or the reverse), swap these two numbers.
    private static final double GATE_OPEN_POSITION = 0;
    private static final double GATE_CLOSED_POSITION = 1;

    // The gate only opens after the wheel has held at-speed (+/-50 RPM) for
    // this long, so a shot never leaves while the wheel is still ramping up
    // through the tolerance window. After a shot dips the speed, the gate
    // closes again until the wheel recovers and holds at-speed once more.
    private static final double AT_SPEED_DWELL_SECONDS = 0.125;

    @Override
    public void runOpMode() throws InterruptedException {

        //All the variables I set aside for motors and made empty I am now actually assigning the motors from the hardware map (this stores all the actual motors of the robot)
        frontLeftMotor = hardwareMap.get(DcMotor.class, "frontLeft");
        backLeftMotor = hardwareMap.get(DcMotor.class, "backLeft");
        frontRightMotor = hardwareMap.get(DcMotor.class, "frontRight");
        backRightMotor = hardwareMap.get(DcMotor.class, "backRight");

        intakeMotor = hardwareMap.get(DcMotorEx.class, "intake");

        flowerServo1 = hardwareMap.get(Servo.class, "flower_servo_1");
        flowerServo2 = hardwareMap.get(Servo.class, "flower_servo_2");

        pollenHood = hardwareMap.get(Servo.class, "pollenHood");
        nectarHood = hardwareMap.get(Servo.class, "nectarHood");

        pollenTransferMotor = hardwareMap.get(DcMotorEx.class, "pollenTransferMotor");

        nectar_flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_nectar");
        pollen_flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_pollen");

        nectar_gate = hardwareMap.get(Servo.class, "gate_nectar");
        pollen_gate = hardwareMap.get(Servo.class, "gate_pollen");

        nectar_flywheel.setDirection(DcMotorEx.Direction.FORWARD);
        pollen_flywheel.setDirection(DcMotorEx.Direction.FORWARD);

        // Battery voltage sensor: the controllers read live voltage every loop
        // and scale feedforward power with it, so shot speed stays the same at
        // 11 V as at 13 V. If this sensor is missing, they assume 11 V.
        // feedforward as the battery drops during a match.
        VoltageSensor batteryVoltage = null;
        if (hardwareMap.voltageSensor.iterator().hasNext()) {
            batteryVoltage = hardwareMap.voltageSensor.iterator().next();
        }

        // One controller per flywheel. The constructors set the motors to
        // RUN_WITHOUT_ENCODER (the controller reads the encoder itself and
        // sets raw power — that's the whole point of a custom loop) and
        // FLOAT zero-power behavior so the wheels coast down gently.
        pollenController = new FlywheelController(pollen_flywheel, telemetry, batteryVoltage);
        nectarController = new FlywheelController(nectar_flywheel, telemetry, batteryVoltage);
        pollenController.setTargetRpm(0);
        nectarController.setTargetRpm(0);
        pollenController.setShooterOn(false);
        nectarController.setShooterOn(false);

        //This is setting the directions for the spinning of the motors (the reverse is because of some weird meca wheel stuff)
        frontLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        frontRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);

        wheel_motors.add(frontLeftMotor);
        wheel_motors.add(backLeftMotor);
        wheel_motors.add(frontRightMotor);
        wheel_motors.add(backRightMotor);

        flower_servos.add(flowerServo1);
        flower_servos.add(flowerServo2);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        boolean isA = false;

        // Loop timer: measures how long one full TeleOp loop takes.
        // Faster loops = the flywheel PIDF reacts sooner. Healthy is under
        // ~20 ms (50+ loops/sec). If it climbs, something in the loop is slow
        // (usually too much telemetry or a blocking call).
        ElapsedTime loopTimer = new ElapsedTime();

        // Timers tracking how long each wheel has continuously held at-speed.
        ElapsedTime pollenAtSpeedTimer = new ElapsedTime();
        ElapsedTime nectarAtSpeedTimer = new ElapsedTime();
        boolean pollenWasAtSpeed = false;
        boolean nectarWasAtSpeed = false;

        waitForStart();

        if (isStopRequested()) return;

        while (opModeIsActive()) {

            boolean wasA = isA;
            isA = gamepad1.a;

            // --- 1. Read driver inputs and update flywheel targets FIRST ---
            // (Before, setVelocity/gate ran before the gamepad block updated
            // the target, so everything lagged one loop behind the buttons.)
            // Hold gamepad2 Y to spin pollen, hold gamepad2 X to spin nectar.
            boolean spinPollen = gamepad2.y;
            boolean spinNectar = gamepad2.x;

            pollenController.setTargetRpm(spinPollen ? POLLEN_TARGET_RPM : 0);
            pollenController.setShooterOn(spinPollen);
            nectarController.setTargetRpm(spinNectar ? NECTAR_TARGET_RPM : 0);
            nectarController.setShooterOn(spinNectar);

            // --- 2. Drive ---
            double vertical_value = -gamepad1.left_stick_y;
            double horizontal_value = gamepad1.left_stick_x;
            double spin_amount = gamepad1.right_stick_x;

            drive(horizontal_value, vertical_value, spin_amount, wheel_motors);

            // --- 3. Run the flywheel PIDF loops ---
            pollenController.update();
            nectarController.update();

            // --- 4. Gates: open only on a held at-speed, close otherwise ---
            // The timer starts the first loop the wheel enters the +/-50 RPM
            // window. Gate opens only if it STAYS in the window for the full
            // dwell time — passing through the window while ramping up does
            // not count. A shot knocks speed out of the window, the gate
            // closes, and it reopens only after recovery + dwell again.
            boolean pollenAtSpeed = spinPollen && pollenController.isAtSpeed();
            if (pollenAtSpeed && !pollenWasAtSpeed) {
                pollenAtSpeedTimer.reset();
            }
            pollenWasAtSpeed = pollenAtSpeed;
            if (pollenAtSpeed && pollenAtSpeedTimer.seconds() >= AT_SPEED_DWELL_SECONDS) {
                pollen_gate.setPosition(GATE_OPEN_POSITION);
            } else {
                pollen_gate.setPosition(GATE_CLOSED_POSITION);
            }

            boolean nectarAtSpeed = spinNectar && nectarController.isAtSpeed();
            if (nectarAtSpeed && !nectarWasAtSpeed) {
                nectarAtSpeedTimer.reset();
            }
            nectarWasAtSpeed = nectarAtSpeed;
            if (nectarAtSpeed && nectarAtSpeedTimer.seconds() >= AT_SPEED_DWELL_SECONDS) {
                nectar_gate.setPosition(GATE_OPEN_POSITION);
            } else {
                nectar_gate.setPosition(GATE_CLOSED_POSITION);
            }

            // --- 5. Intake, transfer, flower servos (unchanged) ---
            all_the_if_statements(intakeMotor, gamepad1.right_trigger_pressed, gamepad1.left_trigger_pressed);
            all_the_if_statements(pollenTransferMotor, gamepad1.left_bumper, gamepad1.right_bumper);

            if (wasA && !isA) {
                move_servos(flower_servos);
            }

            // --- 6. Hood servos (now clamped to [0, 1]) ---
            // Holding the stick nudges the hood 0.01 per loop. Range.clip keeps
            // the commanded position inside the servo's legal 0..1 range.
            if (gamepad2.left_stick_y > 0) {
                nectarHood.setPosition(Range.clip(nectarHood.getPosition() + 0.01, 0, 1));
            } else if (gamepad2.left_stick_y < 0) {
                nectarHood.setPosition(Range.clip(nectarHood.getPosition() - 0.01, 0, 1));
            }
            if (gamepad2.right_stick_y > 0) {
                pollenHood.setPosition(Range.clip(pollenHood.getPosition() + 0.01, 0, 1));
            } else if (gamepad2.right_stick_y < 0) {
                pollenHood.setPosition(Range.clip(pollenHood.getPosition() - 0.01, 0, 1));
            }

            // --- 7. Telemetry ---
            // Loop time first: milliseconds for the last full loop, and loops
            // per second (Hz). Watch this while tuning — PID gains assume a
            // reasonably fast, steady loop.
            double loopMs = loopTimer.milliseconds();
            loopTimer.reset();
            telemetry.addData("Loop Time", "%.1f ms (%.0f Hz)", loopMs,
                    loopMs > 0 ? 1000.0 / loopMs : 0);
            // Watch Current RPM vs Target RPM while tuning: steady offset =
            // feedforward/integral issue, wobbling around target = kP too high.
            telemetry.addData("Pollen Target RPM", "%.0f", pollenController.getTargetRpm());
            telemetry.addData("Pollen Current RPM", "%.0f", pollenController.getCurrentRPM());
            telemetry.addData("Pollen At Speed", pollenAtSpeed);
            telemetry.addData("Nectar Target RPM", "%.0f", nectarController.getTargetRpm());
            telemetry.addData("Nectar Current RPM", "%.0f", nectarController.getCurrentRPM());
            telemetry.addData("Nectar At Speed", nectarAtSpeed);
            telemetry.update();
        }
    }
}
