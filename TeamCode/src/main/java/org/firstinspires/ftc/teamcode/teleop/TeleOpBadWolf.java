package org.firstinspires.ftc.teamcode.teleop;

import com.pedropathing.localization.Localizer;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.aim.ChassisAim;
import org.firstinspires.ftc.teamcode.aim.FieldTargets;
import org.firstinspires.ftc.teamcode.aim.PoseSanity;
import org.firstinspires.ftc.teamcode.aim.ShotTable;
import org.firstinspires.ftc.teamcode.aim.VelocityFilter;
import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.logging.RobotLogger;
import org.firstinspires.ftc.teamcode.panels.PanelsSync;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.robot.Robot;
import org.firstinspires.ftc.teamcode.statemachine.RobotStateMachine;
import org.firstinspires.ftc.teamcode.statemachine.TurretStateMachine;

/**
 * The match TeleOp. It reads the gamepads, tells the two state machines what the drivers want, and
 * shows what the robot is doing. The buttons do the same jobs as on team 33950 (BioHORS).
 *
 * INIT (gamepad 1)
 *   Dpad left / right ...... we are RED / BLUE
 *
 * GAMEPAD 1 ONLY
 *   Left stick ............. drive
 *   Right stick X .......... turn
 *   Left trigger ........... outtake (in MANUAL: turn the whole robot to face the hive)
 *
 * EITHER GAMEPAD
 *   Right trigger .......... intake
 *   Y ...................... shoot: spin up, open the gate, feed. Y again cancels
 *   B ...................... open / close the gate, nothing else
 *   X hold ................. reset: push the robot into the reset corner first
 *   X double tap ........... MANUAL on / off: turret locked straight ahead
 *   Left / right bumper .... nudge the turret's aim left / right
 *   Dpad left / right ...... shooting speed down / up
 *   Dpad down .............. shooter off / on
 *   Dpad up ................ flower bar down / up
 *
 * GAMEPAD 2 ONLY
 *   Right stick Y .......... move the hood (only while the shot table is off)
 *
 * With the Pinpoint missing or not ready the robot still drives and shoots, but the turret holds
 * its last aim. Use the bumpers, or lock the turret with MANUAL and aim by driving.
 */
@TeleOp(name = "TeleOpBadWolf")
public class TeleOpBadWolf extends OpMode {

    // The robot and its state machines
    private Robot robot;
    private RobotStateMachine robotStates;
    private TurretStateMachine turretStates;
    private final RobotStateMachine.Inputs inputs = new RobotStateMachine.Inputs();
    private RobotLogger log;

    // Where we are on the field
    private Localizer localizer;   // null when the Pinpoint is missing
    private PoseSanity poseSanity;
    private VelocityFilter velocityFilter;
    private Pose pose;             // null when we do not know where we are
    private double[] velocity = {0, 0};
    private Alliance alliance = Alliance.RED;

    // Time, seconds since PLAY
    private final ElapsedTime sincePlay = new ElapsedTime();
    private double lastLoopS;

    // What the drivers have switched or trimmed
    private boolean shooterOff = false;
    private boolean gateOpen = false;
    private double rpmTrim = 0;

    // Buttons where one press does one thing
    private Button xButton, yButton, bButton, leftBumper, rightBumper;
    private Button dpadUp, dpadDown, dpadLeft, dpadRight;

    // X does two jobs, so we remember when it was pressed
    private double xPressedS = Double.NEGATIVE_INFINITY;
    private boolean xCanReset = false;

    // ----- OpMode stages -----

    @Override
    public void init() {
        robot = new Robot(hardwareMap);
        robotStates = new RobotStateMachine(robot);
        turretStates = new TurretStateMachine(robot.turret);
        poseSanity = new PoseSanity(RobotConstants.Drive.MAX_SPEED_IN_PER_S);
        velocityFilter = new VelocityFilter(
                RobotConstants.Turret.VELOCITY_FILTER_ALPHA, RobotConstants.Drive.MAX_SPEED_IN_PER_S);
        createLocalizer();
        log = new RobotLogger("TeleOpBadWolf", hardwareMap);
    }

    @Override
    public void init_loop() {
        chooseAlliance();
        if (localizer != null) localizer.update();
        telemetry.addData("Alliance", "%s (dpad left RED, dpad right BLUE)", alliance);
        telemetry.addData("Pinpoint", robot.pinpointStatus());
        telemetry.addLine("Start in the reset corner, or hold X there after PLAY");
    }

