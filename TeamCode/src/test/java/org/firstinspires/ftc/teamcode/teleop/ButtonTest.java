package org.firstinspires.ftc.teamcode.teleop;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ButtonTest {

    @Test
    public void holdingTheButtonIsOnePress() {
        Button button = new Button(false);
        assertTrue(button.pressed(true));
        assertFalse(button.pressed(true));
        assertFalse(button.pressed(true));
    }

    @Test
    public void lettingGoIsNotAPressButPressingAgainIs() {
        Button button = new Button(false);
        button.pressed(true);
        assertFalse(button.pressed(false));
        assertTrue(button.pressed(true));
    }

    @Test
    public void buttonHeldFromTheStartMustBeLetGoFirst() {
        Button button = new Button(true);
        assertFalse(button.pressed(true));
        assertFalse(button.pressed(false));
        assertTrue(button.pressed(true));
    }
}
