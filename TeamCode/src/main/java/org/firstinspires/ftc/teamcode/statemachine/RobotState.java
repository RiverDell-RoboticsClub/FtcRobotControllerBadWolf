package org.firstinspires.ftc.teamcode.statemachine;

/** What the robot is doing. RobotStateMachine picks exactly one of these every loop. */
public enum RobotState {
    /** Nothing is feeding. The shooter turns slowly at its idle speed. */
    IDLE,
    /** Collecting pollen. */
    INTAKING,
    /** Pushing pollen back out. */
    OUTTAKING,
    /** Y was pressed: the shooter is getting up to speed. */
    SPINNING_UP,
    /** The gate is open and pollen is being fed into the shooter. */
    SHOOTING
}
