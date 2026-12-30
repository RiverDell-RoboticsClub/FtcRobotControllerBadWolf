package org.firstinspires.ftc.teamcode.teleop;

/**
 * Turns "the button is down" into "the button was just pressed".
 *
 * The loop runs many times while a button is held. pressed() is true only in the first of those
 * loops, so one press does one thing. Call it exactly once per loop for each button.
 */
public final class Button {
    private boolean wasDown;

    /** Give it the button's real state, so a button that is already held does not count as a press. */
    public Button(boolean initial) {
        wasDown = initial;
    }

    /** True only in the loop where the button goes from up to down. */
    public boolean pressed(boolean now) {
        boolean justPressed = now && !wasDown;
        wasDown = now;
        return justPressed;
    }
}
