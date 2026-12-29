package org.firstinspires.ftc.teamcode.tests;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;

/**
 * Checks the two turret servos one at a time. Run this BEFORE any OpMode that uses the turret.
 *
 * Both servos are geared to the same axle. If one has the wrong direction they push against each
 * other, get hot and can break. So this OpMode powers one servo while the other is limp (no signal),
 * and only allows both together after each one has been moved alone.
 *
 * Gamepad 1, after PLAY:
 *   X = left servo only, B = right servo only, Y = both
 *   A = slowly back to centre (use this position to mesh the gears)
 *   Dpad left / right = turn the turret 5 degrees left / right
 *
 * It does not use a Turret object, because that always drives both servos.
 */
@TeleOp(name = "Turret Setup", group = "Setup")
public class TurretSetup extends OpMode {

    private enum Selected { LEFT, RIGHT, BOTH }

    private static final double STEP_DEG = 5.0;
    /** Slow, so there is time to press STOP. */
    private static final double SLEW_DEG_PER_S = 20.0;
    /** Longest time step used, so one slow loop cannot make the turret jump. */
    private static final double MAX_DT_S = 0.05;

    private Servo left;
    private Servo right;
    private final ElapsedTime loopTimer = new ElapsedTime();

    private Selected selected = Selected.LEFT;
    private double targetDeg = 0.0;    // where the buttons asked to go
    private double commandDeg = 0.0;   // where the servos are told to be right now
    private boolean leftTested = false;
    private boolean rightTested = false;
    private String message = "";

    @Override
    public void init() {
        left = findServo(RobotConstants.Names.TURRET_LEFT, RobotConstants.Turret.LEFT_DIRECTION);
        right = findServo(RobotConstants.Names.TURRET_RIGHT, RobotConstants.Turret.RIGHT_DIRECTION);
    }

    @Override
    public void init_loop() {
        telemetry.addLine("Both servos are LIMP.");
        telemetry.addLine("1. Turn the turret by hand to point straight ahead.");
        telemetry.addLine("2. Keep hands and wires clear.");
        telemetry.addLine("3. Press PLAY. The LEFT servo powers on and jumps to its centre.");
        telemetry.addLine("Be ready to press STOP: it makes both servos limp.");
        telemetry.update();
    }

    @Override
    public void start() {
        gamepad1.resetEdgeDetection();   // forget buttons pressed during INIT
        loopTimer.reset();
        powerSelected(Selected.LEFT);
    }

    @Override
    public void loop() {
        double dt = Math.min(loopTimer.seconds(), MAX_DT_S);
        loopTimer.reset();

        readSelectButtons();
        readMoveButtons();
        moveSlowly(dt);
        recordTestedServo();
        showTelemetry();
    }

    @Override
    public void stop() {
        if (left != null) makeLimp(left);
        if (right != null) makeLimp(right);
    }

    // ---- Buttons ----

    private void readSelectButtons() {
        if (gamepad1.xWasPressed()) select(Selected.LEFT);
        if (gamepad1.bWasPressed()) select(Selected.RIGHT);
        if (gamepad1.yWasPressed()) select(Selected.BOTH);
    }

    private void select(Selected wanted) {
        if (wanted == selected) return;
        // Centre is the same servo position for either direction setting. Changing servos anywhere
        // else could make the turret jump if one direction is wrong.
        if (commandDeg != 0.0 || targetDeg != 0.0) {
            message = "NOT CHANGED: press A and wait for 0 degrees first.";
            return;
        }
        if (wanted == Selected.BOTH && !(leftTested && rightTested)) {
            message = "BOTH REFUSED: move each servo alone first (X, then B).";
            return;
        }
        powerSelected(wanted);
    }

    private void readMoveButtons() {
        if (gamepad1.dpadLeftWasPressed()) setTarget(targetDeg + STEP_DEG);
        if (gamepad1.dpadRightWasPressed()) setTarget(targetDeg - STEP_DEG);
        if (gamepad1.aWasPressed()) setTarget(0.0);
    }

