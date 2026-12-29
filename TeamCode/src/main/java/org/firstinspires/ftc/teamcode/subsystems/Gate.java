package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The gate: one servo that holds pollen back until we want to shoot.
 *
 * Call open() or close(). It starts closed so pollen cannot reach the shooter by accident.
 * The two positions are in RobotConstants.Gate.
 */
public final class Gate {

    private final Servo servo;
    private boolean open = false;
    private double position;

    public Gate(Servo servo) {
        this.servo = servo;
        position = RobotConstants.Gate.CLOSED;
        servo.setPosition(position);
    }

    public void open() {
        open = true;
        moveTo(RobotConstants.Gate.OPEN);
    }

    public void close() {
        open = false;
        moveTo(RobotConstants.Gate.CLOSED);
    }

    /** What the gate was last told to do. The servo cannot tell us where it really is. */
    public boolean isOpen() {
        return open;
    }

    private void moveTo(double newPosition) {
        // Every message to the hub takes time, so only send a position that changed.
        if (newPosition != position) {
            position = newPosition;
            servo.setPosition(position);
        }
    }
}
