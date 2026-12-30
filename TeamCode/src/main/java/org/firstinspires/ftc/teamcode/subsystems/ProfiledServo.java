package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.Servo;

import java.util.function.DoubleSupplier;

/**
 * A servo that moves smoothly instead of slamming to its new position.
 * Call setPosition() to choose where to go, and update(dt) every loop to keep it moving.
 * Positions are servo units, 0 to 1.
 *
 * Ported from team 33950 (BioHORS).
 */
public final class ProfiledServo {

    private final DoubleSupplier maxSpeed;
    private final DoubleSupplier maxAccel;
    private final Servo servo;
    private final MotionProfile profile = new MotionProfile();

    // NaN means "nothing yet".
    private double goal = Double.NaN;
    private double lastSent = Double.NaN;

    /** maxSpeed is servo units per second, maxAccel is servo units per second squared. */
    public ProfiledServo(DoubleSupplier maxSpeed, DoubleSupplier maxAccel, Servo servo) {
        this.maxSpeed = maxSpeed;
        this.maxAccel = maxAccel;
        this.servo = servo;
    }

    /** Choose where to go. update() does the moving. */
    public void setPosition(double position) {
        boolean firstMove = Double.isNaN(goal);
        goal = position;
        // A servo cannot tell us where it is, so the first move has no known start to be
        // smooth from. Send it all at once.
        if (firstMove) finishMove();
    }

    /** Call every loop. dt is the loop time in seconds. */
    public void update(double dt) {
        if (Double.isNaN(goal)) return;
        profile.step(goal, dt, maxSpeed.getAsDouble(), maxAccel.getAsDouble());
        send();
    }

    /** Send the servo all the way now. Use it when no more loops are coming. */
    public void finishMove() {
        if (Double.isNaN(goal)) return;
        profile.jumpTo(goal);
        send();
    }

    /** Where the servo is going. NaN before the first setPosition(). */
    public double goal() {
        return goal;
    }

    private void send() {
        double position = profile.position();
        if (position == lastSent) return;   // each write takes loop time, so skip repeats
        servo.setPosition(position);
        lastSent = position;
    }
}