    @Override
    public void start() {
        createButtons();
        sincePlay.reset();
        lastLoopS = 0;
    }

    @Override
    public void loop() {
        double nowS = sincePlay.seconds();
        double dt = nowS - lastLoopS;
        lastLoopS = nowS;

        turretStates.update(pose, velocity[0], velocity[1], alliance, nowS);

        updatePose(nowS);
        handleXButton(nowS);
        handleOtherButtons();

        turretStates.update(pose, velocity[0], velocity[1], alliance, nowS);
        updateDrive();
        updateHood(dt);
        updateRobotStates(nowS);
        robot.update(dt);   // last, so the motors and servos get this loop's targets

        showTelemetry();
        logEverything(nowS);
    }

    @Override
    public void stop() {
        if (robot != null) robot.stop();
        if (log != null) log.close();
    }

    // ----- Setup -----

    /** A missing Pinpoint must not stop the match, so we carry on without a position. */
    private void createLocalizer() {
        try {
            localizer = Constants.createLocalizer(hardwareMap);
            localizer.setPose(FieldTargets.resetPose(alliance));
        } catch (RuntimeException e) {
            localizer = null;
        }
    }

    private void chooseAlliance() {
        Alliance picked = alliance;
        if (gamepad1.dpad_left) picked = Alliance.RED;
        if (gamepad1.dpad_right) picked = Alliance.BLUE;
        if (picked == alliance) return;

        alliance = picked;
        if (localizer != null) localizer.setPose(FieldTargets.resetPose(alliance));
    }

    /** Made at PLAY from the buttons' real state, so one held since INIT is not a press. */
    private void createButtons() {
        xButton = new Button(gamepad1.x || gamepad2.x);
        yButton = new Button(gamepad1.y || gamepad2.y);
        bButton = new Button(gamepad1.b || gamepad2.b);
        leftBumper = new Button(gamepad1.left_bumper || gamepad2.left_bumper);
        rightBumper = new Button(gamepad1.right_bumper || gamepad2.right_bumper);
        dpadUp = new Button(gamepad1.dpad_up || gamepad2.dpad_up);
        dpadDown = new Button(gamepad1.dpad_down || gamepad2.dpad_down);
        dpadLeft = new Button(gamepad1.dpad_left || gamepad2.dpad_left);
        dpadRight = new Button(gamepad1.dpad_right || gamepad2.dpad_right);
    }

    // ----- Position -----

    /** Reads the Pinpoint. Leaves pose null when there is no position we can use. */
    private void updatePose(double nowS) {
        pose = null;
        if (localizer != null) {
            localizer.update();
            if (robot.pinpointReady() && isFinite(localizer.pose())) pose = localizer.pose();
        }

        if (pose == null) {
            velocityFilter.reset();
            velocity = new double[] {0, 0};
            return;
        }

        // An impossible jump is only shown on the screen. The turret keeps aiming.
        poseSanity.check(pose.x(), pose.y(), nowS);
        Velocity raw = localizer.velocity();
        velocity = velocityFilter.update(raw.vx, raw.vy);
    }

    private static boolean isFinite(Pose p) {
        return Double.isFinite(p.x()) && Double.isFinite(p.y()) && Double.isFinite(p.heading());
    }

    // ----- Buttons -----

    /** Double tap = MANUAL on / off. Hold = reset the position. */
    private void handleXButton(double nowS) {
        boolean xDown = gamepad1.x || gamepad2.x;

        if (xButton.pressed(xDown)) {
            boolean doubleTap = nowS - xPressedS <= RobotConstants.Field.DOUBLE_TAP_S;
            if (doubleTap) turretStates.toggleManual();
            xCanReset = !doubleTap;   // holding the second tap must not also reset
            // Forget a finished pair, so a third quick tap starts a new one.
            xPressedS = doubleTap ? Double.NEGATIVE_INFINITY : nowS;
        }

        if (!xDown) xCanReset = false;
        if (xCanReset && nowS - xPressedS >= RobotConstants.Field.RESET_HOLD_S) {
            xCanReset = false;        // one reset per hold
            resetPosition(nowS);
        }
    }

    /** The robot is in the reset corner: tell the Pinpoint so, and centre the turret. */
    private void resetPosition(double nowS) {
        if (localizer != null) localizer.setPose(FieldTargets.resetPose(alliance));
        if (pose != null) pose = FieldTargets.resetPose(alliance);
        poseSanity.reset();
        velocityFilter.reset();
        turretStates.startReset(nowS);
    }

