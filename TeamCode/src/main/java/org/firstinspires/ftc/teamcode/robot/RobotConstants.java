package org.firstinspires.ftc.teamcode.robot;

import com.pedropathing.math.Pose;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.auto.PedroAutoBase;
import org.firstinspires.ftc.teamcode.subsystems.ShooterController;

/**
 * EVERY NAME AND NUMBER YOU MIGHT NEED TO CHANGE IS IN THIS FILE.

 * What is where, from top to bottom:
 *   Names .......... motor, servo and sensor names in the Robot Configuration
 *   Gate ........... gate servo positions
 *   FlowerBar ...... flower bar servo positions
 *   Hood ........... hood servo positions
 *   Shooter ........ shooting speed, idle speed, and the Y shoot sequence
 *   Feed ........... intake and transfer powers
 *   Turret ......... servo directions, gears, limits, and aiming
 *   Drive .......... wheel directions, and turning to face the hive
 *   Auto ........... autonomous powers, times and positions
 *   Controls ....... how the triggers and sticks feel
 *   Odometry ....... where the two Pinpoint pods are
 *   Field .......... robot size, reset button times, and where the hives are
 *   ShooterGains ... flywheel tuning: paste the Shooter Auto Tune result here
 *   ShotData ....... hood angle and speed for each distance (switched off for now)
 *   ShooterSafety .. when a shooter fault trips
 *   Testing ........ speeds for the two setup OpModes
 *   Logging ........ the run recorder and its live web page

 * The shooter numbers can be tried live in Panels, without uploading. They are lost when the robot
 * restarts, so copy the good ones into this file. See docs/Shooter-Tuning-Guide.pdf

 * To use one somewhere else, write the section and then the name: RobotConstants.Gate.OPEN

 * Labels used in the comments:
 *   CHECK or MEASURE  a starting guess: confirm it on the robot before a match
 *   33950             copied from team 33950 (BioHORS); it was right for THEIR robot
 *   BAD WOLF          came from our own older code
 */
public final class RobotConstants {
    private RobotConstants() { }

    /** Names must match the Robot Configuration on the Driver Station exactly. */
    public static final class Names {
        private Names() { }

        public static final String FRONT_LEFT = "frontLeft";
        public static final String FRONT_RIGHT = "frontRight";
        public static final String BACK_LEFT = "backLeft";
        public static final String BACK_RIGHT = "backRight";

        public static final String INTAKE = "intake";
        public static final String TRANSFER = "transfer";
        public static final String SHOOTER = "shooter";
        public static final String SHOOTER_2 = "shooter2";

        public static final String TURRET_LEFT = "servoLeft";
        public static final String TURRET_RIGHT = "servoRight";
        public static final String HOOD = "pollenHood";
        public static final String GATE = "gate_pollen";
        public static final String FLOWER_BAR = "flower_servo_1";

        public static final String PINPOINT = "pinpoint";
    }

    /** The one gate in front of the shooter. */
    public static final class Gate {
        private Gate() { }

        public static double OPEN = 0.0;     // BAD WOLF. CHECK
        public static double CLOSED = 1.0;   // BAD WOLF. CHECK
    }

    /** The flower bar: one servo now. */
    public static final class FlowerBar {
        private FlowerBar() { }

        public static double STOWED = 0.0;   // BAD WOLF. CHECK which end is up
        public static double DOWN = 1.0;     // BAD WOLF. CHECK
        /** Motion profile, servo units per second and per second squared (33950). */
        public static double MAX_SPEED = 2.5;
        public static double MAX_ACCEL = 15.0;
    }

    /** The hood servo. */
    public static final class Hood {
        private Hood() { }

        /** Where the hood sits with the shot table off. BAD WOLF (our auto used 0.7). CHECK. */
        public static double DEFAULT_POS = 0.7;
        /** Gamepad 2's right stick moves the hood this fast, servo units per second. */
        public static double TRIM_PER_S = 0.25;

        /** Hood angles, degrees back from vertical, and the servo position at each. MEASURE. */
        public static double STEEP_DEG = 15.0;
        public static double FLAT_DEG = 25.0;
        public static double POS_AT_STEEP = 0.7;
        public static double POS_AT_FLAT = 0.7;

        /** Motion profile, servo units per second and per second squared (33950). */
        public static double MAX_SPEED = 2.0;
        public static double MAX_ACCEL = 10.0;
    }

    /** The two-motor shooter's speeds and the shoot sequence. */
    public static final class Shooter {
        private Shooter() { }

