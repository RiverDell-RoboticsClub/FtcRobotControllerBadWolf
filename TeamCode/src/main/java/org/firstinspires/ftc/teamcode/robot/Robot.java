package org.firstinspires.ftc.teamcode.robot;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.panels.PanelsSync;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Names;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;
import org.firstinspires.ftc.teamcode.subsystems.Drivetrain;
import org.firstinspires.ftc.teamcode.subsystems.FlowerBar;
import org.firstinspires.ftc.teamcode.subsystems.Gate;
import org.firstinspires.ftc.teamcode.subsystems.Hood;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.SecondShooterMotor;
import org.firstinspires.ftc.teamcode.subsystems.ShooterController;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;
import org.firstinspires.ftc.teamcode.subsystems.Turret;

import java.util.List;

/**
 * All of the robot's mechanisms in one object. Motors and servos are looked up here.
 *
 * In an OpMode:
 *   init()  robot = new Robot(hardwareMap);
 *   loop()  tell the mechanisms what to do, then call robot.update(dt) once
 *   stop()  robot.stop();
 *
 * If a name is missing from the Robot Configuration, INIT fails and the error shows the name.
 * Only the Pinpoint is optional.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class Robot {

    /** Reading the battery is slow, so read it at most this often, seconds. */
    private static final double BATTERY_READ_PERIOD_S = 0.1;

    public final Drivetrain drive;
    public final Intake intake;
    public final Transfer transfer;
    public final Gate gate;
    public final ShooterController shooter;
    public final Turret turret;
    public final Hood hood;
    public final FlowerBar flowerBar;
    /** Null when the Pinpoint is not in the Robot Configuration. */
    public final GoBildaPinpointDriver pinpoint;

    private final DcMotorEx shooterMotor;
    private final DcMotorEx shooterMotor2;
    private final VoltageSensor battery;
    private final ElapsedTime sinceBatteryRead = new ElapsedTime();
    private double lastVolts = Double.NaN;   // NaN = not read yet

    public Robot(HardwareMap hardwareMap) {
        PanelsSync.sync();   // numbers typed into Panels before INIT

        // Read all of a hub's encoders in one go. This makes every loop faster.
        for (LynxModule hub : hardwareMap.getAll(LynxModule.class)) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
        }
        List<VoltageSensor> sensors = hardwareMap.getAll(VoltageSensor.class);
        battery = sensors.isEmpty() ? null : sensors.get(0);

        drive = new Drivetrain(
                hardwareMap.get(DcMotor.class, Names.FRONT_LEFT),
                hardwareMap.get(DcMotor.class, Names.FRONT_RIGHT),
                hardwareMap.get(DcMotor.class, Names.BACK_LEFT),
                hardwareMap.get(DcMotor.class, Names.BACK_RIGHT));
        intake = new Intake(hardwareMap.get(DcMotorEx.class, Names.INTAKE));
        transfer = new Transfer(hardwareMap.get(DcMotorEx.class, Names.TRANSFER));
        gate = new Gate(hardwareMap.get(Servo.class, Names.GATE));
        turret = new Turret(
                hardwareMap.get(Servo.class, Names.TURRET_LEFT),
                hardwareMap.get(Servo.class, Names.TURRET_RIGHT));
        hood = new Hood(hardwareMap.get(Servo.class, Names.HOOD));
        flowerBar = new FlowerBar(hardwareMap.get(Servo.class, Names.FLOWER_BAR));

        // Two motors turn one flywheel. The first one's encoder controls the speed, the second copies it.
        shooterMotor = hardwareMap.get(DcMotorEx.class, Names.SHOOTER);
        shooterMotor2 = hardwareMap.get(DcMotorEx.class, Names.SHOOTER_2);
        shooterMotor.setDirection(RobotConstants.Shooter.SHOOTER_DIRECTION);
        shooterMotor2.setDirection(RobotConstants.Shooter.SHOOTER_2_DIRECTION);
        // FLOAT lets the flywheel coast to a stop instead of braking it hard.
        shooterMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooterMotor2.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooter = new ShooterController(ShooterGains.SHOOTER, shooterMotor, this::batteryVolts);
        shooter.setSecondMotor(
                new SecondShooterMotor(shooterMotor, shooterMotor2, ShooterGains.SHOOTER.ticksPerRev));

        // tryGet gives null instead of an error when the Pinpoint is missing.
        pinpoint = hardwareMap.tryGet(GoBildaPinpointDriver.class, Names.PINPOINT);
    }

    /** Call once per loop. dt is the time since the last loop, seconds. */
    public void update(double dt) {
        PanelsSync.sync();   // numbers typed into Panels just now
        shooter.update();
        turret.update(dt);
        hood.update(dt);
        flowerBar.update(dt);
    }

    /** Turns everything off and centres the turret. Call when the OpMode stops. */
    public void stop() {
        drive.stop();
        intake.stop();
        transfer.stop();
        shooter.setShooterOn(false);
        // No more updates are coming to switch the shooter off, so cut both motors here.
        shooterMotor.setPower(0.0);
        shooterMotor2.setPower(0.0);
        gate.close();
        turret.setAngleDeg(0.0);
        flowerBar.setDown(false);
        // These servos move a little each loop. No more loops are coming, so send them all the way.
        turret.finishMove();
        hood.finishMove();
        flowerBar.finishMove();
    }

    /** Battery voltage, at most 0.1 s old. NaN if there is no voltage sensor. */
    public double batteryVolts() {
        if (battery == null) return Double.NaN;
        if (Double.isNaN(lastVolts) || sinceBatteryRead.seconds() >= BATTERY_READ_PERIOD_S) {
            lastVolts = battery.getVoltage();
            sinceBatteryRead.reset();
        }
        return lastVolts;
    }

    /** True when the Pinpoint is connected and working. */
    public boolean pinpointReady() {
        return pinpoint != null
                && pinpoint.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY;
    }

    /** The Pinpoint's status in plain words, for telemetry. */
    public String pinpointStatus() {
        if (pinpoint == null) return "MISSING: not in the Robot Configuration";
        GoBildaPinpointDriver.DeviceStatus status = pinpoint.getDeviceStatus();
        if (status == null) return "NO READING: check its cable";
        switch (status) {
            case READY:                    return "READY";
            case NOT_READY:                return "STARTING UP";
            case CALIBRATING:              return "CALIBRATING: keep the robot still";
            case FAULT_NO_PODS_DETECTED:   return "NO PODS FOUND: check both pod cables";
            case FAULT_X_POD_NOT_DETECTED: return "FORWARD POD NOT FOUND: check the X pod cable";
            case FAULT_Y_POD_NOT_DETECTED: return "SIDEWAYS POD NOT FOUND: check the Y pod cable";
            default:                       return "FAULT: " + status;
        }
    }
}
