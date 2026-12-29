package org.firstinspires.ftc.teamcode.aim;

/** Which alliance we are on. The drivers pick it during INIT, and it decides which hive we aim at. */
public enum Alliance {
    RED,
    BLUE;

    public Alliance other() {
        return this == RED ? BLUE : RED;
    }
}
