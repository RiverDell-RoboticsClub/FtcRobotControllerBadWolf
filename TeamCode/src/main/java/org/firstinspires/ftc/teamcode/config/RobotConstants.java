package org.firstinspires.ftc.teamcode.config;

import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

/**
 * Every name and number that describes the robot, in one file. Change the robot, change it here.
 *
 * Labels used in the comments:
 *   CHECK    a starting guess: confirm it on the robot before a match
 *   33950    copied from team 33950 (BioHORS); it was right for THEIR robot
 *   BAD WOLF came from our own older code
 *
 * The flywheel gains are in config/ShooterGains.java. Pedro Pathing's setup is in pedro/Constants.java.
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

    /** Mecanum drive. */
    public static final class Drive {
        private Drive() { }

        // BAD WOLF. CHECK with the Pedro Mecanum Tuner.
        public static final DcMotorSimple.Direction FRONT_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
        public static final DcMotorSimple.Direction BACK_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
        public static final DcMotorSimple.Direction FRONT_RIGHT_DIRECTION = DcMotorSimple.Direction.FORWARD;
        public static final DcMotorSimple.Direction BACK_RIGHT_DIRECTION = DcMotorSimple.Direction.FORWARD;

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

    /** Intake motor and transfer motor. Positive power moves pollen toward the shooter. */
    public static final class Feed {
        private Feed() { }

        // CHECK both: right trigger must pull pollen IN.
        public static final DcMotorSimple.Direction INTAKE_DIRECTION = DcMotorSimple.Direction.FORWARD;
        public static final DcMotorSimple.Direction TRANSFER_DIRECTION = DcMotorSimple.Direction.FORWARD;

        public static double INTAKE_POWER = 1.0;
        public static double OUTTAKE_POWER = 1.0;
        /** Transfer power while collecting against the closed gate. */
        public static double TRANSFER_INTAKE_POWER = 1.0;
        /** Powers while the Y shoot sequence feeds the shooter: everything at full power. */
        public static double INTAKE_SHOOT_POWER = 1.0;
        public static double TRANSFER_SHOOT_POWER = 1.0;
    }

    /** The one gate in front of the shooter. */
    public static final class Gate {
        private Gate() { }

        public static double OPEN = 0.0;     // BAD WOLF. CHECK
        public static double CLOSED = 1.0;   // BAD WOLF. CHECK
    }

    /** The turret: two REV servos geared to it together. */
    public static final class Turret {
        private Turret() { }

        // Gears: each servo's 40T turns a 15T on a shared axle; a 21T on that axle turns the 45T turret.
        public static final double SERVO_GEAR_TEETH = 40.0;
        public static final double AXLE_INPUT_TEETH = 15.0;
        public static final double AXLE_OUTPUT_TEETH = 21.0;
        public static final double TURRET_GEAR_TEETH = 45.0;
        /** Turret degrees per servo degree: (40/15) x (21/45) = 1.2444. */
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
        public static final Servo.Direction LEFT_DIRECTION = Servo.Direction.FORWARD;
        public static final Servo.Direction RIGHT_DIRECTION = Servo.Direction.FORWARD;

        /** Servo position with the turret pointing straight ahead. */
        public static double CENTRE_POS = 0.5;
        /**
         * Limits either side of straight ahead, degrees. The gears can go all the way round, but
         * 270 servo degrees x 1.2444 is 336 turret degrees, so the servos reach about 168 each way.
         * The turret stops at whichever limit comes first.
         */
        public static double MIN_DEG = -180.0;
        public static double MAX_DEG = 180.0;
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
        public static double IDLE_RPM = 100.0;
        /** Shooting speed, rpm (33950). The shot table replaces it when that is on. */
        public static double SHOOT_RPM = 3120.0;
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
         * true: hood angle and shooting speed follow the distance to the hive (aim/ShotTable).
         * Leave false until Hood.POS_AT_STEEP and POS_AT_FLAT are measured on this robot, because
         * a wrong number drives the hood into its end stop.
         */
        public static boolean SHOT_TABLE_ENABLED = false;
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

    /** The flower bar: one servo now. */
    public static final class FlowerBar {
        private FlowerBar() { }

        public static double STOWED = 0.0;   // BAD WOLF. CHECK which end is up
        public static double DOWN = 1.0;     // BAD WOLF. CHECK
        /** Motion profile, servo units per second and per second squared (33950). */
        public static double MAX_SPEED = 2.5;
        public static double MAX_ACCEL = 15.0;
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
    }
}