        // CHECK one motor at a time with the Hardware Check OpMode.
        public static final DcMotorSimple.Direction SHOOTER_DIRECTION = DcMotorSimple.Direction.FORWARD;
        public static final DcMotorSimple.Direction SHOOTER_2_DIRECTION = DcMotorSimple.Direction.REVERSE;
        /** shooter2's power as a fraction of shooter's, 0 to 1. */
        public static double SHOOTER_2_POWER = 1.0;

        /** Speed whenever we are not shooting, rpm. */
        public static double IDLE_RPM = 1500.0;
        /** Shooting speed, rpm. The shot table replaces it when that is on. */
        public static double SHOOT_RPM = 2480.0;
        /** One d-pad left / right press changes the shooting speed this much, rpm. */
        public static double RPM_TRIM_STEP = 20.0;

        // ----- The Y shoot sequence (all 33950) -----
        /** Longest wait for full speed before shooting anyway, seconds. */
        public static double SPIN_UP_TIMEOUT_S = 2.0;
        /** How long the gate stays open and feeds, seconds: four pollen. */
        public static double SHOOT_TIME_S = 1.8;
        /** Extra rpm added for each pollen after the first, so the last one is not short. */
        public static double BOOST_RPM_PER_SHOT = 68.0;
        public static double BOOST_SHOT_SPACING_S = 0.4;
        public static double BOOST_MAX_RPM = 220.0;

        /**
         * true: hood angle and shooting speed follow the distance to the hive (see ShotData below).
         * Leave false until Hood.POS_AT_STEEP and POS_AT_FLAT are measured on this robot, because
         * a wrong number drives the hood into its end stop.
         */
        public static boolean SHOT_TABLE_ENABLED = false;
    }

    /** Intake motor and transfer motor. Positive power moves pollen toward the shooter. */
    public static final class Feed {
        private Feed() { }

        // CHECK both: right trigger must pull pollen IN.
        public static final DcMotorSimple.Direction INTAKE_DIRECTION = DcMotorSimple.Direction.REVERSE;
        public static final DcMotorSimple.Direction TRANSFER_DIRECTION = DcMotorSimple.Direction.FORWARD;

        public static double INTAKE_POWER = 1.0;
        public static double OUTTAKE_POWER = 1.0;
        /** Transfer power while collecting against the closed gate. */
        public static double TRANSFER_INTAKE_POWER = 1.0;
        /** Powers while the Y shoot sequence feeds the shooter: everything at full power. */
        public static double INTAKE_SHOOT_POWER = 1.0;
        public static double TRANSFER_SHOOT_POWER = 1.0;
    }

    /** The turret: two REV servos geared to it together. */
    public static final class Turret {
        private Turret() { }

        // Gears: each servo's 59T turns a 12T on a shared axle; a 44T on that axle turns the 90T turret.
        public static final double SERVO_GEAR_TEETH = 59.0;
        public static final double AXLE_INPUT_TEETH = 12.0;
        public static final double AXLE_OUTPUT_TEETH = 44.0;
        public static final double TURRET_GEAR_TEETH = 90.0;
        /** Turret degrees per servo degree: (59/12) x (44/90) = 2.4037. */
        public static final double TURRET_DEG_PER_SERVO_DEG =
                (SERVO_GEAR_TEETH / AXLE_INPUT_TEETH) * (AXLE_OUTPUT_TEETH / TURRET_GEAR_TEETH);

        /** REV Smart Robot Servo: 270 degrees over a 500 to 2500 us pulse. CHECK on the robot. */
        public static double SERVO_RANGE_DEG = 270.0;
        public static final double SERVO_PWM_LOW_US = 500.0;
        public static final double SERVO_PWM_HIGH_US = 2500.0;

        /**
         * A positive turret angle must turn the turret LEFT (counter-clockwise from above).
         * CHECK with the Turret Setup OpMode. If the two servos are mounted facing OPPOSITE ways,
         * one of these must be the opposite of the other, or they fight and overheat.
         */
        public static final Servo.Direction LEFT_DIRECTION = Servo.Direction.REVERSE;
        public static final Servo.Direction RIGHT_DIRECTION = Servo.Direction.REVERSE;

        /** Servo position with the turret pointing straight ahead. */
        public static double CENTRE_POS = 0.5;
        /**
         * Limits either side of straight ahead, degrees. ONLY THESE STOP THE TURRET: the servos could
         * turn it about 324 degrees each way and wind up its wires. CHECK the wires reach both limits.
         * Keep them under 180, or a target straight behind makes the turret swing all the way round.
         */
        public static double MIN_DEG = -170.0;
        public static double MAX_DEG = 170.0;
        /** Within this many degrees counts as aimed (33950). */
        public static double ON_TARGET_DEG = 2.0;