    private void handleOtherButtons() {
        if (leftBumper.pressed(gamepad1.left_bumper || gamepad2.left_bumper)) turretStates.nudge(+1);
        if (rightBumper.pressed(gamepad1.right_bumper || gamepad2.right_bumper)) turretStates.nudge(-1);

        if (dpadLeft.pressed(gamepad1.dpad_left || gamepad2.dpad_left)) rpmTrim -= RobotConstants.Shooter.RPM_TRIM_STEP;
        if (dpadRight.pressed(gamepad1.dpad_right || gamepad2.dpad_right)) rpmTrim += RobotConstants.Shooter.RPM_TRIM_STEP;

        if (dpadUp.pressed(gamepad1.dpad_up || gamepad2.dpad_up)) robot.flowerBar.toggle();
        if (bButton.pressed(gamepad1.b || gamepad2.b)) gateOpen = !gateOpen;

        if (dpadDown.pressed(gamepad1.dpad_down || gamepad2.dpad_down)) {
            shooterOff = !shooterOff;
            if (shooterOff) robotStates.sequence().cancel();
        }

        inputs.shootPressed = yButton.pressed(gamepad1.y || gamepad2.y);
        if (inputs.shootPressed) shooterOff = false;   // shooting turns the shooter back on
    }

    // ----- Mechanisms -----

    private void updateDrive() {
        // Go slower with the flower bar down, so it does not hit something hard.
        double speedLimit = robot.flowerBar.isDown() ? RobotConstants.Drive.FLOWER_BAR_DOWN_SPEED : 1.0;

        // Cube the stick inputs (see cube() below) so small stick movements near the
        // center give much finer control, while full stick still gives full power.
        // The auto-aim branch below replaces turn with a computed command, which
        // must NOT be cubed, so only the raw stick value is cubed here.
        double turn = cube(gamepad1.right_stick_x);
        // Only aim the robot by itself when we trust the position.
        boolean positionOk = pose != null && poseSanity.fault().isEmpty();
        if (turretStates.manual() && leftTriggerHeld() && positionOk) {
            double[] hive = FieldTargets.cellAimPoint(alliance, turretStates.cell());
            // drive() multiplies by speedLimit. Dividing here keeps the aim turn at its own power.
            turn = ChassisAim.turnCommand(pose, hive[0], hive[1]) / speedLimit;
        }

        // Pushing a stick forward reads negative, so forward is flipped.
        // Cubing happens here in TeleOp, not inside Drivetrain.drive(), because
        // autonomous also calls drive() and its computed values must stay linear.
        robot.drive.drive(cube(-gamepad1.left_stick_y), cube(gamepad1.left_stick_x), turn, speedLimit);
    }

    /**
     * Cubic input shaping for the drive sticks.
     *
     * Cubing keeps the sign (negative cubed is still negative) and keeps full
     * stick at full power (1 cubed is 1), but softens the middle a lot:
     * stick 0.25 gives 0.016 power, 0.50 gives 0.125, 0.75 gives 0.42.
     * That makes a fast robot much easier to control precisely.
     */
    private static double cube(double value) {
        return value * value * value;
    }

    private void updateHood(double dt) {
        if (RobotConstants.Shooter.SHOT_TABLE_ENABLED) {
            robot.hood.setAngleDeg(ShotTable.hoodDegAt(shotDistanceIn()));
            return;
        }
        // Pulling the stick back raises the servo position, the same as our old code.
        double stick = gamepad2.right_stick_y;
        if (Math.abs(stick) > RobotConstants.Controls.HOOD_STICK_DEADBAND) {
            robot.hood.nudge(stick * RobotConstants.Hood.TRIM_PER_S * dt);
        }
    }

    private void updateRobotStates(double nowS) {
        inputs.intake = gamepad1.right_trigger > RobotConstants.Controls.TRIGGER_HELD
                || gamepad2.right_trigger > RobotConstants.Controls.TRIGGER_HELD;
        // In MANUAL the left trigger aims the robot instead.
        inputs.outtake = leftTriggerHeld() && !turretStates.manual();
        inputs.gateOpen = gateOpen;
        inputs.shooterOff = shooterOff;
        inputs.shootRpm = shootRpm();
        inputs.nowS = nowS;
        robotStates.update(inputs);
    }

    private boolean leftTriggerHeld() {
        return gamepad1.left_trigger > RobotConstants.Controls.TRIGGER_HELD;
    }