    private void setTarget(double deg) {
        targetDeg = Math.max(Turret.minDeg(), Math.min(Turret.maxDeg(), deg));
        message = "";
    }

    // ---- Servos ----

    private Servo findServo(String name, Servo.Direction direction) {
        Servo servo = hardwareMap.get(Servo.class, name);
        if (!(servo instanceof PwmControl)) {
            throw new IllegalStateException(name + " cannot be made limp, so this test is not safe. "
                    + "Check its servo type in the Robot Configuration.");
        }
        servo.setDirection(direction);
        ((PwmControl) servo).setPwmRange(new PwmControl.PwmRange(
                RobotConstants.Turret.SERVO_PWM_LOW_US, RobotConstants.Turret.SERVO_PWM_HIGH_US));
        makeLimp(servo);
        return servo;
    }

    private void powerSelected(Selected wanted) {
        selected = wanted;
        message = "";
        // Limp first, so the two servos are never powered together by accident.
        if (!leftPowered()) makeLimp(left);
        if (!rightPowered()) makeLimp(right);
        sendPosition();
        if (leftPowered()) ((PwmControl) left).setPwmEnable();
        if (rightPowered()) ((PwmControl) right).setPwmEnable();
    }

    private void moveSlowly(double dt) {
        double maxStep = SLEW_DEG_PER_S * dt;
        double error = targetDeg - commandDeg;
        if (Math.abs(error) <= maxStep) {
            commandDeg = targetDeg;
        } else {
            commandDeg += Math.signum(error) * maxStep;
        }
        sendPosition();
    }

    /** Only writes to powered servos: writing a position could wake a limp one. */
    private void sendPosition() {
        double position = Turret.servoPositionFor(commandDeg);
        if (leftPowered()) left.setPosition(position);
        if (rightPowered()) right.setPosition(position);
    }

    private void makeLimp(Servo servo) {
        ((PwmControl) servo).setPwmDisable();
    }

    private boolean leftPowered() {
        return selected != Selected.RIGHT;
    }

    private boolean rightPowered() {
        return selected != Selected.LEFT;
    }

    /** A servo counts as tested once it has been told to move a full step while alone. */
    private void recordTestedServo() {
        if (Math.abs(commandDeg) < STEP_DEG) return;
        if (selected == Selected.LEFT) leftTested = true;
        if (selected == Selected.RIGHT) rightTested = true;
    }

    // ---- Screen ----

    private void showTelemetry() {
        telemetry.addLine("X left only | B right only | Y both | A centre | dpad left/right 5 deg");
        if (!message.isEmpty()) telemetry.addLine(message);

        telemetry.addData("Left servo", leftPowered() ? "POWERED" : "limp");
        telemetry.addData("Right servo", rightPowered() ? "POWERED" : "limp");
        telemetry.addData("Turret command (deg, + = left)", "%.1f  (limits %.0f to %.0f)",
                commandDeg, Turret.minDeg(), Turret.maxDeg());
        telemetry.addData("Servo position", "%.3f", Turret.servoPositionFor(commandDeg));
        telemetry.addData("Moved alone", "left %s, right %s",
                leftTested ? "yes" : "NO", rightTested ? "yes" : "NO");

        telemetry.addLine();
        showAdvice();
        telemetry.update();
    }

    private void showAdvice() {
        if (selected == Selected.BOTH) {
            telemetry.addLine("Buzzing, hot or not moving? Press STOP: the servos are fighting.");
            return;
        }
        String constant = selected == Selected.LEFT ? "LEFT_DIRECTION" : "RIGHT_DIRECTION";
        telemetry.addLine("Dpad left must turn the turret LEFT (seen from above).");
        telemetry.addLine("If it turns right: flip RobotConstants.Turret." + constant
                + ", reinstall, run this again.");
        telemetry.addLine("If it jumps when you change servo at centre: mesh the gears again.");
        if (leftTested && rightTested) {
            telemetry.addLine("Before Y (both): did BOTH servos turn it the SAME way for the same button?");
            telemetry.addLine("If not, do NOT press Y. Fix the direction first.");
        }
    }
}