        /** Motion profile: top speed deg/s and acceleration deg/s^2 (33950). CHECK. */
        public static double MAX_SPEED_DEG_PER_S = 240.0;
        public static double MAX_ACCEL_DEG_PER_S2 = 1500.0;

        /** Turret centre from the robot's centre, inches: +X forward, +Y left. CHECK: measure it. */
        public static double X_OFFSET_IN = 0.0;
        public static double Y_OFFSET_IN = 0.0;

        /** One bumper press moves the aim this much, up to the maximum, degrees (33950). */
        public static double NUDGE_STEP_DEG = 2.0;
        public static double NUDGE_MAX_DEG = 20.0;
        /** After a position reset the turret holds straight ahead this long, seconds (33950). */
        public static double RESET_HOLD_S = 0.9;
        /** Pollen's speed over the ground, in/s, to lead shots while driving. 0 = no lead (33950). */
        public static double BALL_GROUND_SPEED_IN_PER_S = 0.0;
        /** How much of each new speed reading is used when leading shots, 0 to 1. Lower is smoother. */
        public static double VELOCITY_FILTER_ALPHA = 0.5;
    }

    /** Mecanum drive. */
    public static final class Drive {
        private Drive() { }

        // From the Pedro Mecanum Tuner, January 1, 2027.
        public static final DcMotorSimple.Direction FRONT_LEFT_DIRECTION = DcMotorSimple.Direction.FORWARD;
        public static final DcMotorSimple.Direction BACK_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
        public static final DcMotorSimple.Direction FRONT_RIGHT_DIRECTION = DcMotorSimple.Direction.REVERSE;
        public static final DcMotorSimple.Direction BACK_RIGHT_DIRECTION = DcMotorSimple.Direction.REVERSE;

        /** Drive speed limit while the flower bar is down, 0 to 1 (33950). */
        public static double FLOWER_BAR_DOWN_SPEED = 0.6;
        /** Top speed, inches per second. Only used to reject impossible positions. CHECK. */
        public static double MAX_SPEED_IN_PER_S = 65.0;

        // MANUAL mode: hold left trigger and the whole robot turns to face the hive (33950). CHECK.
        /** Turn power per radian of aim error. Raise it if aiming is slow, lower it if it wobbles. */
        public static double AIM_TURN_P = 1.2;
        /** Smallest and largest turn power used while aiming. */
        public static double AIM_TURN_MIN = 0.06;
        public static double AIM_TURN_MAX = 0.7;
        /** Closer than this counts as aimed, degrees. */
        public static double AIM_TOLERANCE_DEG = 2.0;
    }

    /** Autonomous: powers, times and positions. CHECK all of these on the field. */
    public static final class Auto {
        private Auto() { }

        /** Power for every timed move, 0 to 1. */
        public static double DRIVE_POWER = 0.5;

        // ----- AutonomousGeetha: how long each step lasts, seconds -----
        public static double PAUSE_S = 0.5;
        public static double STRAFE_LEFT_S = 0.4;
        public static double BACK_UP_S = 0.7;
        public static double STRAFE_LEFT_AGAIN_S = 0.8;

        // ----- ExamplePedroAuto: MADE-UP positions, written for RED -----
        // position(x, y, heading): inches from the field centre, and degrees. 0 faces BLUE.
        public static final Pose SHOOT_SPOT = PedroAutoBase.position(-40, 36, 0);
        public static final Pose COLLECT_SPOT = PedroAutoBase.position(-20, 50, 0);
        public static final Pose CURVE_POINT = PedroAutoBase.position(-30, 55, 0);
        public static final Pose PARK_SPOT = PedroAutoBase.position(-55, 50, 0);
        /** How long to keep collecting after arriving, seconds. */
        public static double COLLECT_S = 0.5;

        // ----- When to stop waiting, seconds -----
        /** The turret gets this long to aim, then shoot() shoots anyway. */
        public static double AIM_TIMEOUT_S = 1.0;
        /** One driveTo() or curveTo() may take this long. Raise it for a very long path. */
        public static double DRIVE_TIMEOUT_S = 5.0;
        /** One turnTo() may take this long. */
        public static double TURN_TIMEOUT_S = 1.5;
        /** Closer than this counts as turned, degrees. */
        public static double TURN_TOLERANCE_DEG = 2.0;
    }