    private double shootRpm() {
        double rpm = RobotConstants.Shooter.SHOOT_RPM;
        if (RobotConstants.Shooter.SHOT_TABLE_ENABLED) rpm = ShotTable.rpmAt(shotDistanceIn());
        return rpm + rpmTrim;
    }

    /** Distance for the shot table. NaN means "use the table's default", which MANUAL always does. */
    private double shotDistanceIn() {
        return turretStates.manual() ? Double.NaN : turretStates.distanceIn();
    }

    // ----- Driver Station screen -----

    private void showTelemetry() {
        telemetry.addLine(isReady() ? "*** READY ***" : "not ready");
        if (turretStates.manual()) telemetry.addLine("MANUAL: turret locked, left trigger aims the robot");
        showFaults();

        telemetry.addData("Robot", "%s, shoot phase %s", robotStates.state(), robotStates.sequence().phase());
        telemetry.addData("Shooter", "%.0f of %.0f rpm%s", robot.shooter.getCurrentRpm(),
                robot.shooter.getTargetRpm(), shooterOff ? " (OFF)" : "");
        telemetry.addData("Shooting speed", "%.0f rpm", shootRpm());
        telemetry.addData("Gate", robot.gate.isOpen() ? "OPEN" : "closed");
        telemetry.addData("Turret", "%s, %.0f deg, %s", turretStates.state(),
                robot.turret.estimatedAngleDeg(), aimInWords());
        telemetry.addData("Hood", "%.2f", robot.hood.position());
        if (pose != null) {
            telemetry.addData("Position", "x %.1f, y %.1f, heading %.0f deg",
                    pose.x(), pose.y(), Math.toDegrees(pose.heading()));
            telemetry.addData("Distance to hive", "%.0f in", turretStates.distanceIn());
        }
        for (String change : PanelsSync.unsavedChanges()) telemetry.addLine("NOT SAVED: " + change);
    }

    // ----- Log -----

    /** One row for the log file and the live page. See logging/RobotLogger. */
    private void logEverything(double nowS) {
        if (!log.due(nowS)) return;
        log.add("alliance", alliance);
        log.add("robot_state", robotStates.state());
        log.add("shoot_phase", robotStates.sequence().phase());
        log.add("ready", isReady());
        log.add("shooter_off", shooterOff);
        log.add("shoot_rpm_setting", shootRpm());
        log.add("turret_state", turretStates.state());
        log.add("manual", turretStates.manual());
        log.add("turret_nudge_deg", turretStates.nudgeDeg());
        log.add("hive_cell", turretStates.cell());
        log.add("hive_distance_in", turretStates.distanceIn());
        log.add("position_known", pose != null);
        log.add("x_in", pose == null ? Double.NaN : pose.x());
        log.add("y_in", pose == null ? Double.NaN : pose.y());
        log.add("heading_deg", pose == null ? Double.NaN : Math.toDegrees(pose.heading()));
        log.add("speed_x_in_per_s", velocity[0]);
        log.add("speed_y_in_per_s", velocity[1]);
        log.add("position_fault", poseSanity.fault());
        log.addRobot(robot);
        log.addGamepad("gamepad1", gamepad1);
        log.addGamepad("gamepad2", gamepad2);
        log.writeRow();
    }

    private String aimInWords() {
        if (!robot.turret.isReachable()) return "OUT OF REACH, turn the robot";
        return robot.turret.isOnTarget() ? "on target" : "still turning";
    }

    private void showFaults() {
        if (robot.shooter.encoderFault()) {
            telemetry.addLine("FAULT: shooter encoder not reading, Y will not shoot. Check its cable");
        }
        if (robot.shooter.secondMotorFault()) {
            telemetry.addLine("FAULT: shooter2 is switched off. Check both encoder cables and directions");
        }
        if (pose == null) {
            telemetry.addLine("FAULT: no position. Pinpoint: " + robot.pinpointStatus());
        }
        if (!poseSanity.fault().isEmpty()) {
            telemetry.addLine("FAULT: hold X in the reset corner. Position: " + poseSanity.fault());
        }
    }

    /** Shooting, up to speed and aimed. Only information: Y shoots without waiting for the aim. */
    private boolean isReady() {
        boolean upToSpeed = robotStates.sequence().running()
                && (robot.shooter.isAtTarget() || robotStates.sequence().startedAtSpeed());
        boolean tracking = turretStates.state() == TurretStateMachine.State.TRACKING
                && robot.turret.isReachable() && poseSanity.fault().isEmpty();
        return upToSpeed && robot.turret.isOnTarget() && (turretStates.manual() || tracking);
    }
}
