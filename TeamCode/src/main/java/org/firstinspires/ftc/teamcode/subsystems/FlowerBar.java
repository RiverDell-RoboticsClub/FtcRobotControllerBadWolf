package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConstants;

/**
 * The flower bar: one servo with two positions, stowed and down. It starts stowed.
 * Call update(dt) every loop or it does not move.
 */
public final class FlowerBar {

    private final ProfiledServo servo;
    private boolean down;

    public FlowerBar(Servo flowerServo) {
        servo = new ProfiledServo(
                () -> RobotConstants.FlowerBar.MAX_SPEED,
                () -> RobotConstants.FlowerBar.MAX_ACCEL,
                flowerServo);
        setDown(false);
    }

    /** Switch between stowed and down. */
    public void toggle() {
        setDown(!down);
    }

    /** true = down, false = stowed. */
    public void setDown(boolean goDown) {
        down = goDown;
        servo.setPosition(down ? RobotConstants.FlowerBar.DOWN : RobotConstants.FlowerBar.STOWED);
    }

    /** True once the bar has been told to go down, even if it is still moving. */
    public boolean isDown() {
        return down;
    }

    /** Call every loop. dt is the loop time in seconds. */
    public void update(double dt) {
        servo.update(dt);
    }

    /** Go all the way now. Use it when no more loops are coming. */
    public void finishMove() {
        servo.finishMove();
    }
}