    /** How the gamepads feel. What each button does is in teleop/TeleOpBadWolf.java. */
    public static final class Controls {
        private Controls() { }

        /** A trigger pulled further than this counts as held, 0 to 1. */
        public static double TRIGGER_HELD = 0.3;
        /** Smaller hood stick movements are ignored, because sticks rarely rest at exactly 0. */
        public static double HOOD_STICK_DEADBAND = 0.1;
        /** Smaller drive inputs are ignored. Keep this below Drive.AIM_TURN_MIN. */
        public static double DRIVE_DEADBAND = 0.05;
    }

    /**
     * The two swing arm pods on the Pinpoint. From the Pinpoint Tuner, January 1, 2027. If a pod is
     * moved, run the tuner again and copy the numbers it shows into here.
     */
    public static final class Odometry {
        private Odometry() { }

        public static final GoBildaPinpointDriver.GoBildaOdometryPods POD_TYPE =
                GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_SWINGARM_POD;
        /** How far LEFT of centre the forward pod is (negative if it is on the right). */
        public static double X_POD_OFFSET_IN = 2.629308325099194;
        /** How far FORWARD of centre the sideways pod is (negative if it is behind). */
        public static double Y_POD_OFFSET_IN = -4.918175044022207;
        /** x must go up when the robot is pushed forward, y must go up when it is pushed left. */
        public static final GoBildaPinpointDriver.EncoderDirection X_POD_DIRECTION =
                GoBildaPinpointDriver.EncoderDirection.REVERSED;
        public static final GoBildaPinpointDriver.EncoderDirection Y_POD_DIRECTION =
                GoBildaPinpointDriver.EncoderDirection.REVERSED;
    }

    /**
     * Field frame (33950): inches, origin at the field centre, +X toward the BLUE side, +Y away
     * from the audience, heading in radians counter-clockwise from +X. RED is x less than 0.
     */
    public static final class Field {
        private Field() { }

        /** Centre of the field to the inside of a wall. */
        public static final double WALL_IN = 70.674;
        /** Robot centre to its back, and its width, inches. MEASURE: these are 33950's robot. */
        public static double ROBOT_CENTRE_TO_BACK_IN = 7.8;
        public static double ROBOT_WIDTH_IN = 17.84;
        /** Hold X this long to reset the position, seconds. */
        public static double RESET_HOLD_S = 0.5;
        /** Two X presses within this time toggle MANUAL, seconds. */
        public static double DOUBLE_TAP_S = 0.4;

        // ----- Where the hives are. The turret aims at these. -----
        /** Each hive's pivot from the field centre along x, inches (game manual 9.6). */
        public static final double HIVE_PIVOT_X_IN = 12.75;
        /** From the pivot to a cell's open outer face along y, inches (FIRST's field CAD). */
        public static final double CELL_OUTER_FACE_FROM_PIVOT_IN = 18.528;
        /** We aim at the middle of the cell, halfway between the pivot and the outer face. */
        public static final double CELL_CENTRE_FROM_PIVOT_IN = CELL_OUTER_FACE_FROM_PIVOT_IN / 2.0;
        /**
         * How far past the centre line (y = 0) the robot must go before we switch cells, inches.
         * Without this gap the turret would swing back and forth while the robot sits on the line.
         */
        public static final double HALF_SWITCH_HYSTERESIS_IN = 2.0;
    }

    /**
     * The flywheel's tuning numbers. ShooterController uses them.
     *
     * These come from the "Shooter Auto Tune" OpMode on our robot. Run it again if the wheel, motors
     * or gearing change, then paste the block it prints between the two PASTE lines below.
     */
    public static final class ShooterGains {
        private ShooterGains() { }

        public static final ShooterController.Config SHOOTER = new ShooterController.Config();

