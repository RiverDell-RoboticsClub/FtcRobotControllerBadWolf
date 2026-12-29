package org.firstinspires.ftc.teamcode.statemachine;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.Robot;
import org.firstinspires.ftc.teamcode.subsystems.Gate;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.ShooterController;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;

/**
 * Decides what the intake, transfer, gate and shooter do. Start reading the robot code here.
 *
 * <pre>
 *   Hold a trigger:
 *     IDLE -- intake held ---> INTAKING  -- let go --> IDLE
 *     IDLE -- outtake held --> OUTTAKING -- let go --> IDLE
 *
 *   Press Y:
 *     IDLE or INTAKING --> SPINNING_UP -- at speed, or waited too long --> SHOOTING -- time is up --> IDLE
 *
 *   Y again, outtake, or a broken shooter encoder cancels SPINNING_UP and SHOOTING.
 * </pre>
 *
 * Every loop: fill in an Inputs, call update(inputs), then call robot.update(dt), which moves the
 * shooter and servos to the targets set here.
 */
public final class RobotStateMachine {

    /** What the driver (or an auto) wants this loop. */
    public static final class Inputs {
        /** True while intake is held. */
        public boolean intake;
        /** True while outtake is held. */
        public boolean outtake;
        /** True only in the loop where Y is first pressed. */
        public boolean shootPressed;
        /** True to open the gate by hand (B's toggle). */
        public boolean gateOpen;
        /** True to stop the shooter motors. Y still shoots. */
        public boolean shooterOff;
        /** Shooting speed, rpm. */
        public double shootRpm;
        /** The time now, seconds. */
        public double nowS;
    }

    private final Intake intake;
    private final Transfer transfer;
    private final Gate gate;
    private final ShooterController shooter;

    private final ShootSequence sequence = new ShootSequence();
    private RobotState state = RobotState.IDLE;

    /**
     * True once an earlier loop gave the shooter its SHOOTING speed. Before that, "at target" only
     * means "at the slow idle speed", and we must not shoot at that.
     */
    private boolean shootSpeedWasSet = false;

    public RobotStateMachine(Robot robot) {
        this(robot.intake, robot.transfer, robot.gate, robot.shooter);
    }

    /** Takes only the parts it uses, so the tests can run without a real robot. */
    RobotStateMachine(Intake intake, Transfer transfer, Gate gate, ShooterController shooter) {
        this.intake = intake;
        this.transfer = transfer;
        this.gate = gate;
        this.shooter = shooter;
    }

    /** Call once per loop, BEFORE robot.update(dt). */
    public void update(Inputs in) {
        // 1. Start or cancel the shoot sequence.
        if (in.shootPressed) {
            sequence.press(in.nowS);   // starts it, or cancels it if it is running
        }
        if (in.outtake || shooter.encoderFault()) {
            sequence.cancel();         // with a broken encoder we cannot know the shooter's speed
        }

        // 2. Move the sequence along, using the speed measured in the last robot.update().
        boolean shooterReady = shootSpeedWasSet && shooter.isAtTarget();
        sequence.update(shooterReady, in.nowS);

        // 3. Pick the state.
        state = nextState(sequence.phase(), in.intake, in.outtake);

        // 4. Do what the state says.
        runState(in);

        // 5. Set the shooter's speed.
        setShooterSpeed(in);
    }

    /** Picks the state: the shoot sequence comes first, then outtake, then intake. */
    public static RobotState nextState(ShootSequence.Phase phase, boolean intake, boolean outtake) {
        if (phase == ShootSequence.Phase.SHOOT) return RobotState.SHOOTING;
        if (phase == ShootSequence.Phase.SPIN_UP) return RobotState.SPINNING_UP;
        if (outtake) return RobotState.OUTTAKING;
        if (intake) return RobotState.INTAKING;
        return RobotState.IDLE;
    }

    private void runState(Inputs in) {
        switch (state) {
            case IDLE:
                stopFeeding();
                break;
            case INTAKING:
                collect();
                break;
            case OUTTAKING:
                intake.outtake();
                transfer.outtake();
                break;
            case SPINNING_UP:
                // The driver may keep collecting while the shooter speeds up.
                if (in.intake) collect();
                else stopFeeding();
                break;
            case SHOOTING:
                intake.feedShooter();
                transfer.feedShooter();
                break;
        }

        // Only SHOOTING opens the gate by itself. B can hold it open in any state.
        if (state == RobotState.SHOOTING || in.gateOpen) gate.open();
        else gate.close();
    }

    private void collect() {
        intake.intake();
        transfer.intake();
    }

    private void stopFeeding() {
        intake.stop();
        transfer.stop();
    }

    private void setShooterSpeed(Inputs in) {
        boolean shooting = sequence.running();
        if (shooting) {
            // Each shot slows the flywheel, so the boost adds speed for the later pollen.
            shooter.setTargetRpm(in.shootRpm + sequence.boostRpm(in.nowS));
        } else {
            shooter.setTargetRpm(Math.min(RobotConstants.Shooter.IDLE_RPM, in.shootRpm));
        }
        shooter.setShooterOn(shooting || !in.shooterOff);
        shootSpeedWasSet = shooting;
    }

    /** Stops everything here. The shooter's power reaches zero in robot.update() or robot.stop(). */
    public void stop() {
        sequence.cancel();
        shootSpeedWasSet = false;
        state = RobotState.IDLE;
        gate.close();
        stopFeeding();
        shooter.setShooterOn(false);
    }

    public RobotState state() {
        return state;
    }

    public ShootSequence sequence() {
        return sequence;
    }
}