        static {
            // ----- Facts and choices. The tuner does not print these, so leave them here. -----
            SHOOTER.label = "Shooter";
            SHOOTER.targetRpm = RobotConstants.Shooter.SHOOT_RPM;
            // goBILDA 6000 rpm motor: 28 ticks per turn. CHECK: only right if the motor turns the
            // flywheel 1:1. With gears or pulleys, use 28 x (motor turns per flywheel turn).
            SHOOTER.ticksPerRev = 28.0;
            SHOOTER.allowReverse = false;
            SHOOTER.bangBangMinTargetRpm = 1000.0; // below this speed, no full-power bursts

            // ===== PASTE START: replace everything from here to PASTE END with the tuner's block =====
            // Tuned and verified by Shooter Auto Tune (2027-01-01), battery 13.22 V at the start;
            // feedforward sweep r2 0.9967, rms 22.9 ticks/s; verified at 500, 2280 rpm.
            SHOOTER.ffReferenceVoltage = 12.0;
            SHOOTER.ffReferenceMaxTicksPerSec = 2191.7;
            SHOOTER.kF = 1.000;
            SHOOTER.kS = 0.0469;
            SHOOTER.kP = 0.002896;
            SHOOTER.kI = 0.0000000;
            SHOOTER.kD = 0.0000579;
            SHOOTER.bangBangRpm = 100;
            SHOOTER.integralLimit = 50.0;
            SHOOTER.derivativeAlpha = 0.90;
            SHOOTER.rpmFilterAlpha = 0.72;
            SHOOTER.powerSmoothingAlpha = 0.50;
            SHOOTER.rpmTolerance = 40;
            // Soft gains at 500 rpm and below, the plain gains (NaN) at 2280 and up, and a
            // blend between them, which is what our idle uses.
            SHOOTER.gainScheduleRpm = new double[] {500.0, 2280.0};
            SHOOTER.gainScheduleKp = new double[] {0.001448, Double.NaN};
            SHOOTER.gainScheduleKi = new double[] {0.0000000, Double.NaN};
            SHOOTER.gainScheduleKd = new double[] {0.0000145, Double.NaN};
            // ===== PASTE END =====
        }
    }

    /**
     * The shot table: hood angle and flywheel speed for each distance to the hive. aim/ShotTable
     * reads it, and only when Shooter.SHOT_TABLE_ENABLED is true.
     *
     * NOT MEASURED ON OUR ROBOT: these come from 33950's computer simulation of THEIR shooter.
     * The three lists line up: entry 0 of each is one row, entry 1 the next, and so on. Keep them the
     * same length, with the distances going up.
     */
    public static final class ShotData {
        private ShotData() { }

        /** Turret centre to the cell's aim point, inches. */
        public static double[] DISTANCE_IN = {36, 40, 44, 48, 52, 56, 60, 64, 68, 72};
        /** Hood angle at each distance, degrees back from vertical. */
        public static double[] HOOD_DEG = {15, 15, 17, 18, 19, 21, 23, 24, 25, 25};
        /** Flywheel speed at each distance, rpm, before RPM_SCALE. */
        public static double[] RPM = {3180, 3180, 3190, 3220, 3250, 3270, 3280, 3320, 3330, 3350};

        /** Multiplies every speed in the table. This is the first number to change after real shots. */
        public static double RPM_SCALE = 1.0;
        /** The distance used when we do not know where the robot is, inches. */
        public static double DEFAULT_DISTANCE_IN = 52.0;
    }

    /** When the shooter decides something is broken. Loosen these only after checking the wiring. */
    public static final class ShooterSafety {
        private ShooterSafety() { }

        /** The motors are only judged while they get at least this power. */
        public static double ENCODER_CHECK_POWER = 0.3;
        /** Slower than this while pushed hard looks like a dead encoder, rpm. */
        public static double ENCODER_DEAD_RPM = 50.0;
        /** It must look dead for this long before we call it a fault, seconds. */
        public static double ENCODER_DEAD_S = 0.5;
        /**
         * How long the two motors may fight before shooter2 is cut, seconds. Keep it shorter than
         * ENCODER_DEAD_S, so the wheel is free again before that check trips.
         */
        public static double FIGHT_S = 0.25;
    }

    /** Speeds used by the Hardware Check and Turret Setup OpModes. */
    public static final class Testing {
        private Testing() { }

        /** Hardware Check: motor power, 0 to 1. */
        public static double MOTOR_POWER = 0.3;
        /** Turret Setup: how far one d-pad press turns the turret, degrees. */
        public static double TURRET_STEP_DEG = 5.0;
        /** Turret Setup: turning speed, degrees per second. Slow, so there is time to press STOP. */
        public static double TURRET_SPEED_DEG_PER_S = 20.0;
    }

    /** The run recorder, see logging/RobotLogger. Watch at http://192.168.43.1:8080/badwolf/log.html */
    public static final class Logging {
        private Logging() { }

        public static boolean ENABLED = true;
        /** Time between rows, seconds: 0.05 is 20 rows a second. */
        public static double ROW_EVERY_S = 0.05;
        /** Only this many runs stay on the Control Hub. Older ones are deleted. */
        public static int KEEP_RUNS = 50;
    }
}
