---
title: Bad Wolf Robot Code Guide
subtitle: What changed in the rebuild, and how all of the code works
author: FTC Team 6980, Bad Wolf
date: December 29, 2026
---

# Start here

This guide explains the whole robot program for the rebuilt robot, **with the real code next to every explanation**. You do not need to know the old code.

The blue name above each code block is the file it comes from. All paths start in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`. Blocks show the important parts of a file, so open the file to see the rest.

**What the robot does:** it collects pollen, holds it behind a gate, and shoots it into our hive. A turret keeps the shooter pointed at the hive while the robot drives.

**The idea behind the code:** every loop, the drivers' buttons go into two *state machines*. A state machine is a list of things the robot can be doing, plus rules for moving between them. The state machines tell the mechanisms what to do. This is the whole robot in one method:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
@Override
public void loop() {
    double nowS = sincePlay.seconds();
    double dt = nowS - lastLoopS;
    lastLoopS = nowS;

    updatePose(nowS);
    handleXButton(nowS);
    handleOtherButtons();

    turretStates.update(pose, velocity[0], velocity[1], alliance, nowS);
    updateDrive();
    updateHood(dt);
    updateRobotStates(nowS);
    robot.update(dt);   // last, so the motors and servos get this loop's targets

    showTelemetry();
}
```


You can read it like a list: find out where we are, read the buttons, aim the turret, drive, choose what the robot is doing, then move everything.

<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 250" width="100%" font-family="Helvetica, Arial, sans-serif" font-size="14">
<defs><marker id="a" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#445"/></marker></defs>
<g fill="#eef3fa" stroke="#456"><rect x="10" y="30" width="140" height="60" rx="6"/><rect x="10" y="150" width="140" height="60" rx="6"/><rect x="230" y="30" width="190" height="60" rx="6"/><rect x="230" y="150" width="190" height="60" rx="6"/><rect x="510" y="30" width="200" height="60" rx="6"/><rect x="510" y="150" width="200" height="60" rx="6"/></g>
<g text-anchor="middle" fill="#123"><text x="80" y="57" font-weight="bold">Gamepads</text><text x="80" y="76" font-size="12">what drivers want</text><text x="80" y="177" font-weight="bold">Pinpoint</text><text x="80" y="196" font-size="12">where we are</text><text x="325" y="57" font-weight="bold">RobotStateMachine</text><text x="325" y="76" font-size="12">idle, intake, shoot</text><text x="325" y="177" font-weight="bold">TurretStateMachine</text><text x="325" y="196" font-size="12">auto aim</text><text x="610" y="57" font-weight="bold">Intake, transfer,</text><text x="610" y="76" font-weight="bold">gate, shooter</text><text x="610" y="185" font-weight="bold">Turret (two servos)</text></g>
<g stroke="#445" stroke-width="1.6" fill="none" marker-end="url(#a)"><path d="M150 60H228"/><path d="M150 180H228"/><path d="M420 60H508"/><path d="M420 180H508"/><path d="M150 80L228 158"/></g>
</svg>

## Three words you will see

| Word | Meaning |
|---|---|
| OpMode | A program you can pick on the Driver Station |
| Subsystem | One part of the robot, such as the gate, with its own small file |
| Pose | Where the robot is: x, y and heading (which way it faces) |

A pose in code is just three numbers. This one is the RED reset corner:

```java
new Pose(redX, redY, 0.0)   // x inches, y inches, heading in radians
```


## Before the first match: what is still a guess

The code was built and tested on a computer. **It has not run on the robot.** These values are starting guesses, so check them in the order given in the chapter "First time on the robot".

- Which way every motor and servo turns
- Gate, hood and flower bar positions (from the old robot)
- Shooter gains (from team 33950's robot, which was tuned with one shooter motor)
- Odometry pod offsets (still zero)
- The robot's width, and the distance from its center to its back (33950's numbers)
- That the shooter motors turn the flywheel 1:1

In the code, look for the word **CHECK** or **MEASURE** in a comment. It marks every one of these guesses:

<div class="src">robot/RobotConstants.java</div>

```java
/** The one gate in front of the shooter. */
public static final class Gate {
    private Gate() { }

    public static double OPEN = 0.0;     // BAD WOLF. CHECK
    public static double CLOSED = 1.0;   // BAD WOLF. CHECK
}
```



# What changed

The new code starts from the `development` branch of December 28, 2026, which was merged into `master`. The rebuild is on the branch `rebuild/pollen-turret-robot`.

| Part | Before | Now |
|---|---|---|
| Nectar shooter | Shooter, gate and hood | **Deleted completely** |
| Pollen shooter | One motor | Two motors on one flywheel: `shooter` and `shooter2` |
| Turret | Only a test program | Two REV servos moving together, with auto aim |
| Shooting | Hold Y | Press Y once: spin up, open the gate, feed, stop |
| Idle speed | Flywheel stopped | Flywheel idles at 100 rpm |
| Flower bar | Two servos | One servo |
| Position tracking | None working | goBILDA Pinpoint with two swing arm pods |
| Shooter tuning | Changing numbers by hand | Shooter Auto Tune finds them |
| Structure | Most code in one long loop | State machines and one small file per mechanism |
| Settings | Spread over many files | One file: `RobotConstants.java` |
| Autonomous | Commented out, used `sleep()` | A list of actions such as `shoot()`, with Pedro Pathing ready |

## Shooting: before and after

The old code shot pollen while Y was held, and set the target to zero as soon as it was released:

<div class="src">OLD CODE: teleop/TeleOpBadWolf.java</div>

```java
if (gamepad2.y) {
    pollen_targetVelocity = 1100;
} else {
    pollen_targetVelocity = 0;

openMotorGate(telemetry, pollen_targetVelocity, pollen_currentVelocity, pollen_open_position, pollen_gate);
```


Now one press of Y starts a sequence that finishes by itself. The button code is one line:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
inputs.shootPressed = yButton.pressed(gamepad1.y || gamepad2.y);
```


## Settings: before and after

Names were typed inside the TeleOp, and typed again in the auto. They did not always match: the transfer motor was `pollenTransferMotor` in TeleOp, but `transfer` in the auto.

<div class="src">OLD CODE: teleop/TeleOpBadWolf.java</div>

```java
pollenTransferMotor = hardwareMap.get(DcMotorEx.class, "pollenTransferMotor");

pollen_flywheel = hardwareMap.get(DcMotorEx.class, "flywheel_motor_pollen");
```


Now every name is written once, and everything else uses it from there:

<div class="src">robot/RobotConstants.java</div>

```java
public static final String INTAKE = "intake";
public static final String TRANSFER = "transfer";
public static final String SHOOTER = "shooter";
public static final String SHOOTER_2 = "shooter2";
```


<div class="src">robot/Robot.java</div>

```java
intake = new Intake(hardwareMap.get(DcMotorEx.class, Names.INTAKE));
transfer = new Transfer(hardwareMap.get(DcMotorEx.class, Names.TRANSFER));
gate = new Gate(hardwareMap.get(Servo.class, Names.GATE));
```


## Turret: before and after

The old turret program only held both servos in the middle:

<div class="src">OLD CODE: teleop/TeleOp2.java</div>

```java
turret1.setPosition(0.5);
turret2.setPosition(0.5);
```


Now the turret is told an angle, and works out the servo position itself:

<div class="src">statemachine/TurretStateMachine.java</div>

```java
case TRACKING:
    lastAimDeg = angleToCellDeg(poseOrNull, vx, vy, alliance);
    turret.setAngleDeg(lastAimDeg + nudgeDeg);
    break;
```


## Autonomous: before and after

The old auto was commented out, so it could not run. It also used `sleep(1000)`, which freezes the whole program for a second:

<div class="src">OLD CODE: AutonomousGeetha.java</div>

```java
flywheel_pollen.gate.setPosition(flywheel_pollen.gate_open_position);
sleep(1000);
flywheel_pollen.gate.setPosition(flywheel_pollen.gate_closed_position);
```


Now each action is one function call, and the shooter and turret keep working during all of them:

<div class="src">auto/AutonomousGeetha.java</div>

```java
@Override
public void runAuto() {
    shoot();
    shooterOff();
    waitSeconds(Auto.PAUSE_S);
    strafeLeft(Auto.STRAFE_LEFT_S);
    driveBackward(Auto.BACK_UP_S);
    strafeLeft(Auto.STRAFE_LEFT_AGAIN_S);
}
```


## Files that were removed

| Removed | Replaced by |
|---|---|
| `FlywheelAdvanced/` and `FlywheelController.java` | `subsystems/ShooterController.java` |
| `MyTeamUtil.java` | One file per part in `subsystems/` |
| `TeleOp2.java` (turret test) | `tests/TurretSetup.java` |
| `TuningTestingFlywheels.java` | `tuning/ShooterAutoTune.java` |
| Pedro tuners for odometry we do not have | Nothing, they were not needed |

## What came from team 33950 (BioHORS)

We copied what their robot **does**, not their whole code base: the turret aiming math, the Y shoot sequence with its speed boost, the X reset and double tap, the shooter speed control, and the automatic shooter tuner. Files that came from them say so in their first comment.

For example, the first lines of the shoot sequence:

```text
The Y button's shoot sequence: spin the shooter up, feed pollen for a fixed time, stop.
Ported from team 33950 (BioHORS).
```


Differences we chose: idle is 100 rpm (theirs is 500), the intake runs at full power while shooting (theirs is 0.9), B toggles the gate, and D-pad up is the flower bar.

# Controls

Before pressing PLAY: D-pad left picks **RED**, D-pad right picks **BLUE**.

| Button | Gamepad | What it does |
|---|---|---|
| Left stick | 1 | Drive |
| Right stick, left and right | 1 | Turn |
| Right trigger | 1 or 2 | Intake |
| Left trigger | 1 | Outtake. In MANUAL: hold to turn the whole robot to face the hive |
| **Y** | 1 or 2 | Shoot. Press again to cancel |
| **B** | 1 or 2 | Open or close the gate (the gate only) |
| **X, hold** | 1 or 2 | Reset the position and center the turret |
| **X, double tap** | 1 or 2 | MANUAL on or off: the turret locks straight ahead |
| D-pad left / right | 1 or 2 | Shooting speed down / up by 20 rpm |
| D-pad down | 1 or 2 | Shooter off / on |
| D-pad up | 1 or 2 | Flower bar down / up |
| Left / right bumper | 1 or 2 | Nudge the turret 2 degrees left / right |
| Right stick, up and down | 2 | Move the hood |

## Picking the alliance

This runs over and over between INIT and PLAY. When the alliance changes, the starting position changes too:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
private void chooseAlliance() {
    Alliance picked = alliance;
    if (gamepad1.dpad_left) picked = Alliance.RED;
    if (gamepad1.dpad_right) picked = Alliance.BLUE;
    if (picked == alliance) return;

    alliance = picked;
    if (localizer != null) localizer.setPose(FieldTargets.resetPose(alliance));
}
```


## The simple buttons

Almost every button is one line. `||` means "or", so either gamepad works:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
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
```


- The bumpers move the aim: `+1` is left and `-1` is right.
- `rpmTrim` is how much the drivers changed the speed. It is added to `SHOOT_RPM`.
- `gateOpen = !gateOpen` flips true to false, or false to true. That is a toggle.
- D-pad down also cancels a shot, because the shooter is being switched off.

## The X button does two jobs

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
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
```


- Each time X goes down, we check how long ago the last press was. Under 0.4 seconds is a double tap.
- `xCanReset` stops the second tap from also counting as a hold, and allows only one reset per hold.
- If X is still down after 0.5 seconds, the position resets.

A reset has to clear everything that depended on the old position:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
/** The robot is in the reset corner: tell the Pinpoint so, and centre the turret. */
private void resetPosition(double nowS) {
    if (localizer != null) localizer.setPose(FieldTargets.resetPose(alliance));
    if (pose != null) pose = FieldTargets.resetPose(alliance);
    poseSanity.reset();
    velocityFilter.reset();
    turretStates.startReset(nowS);
}
```


## Driving and turning to the hive

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
private void updateDrive() {
    // Go slower with the flower bar down, so it does not hit something hard.
    double speedLimit = robot.flowerBar.isDown() ? RobotConstants.Drive.FLOWER_BAR_DOWN_SPEED : 1.0;

    double turn = gamepad1.right_stick_x;
    // Only aim the robot by itself when we trust the position.
    boolean positionOk = pose != null && poseSanity.fault().isEmpty();
    if (turretStates.manual() && leftTriggerHeld() && positionOk) {
        double[] hive = FieldTargets.cellAimPoint(alliance, turretStates.cell());
        // drive() multiplies by speedLimit. Dividing here keeps the aim turn at its own power.
        turn = ChassisAim.turnCommand(pose, hive[0], hive[1]) / speedLimit;
    }

    // Pushing a stick forward reads negative, so forward is flipped.
    robot.drive.drive(-gamepad1.left_stick_y, gamepad1.left_stick_x, turn, speedLimit);
}
```


Normally the turn comes from the right stick. In MANUAL with left trigger held, and only if the position can be trusted, `ChassisAim` chooses the turn instead:

<div class="src">aim/ChassisAim.java</div>

```java
/** Turn power that faces the robot's front at the target. Positive turns right (clockwise). */
public static double turnCommand(Pose pose, double targetX, double targetY) {
    double bearing = AimMath.bearingTo(pose.x(), pose.y(), targetX, targetY);
    double errorRad = AimMath.wrap(bearing - pose.heading());   // positive = target is to our left
    if (Math.abs(errorRad) <= Math.toRadians(RobotConstants.Drive.AIM_TOLERANCE_DEG)) return 0.0;

    // The further off we are, the harder we turn. Below the minimum the wheels would not move.
    double power = Math.abs(errorRad) * RobotConstants.Drive.AIM_TURN_P;
    power = Math.max(power, RobotConstants.Drive.AIM_TURN_MIN);
    power = Math.min(power, RobotConstants.Drive.AIM_TURN_MAX);

    return errorRad > 0 ? -power : power;
}
```


The bigger the error, the harder it turns. There is a smallest power, because a tiny power would not move the robot, and a biggest power, so it does not spin wildly.

## Triggers and hood

A trigger is a number from 0 to 1, so the code compares it with `TRIGGER_HELD` (0.3):

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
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
```


<div class="src">teleop/TeleOpBadWolf.java</div>

```java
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
```


Multiplying by `dt` (the time since the last loop) makes the hood move at the same speed whether loops are fast or slow.


## How to reset the position

The auto aim only works if the robot knows where it is. If the turret points at the wrong place:

1. Drive into the alliance's reset corner. For RED, the robot's back is flat on the left wall (seen from the audience) and its left side is flat on the far wall. BLUE is the opposite corner, turned around.
2. Hold X for half a second. The turret centers, then starts aiming again.

TeleOp always starts by assuming the robot is in that corner, so **reset after auto**.

The corner's position comes from the wall and the size of the robot, which is why those measurements matter:

<div class="src">aim/FieldTargets.java</div>

```java
/**
 * Where the robot is when the driver pushes it into the reset corner and holds X. This replaces
 * the Pinpoint's position, which slowly drifts during a match.
 *
 * RED: back flat on the west wall, left side on the north wall, intake facing the field.
 * BLUE: the opposite corner. The field is the same when turned half way round, so both
 * coordinates change sign and the heading turns by 180 degrees.
 */
public static Pose resetPose(Alliance alliance) {
    // The pose is the robot's CENTRE, so step in from each wall by the part of the robot that
    // is between the wall and the centre.
    double redX = -(RobotConstants.Field.WALL_IN - RobotConstants.Field.ROBOT_CENTRE_TO_BACK_IN);
    double redY = RobotConstants.Field.WALL_IN - RobotConstants.Field.ROBOT_WIDTH_IN / 2.0;
    if (alliance == Alliance.RED) return new Pose(redX, redY, 0.0);
    return new Pose(-redX, -redY, Math.PI);
}
```



## When auto aim is not working

- Shots land a little to one side: use the bumpers.
- The aim is completely wrong: reset with X.
- Still wrong, or the Pinpoint has failed: double tap X for MANUAL. The turret locks forward. If the robot still knows its position, hold left trigger and it turns itself to the hive. If the screen shows a position fault, aim by driving.

# How the code is organized

Everything is in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`.

| Folder | What is in it | How often you will open it |
|---|---|---|
| `teleop/` | What each button does | **Often** |
| `auto/` | The autos, and the actions they are made of | **Often** |
| `statemachine/` | Decides what the robot is doing | Sometimes |
| `subsystems/` | One file for each mechanism | Sometimes |
| `robot/` | `RobotConstants.java`: **every name, speed and position**. `Robot.java`: finds the hardware | **Often** |
| `aim/` | Aiming math and field positions | Rarely |
| `pedro/` | Position tracking setup and tuners | When tuning |
| `tests/` | Programs for checking the robot | When something breaks |
| `tuning/` | Shooter Auto Tune | Never need to edit |

`tuning/shooter/` and `pedro/procedures/` are the complicated parts. You run them, but you do not need to read them.

## What happens in one loop

`loop()` in `TeleOpBadWolf.java` runs many times every second. Each time, in this order:

1. `updatePose` reads the Pinpoint: where are we?
2. `handleXButton` and `handleOtherButtons` read the buttons.
3. `turretStates.update` picks the turret angle.
4. `updateDrive` and `updateHood` move the wheels and the hood.
5. `robotStates.update` decides about the intake, transfer, gate and shooter speed.
6. `robot.update` moves the shooter and servos one step toward their targets.
7. `showTelemetry` updates the Driver Station.

**Never put `sleep()` or a long `while` in a loop.** Nothing else on the robot runs until it finishes.

## A button that acts once

`gamepad1.b` is true for as long as B is held, which is many loops. If we toggled the gate every loop it would flutter. `Button.pressed()` is true only in the first loop of a press:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
if (bButton.pressed(gamepad1.b || gamepad2.b)) gateOpen = !gateOpen;
```


`Button` remembers whether the button was down in the last loop:

<div class="src">teleop/Button.java</div>

```java
/** True only in the loop where the button goes from up to down. */
public boolean pressed(boolean now) {
    boolean justPressed = now && !wasDown;
    wasDown = now;
    return justPressed;
}
```


"Down now, but not down last time" means it was just pressed.

## Starting up

`init()` runs once when you press INIT. It builds the robot and the two state machines:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
@Override
public void init() {
    robot = new Robot(hardwareMap);
    robotStates = new RobotStateMachine(robot);
    turretStates = new TurretStateMachine(robot.turret);
    poseSanity = new PoseSanity(RobotConstants.Drive.MAX_SPEED_IN_PER_S);
    velocityFilter = new VelocityFilter(
            RobotConstants.Turret.VELOCITY_FILTER_ALPHA, RobotConstants.Drive.MAX_SPEED_IN_PER_S);
    createLocalizer();
}
```


The Pinpoint is allowed to be missing. `try` and `catch` mean "if this goes wrong, do this instead of crashing":

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
/** A missing Pinpoint must not stop the match, so we carry on without a position. */
private void createLocalizer() {
    try {
        localizer = Constants.createLocalizer(hardwareMap);
        localizer.setPose(FieldTargets.resetPose(alliance));
    } catch (RuntimeException e) {
        localizer = null;
    }
}
```


## Finding out where we are

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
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
```


`pose = null` means "we do not know where we are". Every part that uses the position checks for this first. `PoseSanity` also watches for a jump that is faster than the robot can drive:

<div class="src">aim/PoseSanity.java</div>

```java
private boolean hasJumped(double x, double y, double nowS) {
    boolean canCompare = Double.isFinite(lastX) && nowS > lastS;
    if (!canCompare) return false;
    double moved = Math.hypot(x - lastX, y - lastY);
    // Uses the real elapsed time, so driving on while readings were missing is not a jump.
    double furthestPossible = maxSpeedInPerS * (nowS - lastS) * JUMP_SPEED_FACTOR + JUMP_MARGIN_IN;
    return moved > furthestPossible;
}
```


## The Driver Station screen

Problems are shown at the top of the screen, with what to check. `isReady` decides between READY and not ready:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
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
```


READY means the flywheel is up to speed, the turret is on target, and the position is trusted (or MANUAL is on). It is only information. Y does not wait for it.

# The settings file

File: `robot/RobotConstants.java`. **Every value you might need to change is in this one file.** If you only learn one file, learn this one.

Each part of the robot has its own section. The top of the file lists them:

<div class="src">robot/RobotConstants.java</div>

```java
* What is where, from top to bottom:
*   Names .......... motor, servo and sensor names in the Robot Configuration
*   Gate ........... gate servo positions
*   FlowerBar ...... flower bar servo positions
*   Hood ........... hood servo positions
*   Shooter ........ shooting speed, idle speed, and the Y shoot sequence
*   Feed ........... intake and transfer powers
*   Turret ......... servo directions, gears, limits, and aiming
*   Drive .......... wheel directions, and turning to face the hive
*   Auto ........... autonomous powers, times and positions
*   Controls ....... how the triggers and sticks feel
*   Odometry ....... where the two Pinpoint pods are
*   Field .......... robot size, reset button times, and where the hives are
*   ShooterGains ... flywheel tuning: paste the Shooter Auto Tune result here
*   ShotData ....... hood angle and speed for each distance (switched off for now)
*   ShooterSafety .. when a shooter fault trips
*   Testing ........ speeds for the two setup OpModes
```


The sections you will change most come first.

## Gate and flower bar

<div class="src">robot/RobotConstants.java</div>

```java
/** The one gate in front of the shooter. */
public static final class Gate {
    private Gate() { }

    public static double OPEN = 0.0;     // BAD WOLF. CHECK
    public static double CLOSED = 1.0;   // BAD WOLF. CHECK
}

/** The flower bar: one servo now. */
public static final class FlowerBar {
    private FlowerBar() { }

    public static double STOWED = 0.0;   // BAD WOLF. CHECK which end is up
    public static double DOWN = 1.0;     // BAD WOLF. CHECK
    /** Motion profile, servo units per second and per second squared (33950). */
    public static double MAX_SPEED = 2.5;
    public static double MAX_ACCEL = 15.0;
}
```


To move the gate's closed position, change the `1.0` after `CLOSED`, then build and install. Nothing else needs to change. Servo positions go from 0 to 1.

## Drive

<div class="src">robot/RobotConstants.java</div>

```java
/** Mecanum drive. */
public static final class Drive {
    private Drive() { }

    // BAD WOLF. CHECK with the Pedro Mecanum Tuner.
    public static final DcMotorSimple.Direction FRONT_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
    public static final DcMotorSimple.Direction BACK_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
    public static final DcMotorSimple.Direction FRONT_RIGHT_DIRECTION = DcMotorSimple.Direction.FORWARD;
    public static final DcMotorSimple.Direction BACK_RIGHT_DIRECTION = DcMotorSimple.Direction.FORWARD;

    /** Drive speed limit while the flower bar is down, 0 to 1 (33950). */
    public static double FLOWER_BAR_DOWN_SPEED = 0.6;
    /** Top speed, inches per second. Only used to reject impossible positions. CHECK. */
    public static double MAX_SPEED_IN_PER_S = 65.0;

    // MANUAL mode: hold left trigger and the whole robot turns to face the hive (33950). CHECK.
    /** Turn power per radian of aim error. Raise it if aiming is slow, lower it if it wobbles. */
    public static double AIM_TURN_P = 1.2;
    /** Smallest and largest turn power used while aiming. */
    public static double AIM_TURN_MIN = 0.06;
    public static double AIM_TURN_MAX = 0.7;
    /** Closer than this counts as aimed, degrees. */
    public static double AIM_TOLERANCE_DEG = 2.0;
}
```


## Intake and transfer

<div class="src">robot/RobotConstants.java</div>

```java
/** Intake motor and transfer motor. Positive power moves pollen toward the shooter. */
public static final class Feed {
    private Feed() { }

    // CHECK both: right trigger must pull pollen IN.
    public static final DcMotorSimple.Direction INTAKE_DIRECTION = DcMotorSimple.Direction.FORWARD;
    public static final DcMotorSimple.Direction TRANSFER_DIRECTION = DcMotorSimple.Direction.FORWARD;

    public static double INTAKE_POWER = 1.0;
    public static double OUTTAKE_POWER = 1.0;
    /** Transfer power while collecting against the closed gate. */
    public static double TRANSFER_INTAKE_POWER = 1.0;
    /** Powers while the Y shoot sequence feeds the shooter: everything at full power. */
    public static double INTAKE_SHOOT_POWER = 1.0;
    public static double TRANSFER_SHOOT_POWER = 1.0;
}
```


All powers go from 0 to 1. Everything is at full power.

## Turret

<div class="src">robot/RobotConstants.java</div>

```java
// Gears: each servo's 40T turns a 15T on a shared axle; a 21T on that axle turns the 45T turret.
public static final double SERVO_GEAR_TEETH = 40.0;
public static final double AXLE_INPUT_TEETH = 15.0;
public static final double AXLE_OUTPUT_TEETH = 21.0;
public static final double TURRET_GEAR_TEETH = 45.0;
/** Turret degrees per servo degree: (40/15) x (21/45) = 1.2444. */
public static final double TURRET_DEG_PER_SERVO_DEG =
        (SERVO_GEAR_TEETH / AXLE_INPUT_TEETH) * (AXLE_OUTPUT_TEETH / TURRET_GEAR_TEETH);

/** REV Smart Robot Servo: 270 degrees over a 500 to 2500 us pulse. CHECK on the robot. */
public static double SERVO_RANGE_DEG = 270.0;
public static final double SERVO_PWM_LOW_US = 500.0;
public static final double SERVO_PWM_HIGH_US = 2500.0;

/**
 * A positive turret angle must turn the turret LEFT (counter-clockwise from above).
 * CHECK with the Turret Setup OpMode. If the two servos are mounted facing OPPOSITE ways,
 * one of these must be the opposite of the other, or they fight and overheat.
 */
public static final Servo.Direction LEFT_DIRECTION = Servo.Direction.FORWARD;
public static final Servo.Direction RIGHT_DIRECTION = Servo.Direction.FORWARD;
```


<div class="src">robot/RobotConstants.java</div>

```java
/** Servo position with the turret pointing straight ahead. */
public static double CENTRE_POS = 0.5;
/**
 * Limits either side of straight ahead, degrees. The gears can go all the way round, but
 * 270 servo degrees x 1.2444 is 336 turret degrees, so the servos reach about 168 each way.
 * The turret stops at whichever limit comes first.
 */
public static double MIN_DEG = -180.0;
public static double MAX_DEG = 180.0;
/** Within this many degrees counts as aimed (33950). */
public static double ON_TARGET_DEG = 2.0;

/** Motion profile: top speed deg/s and acceleration deg/s^2 (33950). CHECK. */
public static double MAX_SPEED_DEG_PER_S = 240.0;
public static double MAX_ACCEL_DEG_PER_S2 = 1500.0;

/** Turret centre from the robot's centre, inches: +X forward, +Y left. CHECK: measure it. */
public static double X_OFFSET_IN = 0.0;
public static double Y_OFFSET_IN = 0.0;

/** One bumper press moves the aim this much, up to the maximum, degrees (33950). */
public static double NUDGE_STEP_DEG = 2.0;
public static double NUDGE_MAX_DEG = 20.0;
/** After a position reset the turret holds straight ahead this long, seconds (33950). */
public static double RESET_HOLD_S = 0.9;
/** Pollen's speed over the ground, in/s, to lead shots while driving. 0 = no lead (33950). */
public static double BALL_GROUND_SPEED_IN_PER_S = 0.0;
/** How much of each new speed reading is used when leading shots, 0 to 1. Lower is smoother. */
public static double VELOCITY_FILTER_ALPHA = 0.5;
```


## Shooter

<div class="src">robot/RobotConstants.java</div>

```java
/** The two-motor shooter's speeds and the shoot sequence. */
public static final class Shooter {
    private Shooter() { }

    // CHECK one motor at a time with the Hardware Check OpMode.
    public static final DcMotorSimple.Direction SHOOTER_DIRECTION = DcMotorSimple.Direction.FORWARD;
    public static final DcMotorSimple.Direction SHOOTER_2_DIRECTION = DcMotorSimple.Direction.REVERSE;
    /** shooter2's power as a fraction of shooter's, 0 to 1. */
    public static double SHOOTER_2_POWER = 1.0;

    /** Speed whenever we are not shooting, rpm. */
    public static double IDLE_RPM = 100.0;
    /** Shooting speed, rpm (33950). The shot table replaces it when that is on. */
    public static double SHOOT_RPM = 3120.0;
    /** One d-pad left / right press changes the shooting speed this much, rpm. */
    public static double RPM_TRIM_STEP = 20.0;

    // ----- The Y shoot sequence (all 33950) -----
    /** Longest wait for full speed before shooting anyway, seconds. */
    public static double SPIN_UP_TIMEOUT_S = 2.0;
    /** How long the gate stays open and feeds, seconds: four pollen. */
    public static double SHOOT_TIME_S = 1.8;
    /** Extra rpm added for each pollen after the first, so the last one is not short. */
    public static double BOOST_RPM_PER_SHOT = 68.0;
    public static double BOOST_SHOT_SPACING_S = 0.4;
    public static double BOOST_MAX_RPM = 220.0;

    /**
     * true: hood angle and shooting speed follow the distance to the hive (see ShotData below).
     * Leave false until Hood.POS_AT_STEEP and POS_AT_FLAT are measured on this robot, because
     * a wrong number drives the hood into its end stop.
     */
    public static boolean SHOT_TABLE_ENABLED = false;
}
```


## Hood

<div class="src">robot/RobotConstants.java</div>

```java
/** The hood servo. */
public static final class Hood {
    private Hood() { }

    /** Where the hood sits with the shot table off. BAD WOLF (our auto used 0.7). CHECK. */
    public static double DEFAULT_POS = 0.7;
    /** Gamepad 2's right stick moves the hood this fast, servo units per second. */
    public static double TRIM_PER_S = 0.25;

    /** Hood angles, degrees back from vertical, and the servo position at each. MEASURE. */
    public static double STEEP_DEG = 15.0;
    public static double FLAT_DEG = 25.0;
    public static double POS_AT_STEEP = 0.7;
    public static double POS_AT_FLAT = 0.7;

    /** Motion profile, servo units per second and per second squared (33950). */
    public static double MAX_SPEED = 2.0;
    public static double MAX_ACCEL = 10.0;
}
```


## Gamepad feel

<div class="src">robot/RobotConstants.java</div>

```java
/** How the gamepads feel. What each button does is in teleop/TeleOpBadWolf.java. */
public static final class Controls {
    private Controls() { }

    /** A trigger pulled further than this counts as held, 0 to 1. */
    public static double TRIGGER_HELD = 0.3;
    /** Smaller hood stick movements are ignored, because sticks rarely rest at exactly 0. */
    public static double HOOD_STICK_DEADBAND = 0.1;
    /** Smaller drive inputs are ignored. Keep this below Drive.AIM_TURN_MIN. */
    public static double DRIVE_DEADBAND = 0.05;
}
```


## Odometry pods

<div class="src">robot/RobotConstants.java</div>

```java
/**
 * The two swing arm pods on the Pinpoint. UNTUNED: run the Pinpoint Tuner, then copy the numbers
 * it shows into here. To measure by hand, use inches from the robot's turning centre.
 */
public static final class Odometry {
    private Odometry() { }

    public static final GoBildaPinpointDriver.GoBildaOdometryPods POD_TYPE =
            GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_SWINGARM_POD;
    /** How far LEFT of centre the forward pod is (negative if it is on the right). MEASURE. */
    public static double X_POD_OFFSET_IN = 0.0;
    /** How far FORWARD of centre the sideways pod is (negative if it is behind). MEASURE. */
    public static double Y_POD_OFFSET_IN = 0.0;
    /** x must go up when the robot is pushed forward, y must go up when it is pushed left. CHECK. */
    public static final GoBildaPinpointDriver.EncoderDirection X_POD_DIRECTION =
            GoBildaPinpointDriver.EncoderDirection.FORWARD;
    public static final GoBildaPinpointDriver.EncoderDirection Y_POD_DIRECTION =
            GoBildaPinpointDriver.EncoderDirection.FORWARD;
}
```


## Field

<div class="src">robot/RobotConstants.java</div>

```java
/**
 * Field frame (33950): inches, origin at the field centre, +X toward the BLUE side, +Y away
 * from the audience, heading in radians counter-clockwise from +X. RED is x less than 0.
 */
public static final class Field {
    private Field() { }

    /** Centre of the field to the inside of a wall. */
    public static final double WALL_IN = 70.674;
    /** Robot centre to its back, and its width, inches. MEASURE: these are 33950's robot. */
    public static double ROBOT_CENTRE_TO_BACK_IN = 7.8;
    public static double ROBOT_WIDTH_IN = 17.84;
    /** Hold X this long to reset the position, seconds. */
    public static double RESET_HOLD_S = 0.5;
    /** Two X presses within this time toggle MANUAL, seconds. */
    public static double DOUBLE_TAP_S = 0.4;

    // ----- Where the hives are. The turret aims at these. -----
    /** Each hive's pivot from the field centre along x, inches (game manual 9.6). */
    public static final double HIVE_PIVOT_X_IN = 12.75;
    /** From the pivot to a cell's open outer face along y, inches (FIRST's field CAD). */
    public static final double CELL_OUTER_FACE_FROM_PIVOT_IN = 18.528;
    /** We aim at the middle of the cell, halfway between the pivot and the outer face. */
    public static final double CELL_CENTRE_FROM_PIVOT_IN = CELL_OUTER_FACE_FROM_PIVOT_IN / 2.0;
    /**
     * How far past the centre line (y = 0) the robot must go before we switch cells, inches.
     * Without this gap the turret would swing back and forth while the robot sits on the line.
     */
    public static final double HALF_SWITCH_HYSTERESIS_IN = 2.0;
}
```


Using a setting anywhere else looks like this: `RobotConstants.` then the section, then the name.

```java
double speed = RobotConstants.Shooter.SHOOT_RPM;
```

# The robot state machine

File: `statemachine/RobotStateMachine.java`. This is the most important file to understand.

<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 300" width="100%" font-family="Helvetica, Arial, sans-serif" font-size="13">
<defs><marker id="b" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#445"/></marker></defs>
<g stroke="#456"><rect x="285" y="125" width="130" height="46" rx="8" fill="#eef3fa"/><rect x="20" y="20" width="130" height="46" rx="8" fill="#e9f7ec"/><rect x="20" y="230" width="130" height="46" rx="8" fill="#fdf0e6"/><rect x="570" y="20" width="135" height="46" rx="8" fill="#fff8dc"/><rect x="570" y="230" width="135" height="46" rx="8" fill="#fde8e8"/></g>
<g text-anchor="middle" fill="#123" font-weight="bold"><text x="350" y="153">IDLE</text><text x="85" y="48">INTAKING</text><text x="85" y="258">OUTTAKING</text><text x="637" y="48">SPINNING_UP</text><text x="637" y="258">SHOOTING</text></g>
<g stroke="#445" stroke-width="1.6" fill="none"><path d="M284 135L152 58" marker-end="url(#b)" marker-start="url(#b)"/><path d="M284 162L152 240" marker-end="url(#b)" marker-start="url(#b)"/><path d="M415 135L568 56" marker-end="url(#b)"/><path d="M637 67V228" marker-end="url(#b)"/><path d="M569 245L417 164" marker-end="url(#b)"/></g>
<g fill="#234"><text x="205" y="80">hold intake</text><text x="205" y="225">hold outtake</text><text x="452" y="82">press Y</text><text x="628" y="140" text-anchor="end">at speed,</text><text x="628" y="157" text-anchor="end">or 2 seconds passed</text><text x="395" y="262">1.8 seconds passed</text></g>
</svg>

| State | Intake and transfer | Gate | Shooter |
|---|---|---|---|
| IDLE | Stopped | Closed | Idle, 100 rpm |
| INTAKING | Pull pollen in | Closed | Idle, 100 rpm |
| OUTTAKING | Push pollen out | Closed | Idle, 100 rpm |
| SPINNING_UP | Follow the intake trigger | Closed | Shooting speed |
| SHOOTING | Feed at full power | **Open** | Shooting speed plus boost |

The states themselves are a short list. Java calls this an `enum`: a variable that can only be one of these words.

<div class="src">statemachine/RobotState.java</div>

```java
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
```


## What the drivers want

TeleOp and auto do not control the motors directly. They fill in this form, and the state machine reads it. That is why auto can shoot with exactly the same code as the Y button.

<div class="src">statemachine/RobotStateMachine.java</div>

```java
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
```


## One update, step by step

<div class="src">statemachine/RobotStateMachine.java</div>

```java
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
```



Rules that always apply:

- Y again, outtake, or a broken shooter encoder cancels shooting.
- If B has the gate toggled open, it stays open in every state.
- D-pad down turns the shooter off and cancels shooting. Pressing Y turns it back on.

## Choosing the state

<div class="src">statemachine/RobotStateMachine.java</div>

```java
/** Picks the state: the shoot sequence comes first, then outtake, then intake. */
public static RobotState nextState(ShootSequence.Phase phase, boolean intake, boolean outtake) {
    if (phase == ShootSequence.Phase.SHOOT) return RobotState.SHOOTING;
    if (phase == ShootSequence.Phase.SPIN_UP) return RobotState.SPINNING_UP;
    if (outtake) return RobotState.OUTTAKING;
    if (intake) return RobotState.INTAKING;
    return RobotState.IDLE;
}
```


`return` ends the method, so the order is the priority: shooting beats outtake, and outtake beats intake.

## Doing what the state says

<div class="src">statemachine/RobotStateMachine.java</div>

```java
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
```


<div class="src">statemachine/RobotStateMachine.java</div>

```java
private void collect() {
    intake.intake();
    transfer.intake();
}

private void stopFeeding() {
    intake.stop();
    transfer.stop();
}
```


`switch` jumps to the `case` that matches the state. The gate rule is at the bottom, once, so no state can forget to close it.

## Setting the shooter speed

<div class="src">statemachine/RobotStateMachine.java</div>

```java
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
```


`shootSpeedWasSet` prevents a sneaky bug. In the loop where Y is pressed, the flywheel is at its target, but that target is still the 100 rpm idle. Without this check the robot would shoot immediately at 100 rpm.

# The Y shoot sequence

File: `statemachine/ShootSequence.java`. One press shoots everything, up to about four pollen.

1. **Spin up.** The flywheel goes from idle to 3120 rpm. The gate stays closed.
2. **Shoot.** Once the flywheel is at speed (or after 2 seconds, whichever is first), the gate opens and the intake and transfer feed at full power for 1.8 seconds.
3. **Stop.** The gate closes and the flywheel goes back to idle.

The sequence has its own three phases:

<div class="src">statemachine/ShootSequence.java</div>

```java
public enum Phase { IDLE, SPIN_UP, SHOOT }

/** Y was pressed: start if idle, cancel if already running. */
public void press(double nowS) {
    if (running()) {
        cancel();
    } else {
        enter(Phase.SPIN_UP, nowS);
    }
}

private void enter(Phase next, double nowS) {
    phase = next;
    phaseStartS = nowS;
}
```


`press` starts the sequence, or cancels it if it is already running. `enter` writes down the time each phase began, so we can tell how long it has been.

## Moving to the next phase

<div class="src">statemachine/ShootSequence.java</div>

```java
/** Move to the next phase when it is time. shooterReady means the flywheel is at its target. */
public void update(boolean shooterReady, double nowS) {
    double secondsInPhase = nowS - phaseStartS;

    switch (phase) {
        case SPIN_UP:
            // Shoot after the timeout even if not ready: a badly tuned shooter may never
            // settle at its target, and a Y press that does nothing looks broken.
            if (shooterReady || secondsInPhase >= RobotConstants.Shooter.SPIN_UP_TIMEOUT_S) {
                readyWhenShootBegan = shooterReady;
                enter(Phase.SHOOT, nowS);
            }
            break;
        case SHOOT:
            // Speed is not checked here: every pollen slows the flywheel for a moment.
            if (secondsInPhase >= RobotConstants.Shooter.SHOOT_TIME_S) {
                cancel();
            }
            break;
        case IDLE:
            break;
    }
}
```



It shoots after 2 seconds even if the speed never settled. A badly tuned shooter might never settle, and a button that does nothing looks broken.

It does **not** wait for the turret to be on target. The driver decides when to shoot, and the screen shows READY.

## Why there is a speed boost

Each pollen slows the flywheel, so the last one would fall short. Every 0.4 seconds, about once per pollen, the target goes up by 68 rpm:

| Pollen | Time into shooting | Target speed |
|---|---|---|
| 1st | 0.0 s | 3120 rpm |
| 2nd | 0.4 s | 3188 rpm |
| 3rd | 0.8 s | 3256 rpm |
| 4th | 1.2 s | 3324 rpm |

The boost never goes above 220 rpm. All of these numbers are in `RobotConstants.Shooter`.

<div class="src">statemachine/ShootSequence.java</div>

```java
/**
 * The extra rpm this many seconds into SHOOT. Each pollen takes speed out of the flywheel, so
 * each later one gets a higher target. It goes up in steps, not smoothly, because changing the
 * target resets part of the shooter's speed control: we want that once per pollen, not every loop.
 */
public static double boostRpmAt(double shootSeconds) {
    double spacingS = RobotConstants.Shooter.BOOST_SHOT_SPACING_S;
    if (spacingS <= 0 || shootSeconds < 0) {
        return 0.0;
    }
    // The tiny extra stops rounding (1.2 / 0.4 = 2.9999...) from making a step one loop late.
    double pollenAlreadyShot = Math.floor(shootSeconds / spacingS + 1e-6);
    double boost = RobotConstants.Shooter.BOOST_RPM_PER_SHOT * pollenAlreadyShot;
    return Math.max(0.0, Math.min(RobotConstants.Shooter.BOOST_MAX_RPM, boost));
}
```


`Math.floor` rounds down. At 0.9 seconds, 0.9 / 0.4 = 2.25, which rounds down to 2 pollen already shot, so the boost is 2 x 68 = 136 rpm.


# The turret and auto aim

Files: `subsystems/Turret.java` moves the servos. `statemachine/TurretStateMachine.java` decides where to point.

## The gears

Each servo's 40 tooth gear turns a 15 tooth gear on a shared axle. A 21 tooth gear on that axle turns the 45 tooth turret gear.

```text
(40 / 15) x (21 / 45) = 1.2444 turret degrees for every servo degree
```

The code does the same sum, using the tooth counts:

<div class="src">robot/RobotConstants.java</div>

```java
public static final double SERVO_GEAR_TEETH = 40.0;
public static final double AXLE_INPUT_TEETH = 15.0;
public static final double AXLE_OUTPUT_TEETH = 21.0;
public static final double TURRET_GEAR_TEETH = 45.0;
/** Turret degrees per servo degree: (40/15) x (21/45) = 1.2444. */
public static final double TURRET_DEG_PER_SERVO_DEG =
        (SERVO_GEAR_TEETH / AXLE_INPUT_TEETH) * (AXLE_OUTPUT_TEETH / TURRET_GEAR_TEETH);
```


Then it turns a turret angle into a servo position from 0 to 1:

<div class="src">subsystems/Turret.java</div>

```java
/** The servo position for a turret angle. */
public static double servoPositionFor(double turretDeg) {
    return RobotConstants.Turret.CENTRE_POS + turretDeg / fullTravelDeg();
}

/** How far the turret turns when the servos go from 0 to 1: about 336 degrees. */
private static double fullTravelDeg() {
    return RobotConstants.Turret.SERVO_RANGE_DEG * RobotConstants.Turret.TURRET_DEG_PER_SERVO_DEG;
}
```


For example, 90 degrees left is 0.5 + 90 / 336 = 0.768.


## Why it cannot aim all the way round

The gears can turn the full circle, but the servos cannot. A REV servo turns about 270 degrees, and 270 x 1.2444 = 336 degrees of turret. That is **168 degrees each way**, which leaves 24 degrees straight behind the robot that it cannot reach.

<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 270" width="100%" font-family="Helvetica, Arial, sans-serif" font-size="14">
<circle cx="360" cy="135" r="100" fill="#e9f7ec" stroke="#4a7"/>
<path d="M360 135L339.2 232.8A100 100 0 0 0 380.8 232.8Z" fill="#f3b6b6" stroke="#b44"/>
<rect x="330" y="105" width="60" height="60" rx="6" fill="#fff" stroke="#456"/><path d="M360 135V48" stroke="#234" stroke-width="3"/><path d="M360 38L352 54H368Z" fill="#234"/>
<text x="360" y="22" text-anchor="middle">front, 0 degrees</text><text x="248" y="139" text-anchor="end">left is positive, to +168</text><text x="472" y="139">right is negative, to -168</text><text x="395" y="250">cannot reach: 24 degrees behind</text>
</svg>

When the hive is behind the robot, the turret waits at its limit and the screen says "OUT OF REACH, turn the robot".

<div class="src">subsystems/Turret.java</div>

```java
/** Choose where to point. Out of reach: returns false and goes to the limit instead. */
public boolean setAngleDeg(double deg) {
    double clamped = clampToLimits(deg);
    reachable = clamped == deg;
    // A target straight behind flips between +180 and -180. Stay on the side we are already on,
    // or the turret would swing almost all the way round each time it flips.
    if (!reachable && Math.abs(commandDeg) > 90.0) {
        clamped = commandDeg > 0 ? maxDeg() : minDeg();
    }
    commandDeg = clamped;
    return reachable;
}
```


The second `if` matters when the target is straight behind. Its angle flips between +180 and -180, and without this check the turret would swing almost all the way around each time.


## The turret's states

| State | When | What it does |
|---|---|---|
| TRACKING | We know where we are | Points at our hive every loop |
| HOLDING | The Pinpoint is missing or not ready | Keeps the last aim |
| LOCKED_FORWARD | MANUAL (double tap X) | Points straight ahead |
| RESETTING | Just after an X reset | Points straight ahead for 0.9 s |

<div class="src">statemachine/TurretStateMachine.java</div>

```java
/** Pass null for the pose when the robot's position is unknown. vx and vy are in inches per second. */
public void update(Pose poseOrNull, double vx, double vy, Alliance alliance, double nowS) {
    // Do this in every state: in MANUAL the driver still aims the robot at cell().
    updateCell(poseOrNull, alliance);

    state = chooseState(poseOrNull, nowS);
    switch (state) {
        case LOCKED_FORWARD:
        case RESETTING:
            turret.setAngleDeg(0.0);
            break;
        case TRACKING:
            lastAimDeg = angleToCellDeg(poseOrNull, vx, vy, alliance);
            turret.setAngleDeg(lastAimDeg + nudgeDeg);
            break;
        case HOLDING:
            turret.setAngleDeg(lastAimDeg + nudgeDeg);
            break;
    }
}

/** The order matters: the first match wins. */
private State chooseState(Pose poseOrNull, double nowS) {
    if (manual) return State.LOCKED_FORWARD;
    if (nowS < resetEndsS) return State.RESETTING;
    if (poseOrNull != null) return State.TRACKING;
    return State.HOLDING;
}
```


This works like the robot state machine: choose one state, then do what it says.


## How it finds the angle

1. The Pinpoint gives the robot's position and heading.
2. `FieldTargets` gives the position of our hive. The hive has a north and a south cell, and the code picks the one on the robot's half of the field.
3. The direction from the robot to that cell, minus the robot's heading, is the turret angle.
4. The bumper nudge is added.

**Which cell?** The 2 inch gap stops the turret from swinging back and forth when the robot sits on the center line:

<div class="src">aim/FieldTargets.java</div>

```java
/**
 * The cell on the robot's half of the field: NORTH for positive y, SOUTH for negative y.
 * Close to the centre line it keeps {@code current}.
 */
public static Cell cellForHalf(double robotY, Cell current) {
    if (robotY > RobotConstants.Field.HALF_SWITCH_HYSTERESIS_IN) return Cell.NORTH;
    if (robotY < -RobotConstants.Field.HALF_SWITCH_HYSTERESIS_IN) return Cell.SOUTH;
    return current;
}

/** The point to aim at for one cell of the alliance's own hive, as {x, y} in inches. */
public static double[] cellAimPoint(Alliance alliance, Cell cell) {
    double x = alliance == Alliance.RED ? -RobotConstants.Field.HIVE_PIVOT_X_IN : RobotConstants.Field.HIVE_PIVOT_X_IN;
    double y = cell == Cell.NORTH ? RobotConstants.Field.CELL_CENTRE_FROM_PIVOT_IN : -RobotConstants.Field.CELL_CENTRE_FROM_PIVOT_IN;
    return new double[] {x, y};
}
```


**Which direction?** `atan2` gives the direction from one point to another:

<div class="src">aim/AimMath.java</div>

```java
/** The field direction from the robot to the target. */
public static double bearingTo(double robotX, double robotY, double targetX, double targetY) {
    return Math.atan2(targetY - robotY, targetX - robotX);
}

/** The same angle, written between -180 and +180 degrees (in radians), so turns go the short way. */
public static double wrap(double rad) {
    double angle = rad % (2.0 * Math.PI);
    if (angle <= -Math.PI) angle += 2.0 * Math.PI;
    if (angle > Math.PI) angle -= 2.0 * Math.PI;
    return angle;
}
```


**Which turret angle?** Take away the way the robot is facing:

<div class="src">subsystems/Turret.java</div>

```java
/** The turret angle that points at a field position, -180 to 180 degrees. */
public static double angleToTargetDeg(double robotX, double robotY, double headingRad,
                                      double targetX, double targetY) {
    double bearing = AimMath.bearingTo(turretX(robotX, headingRad), turretY(robotY, headingRad),
            targetX, targetY);
    // The bearing is measured on the field. Take away the heading to measure it from the robot.
    return Math.toDegrees(AimMath.wrap(bearing - headingRad));
}
```


`wrap` keeps the answer between -180 and 180, so the turret goes the short way: 190 degrees left becomes 170 degrees right.

**The nudge and the reset:**

<div class="src">statemachine/TurretStateMachine.java</div>

```java
/** Moves the aim one step: +1 is left, -1 is right. It stays until startReset(). */
public void nudge(int direction) {
    double max = RobotConstants.Turret.NUDGE_MAX_DEG;
    nudgeDeg += direction * RobotConstants.Turret.NUDGE_STEP_DEG;
    nudgeDeg = Math.max(-max, Math.min(max, nudgeDeg));
}

/** Call when the robot's position is reset: clears the nudge and centres the turret for a moment. */
public void startReset(double nowS) {
    nudgeDeg = 0.0;
    lastAimDeg = 0.0;   // the old aim came from the old position
    resetEndsS = nowS + RobotConstants.Turret.RESET_HOLD_S;
}
```


There is also code to aim ahead while driving (`leadAimPoint` in `AimMath.java`, with `VelocityFilter.java`). It does nothing until `BALL_GROUND_SPEED_IN_PER_S` is measured and set above 0.


The field uses inches from the center. X points toward the BLUE side, Y points away from the audience, and turning left makes the heading bigger.

## Two servos on one axle

Both servos always get the same position. If one is set to the wrong direction they push against each other, get hot and can break. Shooter motors have a check for this, but **servos cannot tell us**, so always use the Turret Setup OpMode after working on the turret.

<div class="src">subsystems/Turret.java</div>

```java
private void writeServos() {
    double position = servoPositionFor(setpointDeg());
    position = Math.max(0.0, Math.min(1.0, position));
    left.setPosition(position);
    right.setPosition(position);
}
```


There is no way to move only one servo with this class. That is on purpose.

## Moving smoothly

<div class="src">subsystems/Turret.java</div>

```java
/** Call once every loop. dt is the time since the last loop, seconds. */
public void update(double dt) {
    double maxSpeed = RobotConstants.Turret.MAX_SPEED_DEG_PER_S;
    double change = commandDeg - lastCommandDeg;
    lastCommandDeg = commandDeg;

    // A big jump: keep the servos where they are and let the profile close the gap.
    double canFollow = maxSpeed * Math.min(dt, MotionProfile.MAX_STEP_S);
    if (Math.abs(change) > canFollow) {
        behind.shift(-change);
    }
    behind.step(0.0, dt, maxSpeed, RobotConstants.Turret.MAX_ACCEL_DEG_PER_S2);
    writeServos();

    // The real turret follows the servos no faster than its top speed.
    double maxStep = maxSpeed * dt;
    double error = setpointDeg() - estimatedDeg;
    estimatedDeg += Math.max(-maxStep, Math.min(maxStep, error));
}
```


A big jump speeds up and slows down gently, so it does not slam the gears. Small changes, like following the hive while driving, go straight to the servos.


Servos also cannot say where they are. "On target" is an estimate from how fast the turret should move.

<div class="src">subsystems/Turret.java</div>

```java
/** True when the target is in reach and the turret should have got there. */
public boolean isOnTarget() {
    return reachable && Math.abs(commandDeg - estimatedDeg) <= RobotConstants.Turret.ON_TARGET_DEG;
}
```



# The shooter

Files: `subsystems/ShooterController.java` and `subsystems/SecondShooterMotor.java`. The gains are in `RobotConstants.ShooterGains`.

The encoder on `shooter` measures the flywheel. Every loop the controller compares that with the target and sets the power. `shooter2` gets the same power, because both motors turn the same wheel.

<div class="src">robot/Robot.java</div>

```java
// Two motors turn one flywheel. The first one's encoder controls the speed, the second copies it.
shooterMotor = hardwareMap.get(DcMotorEx.class, Names.SHOOTER);
shooterMotor2 = hardwareMap.get(DcMotorEx.class, Names.SHOOTER_2);
shooterMotor.setDirection(RobotConstants.Shooter.SHOOTER_DIRECTION);
shooterMotor2.setDirection(RobotConstants.Shooter.SHOOTER_2_DIRECTION);
// FLOAT lets the flywheel coast to a stop instead of braking it hard.
shooterMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
shooterMotor2.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
shooter = new ShooterController(ShooterGains.SHOOTER, shooterMotor, this::batteryVolts);
shooter.setSecondMotor(
        new SecondShooterMotor(shooterMotor, shooterMotor2, ShooterGains.SHOOTER.ticksPerRev));
```


Every loop runs this:

<div class="src">subsystems/ShooterController.java</div>

```java
/** Call once per loop: reads the speed, works out the power and sends it. */
public void update() {
    double dt = timer.seconds();
    if (dt <= 0) dt = 1e-3; // never divide by zero
    timer.reset();

    double measuredRpm = motor.getVelocity() * 60.0 / config.ticksPerRev;
    currentRpm = config.rpmFilterAlpha * measuredRpm + (1.0 - config.rpmFilterAlpha) * currentRpm;
    checkEncoder(measuredRpm, dt);

    double power = smooth(choosePower(dt));
    writePower(power, dt);
    lastAppliedPower = power;
}
```



| Piece | What it does |
|---|---|
| Feedforward (kF, kS) | The power that should hold this speed, corrected for battery voltage |
| kP | Adds power when the wheel is too slow |
| kI | Fixes a small error that stays |
| kD | Calms it down so it does not bounce |
| Bang-bang | Full power when far below the target, so it recovers quickly |

**Feedforward** starts with a good guess. If the motor's top speed is 4000 rpm, then 3000 rpm needs about 0.75 power. A weak battery needs more:

<div class="src">subsystems/ShooterController.java</div>

```java
/** The power this speed should need. A low battery needs more power for the same speed. */
private double feedforward() {
    double voltage = batteryVolts();
    double maxTicksPerSec = Math.max(1e-3,
            voltage / config.ffReferenceVoltage * config.ffReferenceMaxTicksPerSec);
    double targetTicksPerSec = targetRpm * config.ticksPerRev / 60.0;
    double power = targetTicksPerSec / maxTicksPerSec * config.kF;
    if (targetRpm > 0) power += config.kS * config.ffReferenceVoltage / voltage;
    return power;
}
```


**The rest** corrects that guess using the error, which is how far the speed is from the target:

<div class="src">subsystems/ShooterController.java</div>

```java
/** The power we want, before smoothing. */
private double choosePower(double dt) {
    double error = targetRpm - currentRpm;

    double integralBefore = integralSum;
    integralSum = clamp(integralSum + error * dt, -config.integralLimit, config.integralLimit);

    // Uses the change in speed, not in error, so a new target does not cause a kick.
    double rawDerivative = -(currentRpm - lastRpm) / dt;
    lastRpm = currentRpm;
    derivative = config.derivativeAlpha * derivative + (1.0 - config.derivativeAlpha) * rawDerivative;

    double power = feedforward();
    if (!encoderFault) {
        power += gainAt(config.gainScheduleKp, config.kP) * error
                + gainAt(config.gainScheduleKi, config.kI) * integralSum
                + gainAt(config.gainScheduleKd, config.kD) * derivative;
    }

    double lowest = config.allowReverse ? -1.0 : 0.0;
    // Already at the lowest power and still too fast: do not let the integral keep growing.
    if (power < lowest && error < 0) integralSum = integralBefore;
    power = clamp(power, lowest, 1.0);

    boolean wasBangBang = bangBang;
    bangBang = useBangBang(error);
    if (bangBang) {
        integralSum = integralBefore;
        power = error > 0 ? 1.0 : 0.0;
    }
    // Switching off must be a real 0 at once, or the encoder check later thinks we were still pushing.
    skipSmoothing = !shooterOn || bangBang || wasBangBang;

    return shooterOn ? power : 0.0;
}
```


**Bang-bang** only switches on when the wheel is far from its target, and never at idle:

<div class="src">subsystems/ShooterController.java</div>

```java
private boolean useBangBang(double error) {
    return shooterOn && !encoderFault && config.bangBangRpm > 0
            && targetRpm > 0 && targetRpm >= config.bangBangMinTargetRpm
            && Math.abs(error) > config.bangBangRpm;
}
```


**At speed** means close enough to the target:

<div class="src">subsystems/ShooterController.java</div>

```java
public boolean isAtTarget() {
    return Math.abs(targetRpm - currentRpm) <= config.rpmTolerance;
}
```


## The gains

<div class="src">robot/RobotConstants.java</div>

```java
// ----- Facts and choices. The tuner does not print these, so leave them here. -----
SHOOTER.label = "Shooter";
SHOOTER.targetRpm = RobotConstants.Shooter.SHOOT_RPM;
// goBILDA 6000 rpm motor: 28 ticks per turn. CHECK: only right if the motor turns the
// flywheel 1:1. With gears or pulleys, use 28 x (motor turns per flywheel turn).
SHOOTER.ticksPerRev = 28.0;
SHOOTER.allowReverse = false;
SHOOTER.bangBangMinTargetRpm = 1000.0; // above our idle, below any shooting speed

// ===== PASTE START: replace everything from here to PASTE END with the tuner's block =====
SHOOTER.ffReferenceVoltage = 12.0;
SHOOTER.ffReferenceMaxTicksPerSec = 1889.1;
SHOOTER.kF = 1.0;
SHOOTER.kS = 0.0;
SHOOTER.kP = 0.02;
SHOOTER.kI = 0.0;
SHOOTER.kD = 0.000602;
SHOOTER.bangBangRpm = 100.0;
SHOOTER.integralLimit = 50.0;
SHOOTER.derivativeAlpha = 0.9;
SHOOTER.rpmFilterAlpha = 0.72;
SHOOTER.powerSmoothingAlpha = 0.5;
SHOOTER.rpmTolerance = 75.0;
// Soft gains at 500 rpm and below, the plain gains (NaN) from 2500 rpm up, a blend between.
// Our idle is 100 rpm, below the first point, so it uses the soft 500 rpm gains.
SHOOTER.gainScheduleRpm = new double[] {500.0, 2500.0};
SHOOTER.gainScheduleKp = new double[] {0.006, Double.NaN};
SHOOTER.gainScheduleKi = new double[] {0.0, Double.NaN};
SHOOTER.gainScheduleKd = new double[] {0.0, Double.NaN};
// ===== PASTE END =====
```


These came from 33950's robot. Shooter Auto Tune prints a new block to paste between the two PASTE lines.

The gain schedule uses softer gains at slow speeds. `NaN` means "use the normal gain".


## Safety checks

- **Encoder fault:** the motor is being pushed but the encoder says it is not turning, or is turning backwards. Y stops working until the OpMode restarts. Check the `shooter` encoder cable.
- **Second motor fault:** the two motors are turning opposite ways, or the wheel is stuck or not being measured. `shooter2` is switched off so nothing burns. Check both encoder cables and directions.
- Both faults stay on until you press INIT again, even if the cause was only a jam.
- The code never drives the flywheel backwards. To slow down, it coasts.

The limits are in the settings file:

<div class="src">robot/RobotConstants.java</div>

```java
/** When the shooter decides something is broken. Loosen these only after checking the wiring. */
public static final class ShooterSafety {
    private ShooterSafety() { }

    /** The motors are only judged while they get at least this power. */
    public static double ENCODER_CHECK_POWER = 0.3;
    /** Slower than this while pushed hard looks like a dead encoder, rpm. */
    public static double ENCODER_DEAD_RPM = 50.0;
    /** It must look dead for this long before we call it a fault, seconds. */
    public static double ENCODER_DEAD_S = 0.5;
    /**
     * How long the two motors may fight before shooter2 is cut, seconds. Keep it shorter than
     * ENCODER_DEAD_S, so the wheel is free again before that check trips.
     */
    public static double FIGHT_S = 0.25;
}
```


The encoder check adds up how long things have looked wrong. Half a second is a fault:

<div class="src">subsystems/ShooterController.java</div>

```java
/** Pushed forward hard, but the wheel seems stopped or turning backwards? */
private void checkEncoder(double measuredRpm, double dt) {
    if (encoderFault) return;
    boolean pushed = shooterOn && lastAppliedPower >= ShooterSafety.ENCODER_CHECK_POWER;

    boolean silent = pushed && Math.abs(measuredRpm) < ShooterSafety.ENCODER_DEAD_RPM;
    encoderSilentS = silent ? encoderSilentS + dt : 0.0;

    boolean backward = pushed && measuredRpm <= -ShooterSafety.ENCODER_DEAD_RPM;
    encoderBackwardS = backward ? encoderBackwardS + dt : 0.0;

    encoderReversed = encoderBackwardS >= ShooterSafety.ENCODER_DEAD_S;
    encoderFault = encoderReversed || encoderSilentS >= ShooterSafety.ENCODER_DEAD_S;
}
```


The second motor has its own check, which is faster:

<div class="src">subsystems/SecondShooterMotor.java</div>

```java
/** Call once a loop with the power just given to the first motor. */
public void update(double firstPower, double dt) {
    if (isFighting(firstPower)) {
        fightingS += Math.min(dt, MAX_LOOP_S);
    } else {
        fightingS = 0.0;
    }
    if (fightingS >= RobotConstants.ShooterSafety.FIGHT_S) fault = true;

    double share = Math.max(0.0, Math.min(1.0, RobotConstants.Shooter.SHOOTER_2_POWER));
    setPower(fault ? 0.0 : firstPower * share);
}

private boolean isFighting(double firstPower) {
    // At low power a slow wheel is normal, so only judge when it is driven hard enough.
    if (firstPower < RobotConstants.ShooterSafety.ENCODER_CHECK_POWER) return false;

    double stoppedTicksPerS = RobotConstants.ShooterSafety.ENCODER_DEAD_RPM * ticksPerRev / 60.0;
    double v1 = first.getVelocity();
    double v2 = second.getVelocity();

    // Driven but not turning: the motors are holding each other still.
    if (Math.abs(v1) < stoppedTicksPerS) return true;

    // They share a wheel, so opposite readings mean one direction is set wrong.
    return Math.abs(v2) > stoppedTicksPerS && v1 * v2 < 0;
}
```


Both motors turn the same wheel. If one reads forward and the other backward, one direction must be wrong. `v1 * v2 < 0` is a short way to ask "do these have opposite signs?"


## The 100 rpm idle

This is very slow for this motor: its encoder can only measure in steps of about 43 rpm. The wheel may pulse instead of turning smoothly. If it does, raise `IDLE_RPM`. Team 33950 uses 500. A faster idle also makes spinning up quicker.

A wheel this slow is also easy to jam. If pollen reaches it while it idles (for example B left the gate open while intaking), a safety check can switch the shooter off until you press INIT again. Keep the gate closed until you shoot.

## The shot table

`aim/ShotTable.java` can set the hood and the speed from the distance to the hive. It is **turned off**, because the hood positions have not been measured and a wrong one drives the hood into its end stop. To turn it on:

1. Measure the servo position at the hood's steepest and flattest angles, and put them in `RobotConstants.Hood`.
2. Set `SHOT_TABLE_ENABLED = true`.
3. Shoot from several distances and correct the table in `RobotConstants.ShotData`. Its numbers come from 33950's simulation.

<div class="src">robot/RobotConstants.java</div>

```java
/** Turret centre to the cell's aim point, inches. */
public static double[] DISTANCE_IN = {36, 40, 44, 48, 52, 56, 60, 64, 68, 72};

/** Hood angle at each distance, degrees back from vertical. */
public static double[] HOOD_DEG = {15, 15, 17, 18, 19, 21, 23, 24, 25, 25};

/** Flywheel speed at each distance, rpm, before RPM_SCALE. */
public static double[] RPM = {3180, 3180, 3190, 3220, 3250, 3270, 3280, 3320, 3330, 3350};
```


<div class="src">aim/ShotTable.java</div>

```java
/** Reads one column of the table at a distance, on the straight line between its two rows. */
private static double interpolate(double[] column, double distanceIn) {
    double distance = Double.isNaN(distanceIn) ? ShotData.DEFAULT_DISTANCE_IN : distanceIn;
    if (distance <= ShotData.DISTANCE_IN[0]) return column[0];
    for (int i = 1; i < ShotData.DISTANCE_IN.length; i++) {
        if (distance <= ShotData.DISTANCE_IN[i]) {
            double rowGap = ShotData.DISTANCE_IN[i] - ShotData.DISTANCE_IN[i - 1];
            double fraction = (distance - ShotData.DISTANCE_IN[i - 1]) / rowGap;
            return column[i - 1] + fraction * (column[i] - column[i - 1]);
        }
    }
    return column[column.length - 1];
}
```


The three lists line up. At 40 inches, the hood angle is 15 and the speed is 3180 rpm. Between two rows, `interpolate` takes a value part of the way between them.

The hood turns that angle into a servo position:

<div class="src">subsystems/Hood.java</div>

```java
/** Go to an angle, in degrees back from vertical. Used by the shot table. */
public void setAngleDeg(double degBackFromVertical) {
    double steep = RobotConstants.Hood.STEEP_DEG;
    double flat = RobotConstants.Hood.FLAT_DEG;
    // Never go past the two angles we measured: the hood could hit its end stop.
    double angle = clamp(degBackFromVertical, steep, flat);

    // 0 at the steep end, 1 at the flat end, then the same fraction between the two positions.
    double fraction = (angle - steep) / (flat - steep);
    double posAtSteep = RobotConstants.Hood.POS_AT_STEEP;
    double posAtFlat = RobotConstants.Hood.POS_AT_FLAT;
    setPosition(posAtSteep + fraction * (posAtFlat - posAtSteep));
}
```



# The other mechanisms

Each mechanism is one small class in `subsystems/`. They all work the same way: the class keeps its motor or servo private, and gives you a few simple commands.

## Drivetrain

<div class="src">subsystems/Drivetrain.java</div>

```java
/**
 * Drives the robot. The first three inputs go from -1 to 1.
 *
 * @param forward     positive drives forward
 * @param strafeRight positive slides right
 * @param turnRight   positive turns clockwise
 * @param speedLimit  0 to 1, slows everything down (1 = full speed)
 */
public void drive(double forward, double strafeRight, double turnRight, double speedLimit) {
    double f = deadband(forward);
    double s = deadband(strafeRight);
    double t = deadband(turnRight);

    double fl = f + s + t;
    double bl = f - s + t;
    double fr = f - s - t;
    double br = f + s - t;

    // Adding inputs can ask a wheel for more than 1. Divide all four by the biggest one:
    // cutting off only the wheel that is too big would change the driving direction.
    double biggest = Math.max(
            Math.max(Math.abs(fl), Math.abs(bl)),
            Math.max(Math.abs(fr), Math.abs(br)));
    double scale = speedLimit / Math.max(1.0, biggest);

    setPowers(fl * scale, fr * scale, bl * scale, br * scale);
}
```


Each wheel adds up forward, strafe and turn, with plus or minus signs for its place on the robot. If forward and turn are both 1, a wheel would need power 2. Dividing all four by the biggest keeps the direction right.

With the flower bar down, `speedLimit` is 0.6.

## Intake and transfer

<div class="src">subsystems/Intake.java</div>

```java
/**
 * The intake: one motor that pulls pollen into the robot.
 *
 * Call intake(), outtake(), feedShooter() or stop(). The motor keeps doing the last one called.
 * Positive power moves pollen toward the shooter. The powers are in RobotConstants.Feed.
 */
public final class Intake {

    private final DcMotorEx motor;
    private double power = 0.0;

    public Intake(DcMotorEx motor) {
        this.motor = motor;
        motor.setDirection(RobotConstants.Feed.INTAKE_DIRECTION);
        // We set a power, not a speed, so the encoder is not needed.
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        // BRAKE stops the motor quickly, so pollen does not keep moving.
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor.setPower(0.0);
    }

    /** Pull pollen in from the floor. */
    public void intake() {
        setPower(RobotConstants.Feed.INTAKE_POWER);
    }

    /** Push pollen back out, to clear a jam. */
    public void outtake() {
        setPower(-RobotConstants.Feed.OUTTAKE_POWER);
    }

    /** Push pollen through the open gate into the shooter. */
    public void feedShooter() {
        setPower(RobotConstants.Feed.INTAKE_SHOOT_POWER);
    }

    public void stop() {
        setPower(0.0);
    }

    /** The power the motor was last given, -1 to 1. */
    public double power() {
        return power;
    }

    private void setPower(double newPower) {
        // Every message to the hub takes time, so only send a power that changed.
        if (newPower != power) {
            power = newPower;
            motor.setPower(power);
        }
    }
}
```


`Transfer.java` is the same, with its own motor and powers. The commands have names instead of numbers, so the state machine reads like English: `intake.feedShooter()`.

## Gate

<div class="src">subsystems/Gate.java</div>

```java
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

private void moveTo(double newPosition) {
    // Every message to the hub takes time, so only send a position that changed.
    if (newPosition != position) {
        position = newPosition;
        servo.setPosition(position);
    }
}
```


## Flower bar

<div class="src">subsystems/FlowerBar.java</div>

```java
/** Switch between stowed and down. */
public void toggle() {
    setDown(!down);
}

/** true = down, false = stowed. */
public void setDown(boolean goDown) {
    down = goDown;
    servo.setPosition(down ? RobotConstants.FlowerBar.DOWN : RobotConstants.FlowerBar.STOWED);
}
```


`down ? A : B` means "A if down is true, otherwise B".

## Hood

<div class="src">subsystems/Hood.java</div>

```java
/** Go to a servo position, 0 to 1. */
public void setPosition(double position) {
    servo.setPosition(clamp(position, 0.0, 1.0));
}

/** Move a little from where the hood is going now. Used by the driver's hood trim. */
public void nudge(double delta) {
    setPosition(position() + delta);
}
```


`clamp` keeps the position between 0 and 1.

## Smooth servo moves

The hood and flower bar use a `ProfiledServo`. Instead of jumping to the new position, it moves a little every loop:

<div class="src">subsystems/ProfiledServo.java</div>

```java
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
```


That is why these need `update(dt)` every loop. The planning is in `MotionProfile`:

<div class="src">subsystems/MotionProfile.java</div>

```java
/** Move one loop toward the goal. dt is the loop time in seconds. */
public void step(double goal, double dt, double maxSpeed, double maxAccel) {
    if (!(dt > 0.0)) return;
    dt = Math.min(dt, MAX_STEP_S);

    double distanceLeft = goal - position;
    double maxSpeedChange = maxAccel * dt;

    // If this loop can reach the goal at a gentle speed, finish exactly on it.
    // Without this the position would creep toward the goal and never quite arrive.
    double speedToLand = distanceLeft / dt;
    boolean slowEnough = Math.abs(speedToLand) <= maxSpeedChange / 2.0;
    boolean canChangeInTime = Math.abs(speedToLand - velocity) <= maxSpeedChange;
    if (slowEnough && canChangeInTime) {
        jumpTo(goal);
        return;
    }

    // The fastest speed that still leaves room to brake. It comes from solving
    // speed * dt + speed^2 / (2 * maxAccel) = distance left.
    double brakingSpeed = maxAccel
            * (Math.sqrt(dt * dt + 2.0 * Math.abs(distanceLeft) / maxAccel) - dt);
    double wantedSpeed = Math.copySign(Math.min(brakingSpeed, maxSpeed), distanceLeft);

    // Change speed no faster than the acceleration limit allows.
    double speedChange = wantedSpeed - velocity;
    speedChange = Math.max(-maxSpeedChange, Math.min(maxSpeedChange, speedChange));
    velocity += speedChange;
    position += velocity * dt;
}
```


In words: finish if we are nearly there. Otherwise, find the fastest speed that still leaves room to stop, and move toward it without speeding up too suddenly.

## Robot: all of it together

`Robot` finds every part by name and builds the classes above:

<div class="src">robot/Robot.java</div>

```java
drive = new Drivetrain(
        hardwareMap.get(DcMotor.class, Names.FRONT_LEFT),
        hardwareMap.get(DcMotor.class, Names.FRONT_RIGHT),
        hardwareMap.get(DcMotor.class, Names.BACK_LEFT),
        hardwareMap.get(DcMotor.class, Names.BACK_RIGHT));
intake = new Intake(hardwareMap.get(DcMotorEx.class, Names.INTAKE));
transfer = new Transfer(hardwareMap.get(DcMotorEx.class, Names.TRANSFER));
gate = new Gate(hardwareMap.get(Servo.class, Names.GATE));
turret = new Turret(
        hardwareMap.get(Servo.class, Names.TURRET_LEFT),
        hardwareMap.get(Servo.class, Names.TURRET_RIGHT));
hood = new Hood(hardwareMap.get(Servo.class, Names.HOOD));
flowerBar = new FlowerBar(hardwareMap.get(Servo.class, Names.FLOWER_BAR));
```


Its `update` moves everything that needs a step every loop:

<div class="src">robot/Robot.java</div>

```java
/** Call once per loop. dt is the time since the last loop, seconds. */
public void update(double dt) {
    shooter.update();
    turret.update(dt);
    hood.update(dt);
    flowerBar.update(dt);
}
```


When the OpMode stops, everything is switched off:

<div class="src">robot/Robot.java</div>

```java
/** Turns everything off and centres the turret. Call when the OpMode stops. */
public void stop() {
    drive.stop();
    intake.stop();
    transfer.stop();
    shooter.setShooterOn(false);
    // No more updates are coming to switch the shooter off, so cut both motors here.
    shooterMotor.setPower(0.0);
    shooterMotor2.setPower(0.0);
    gate.close();
    turret.setAngleDeg(0.0);
    flowerBar.setDown(false);
    // These servos move a little each loop. No more loops are coming, so send them all the way.
    turret.finishMove();
    hood.finishMove();
    flowerBar.finishMove();
}
```


It also turns the Pinpoint's status into words a driver can use:

<div class="src">robot/Robot.java</div>

```java
/** The Pinpoint's status in plain words, for telemetry. */
public String pinpointStatus() {
    if (pinpoint == null) return "MISSING: not in the Robot Configuration";
    GoBildaPinpointDriver.DeviceStatus status = pinpoint.getDeviceStatus();
    if (status == null) return "NO READING: check its cable";
    switch (status) {
        case READY:                    return "READY";
        case NOT_READY:                return "STARTING UP";
        case CALIBRATING:              return "CALIBRATING: keep the robot still";
        case FAULT_NO_PODS_DETECTED:   return "NO PODS FOUND: check both pod cables";
        case FAULT_X_POD_NOT_DETECTED: return "FORWARD POD NOT FOUND: check the X pod cable";
        case FAULT_Y_POD_NOT_DETECTED: return "SIDEWAYS POD NOT FOUND: check the Y pod cable";
        default:                       return "FAULT: " + status;
    }
}
```


# Autonomous: making your own

An auto is a list of actions. **Each action is one function call**, and each one finishes before the next one starts. This is our whole auto:

<div class="src">auto/AutonomousGeetha.java</div>

```java
@Autonomous(name = "Autonomous Geetha", group = "Robot")
public class AutonomousGeetha extends AutoBase {

    @Override
    public void runAuto() {
        shoot();
        shooterOff();
        waitSeconds(Auto.PAUSE_S);
        strafeLeft(Auto.STRAFE_LEFT_S);
        driveBackward(Auto.BACK_UP_S);
        strafeLeft(Auto.STRAFE_LEFT_AGAIN_S);
    }
}
```


Its times are in the settings file:

<div class="src">robot/RobotConstants.java</div>

```java
// ----- AutonomousGeetha: how long each step lasts, seconds -----
public static double PAUSE_S = 0.5;
public static double STRAFE_LEFT_S = 0.4;
public static double BACK_UP_S = 0.7;
public static double STRAFE_LEFT_AGAIN_S = 0.8;
```


**Place the robot facing the hive for this auto.** It drives by time, so it does not know where it is and the turret stays straight ahead. The times come from the old robot, so retime them on the field.

## Two kinds of auto

| Start your class with | How it drives | The turret | When to use it |
|---|---|---|---|
| `extends AutoBase` | By time: `driveForward(0.5)` | Straight ahead | Now. It needs no Pedro tuning |
| `extends PedroAutoBase` | To positions: `driveTo(...)` | Aims at the hive by itself | After all three Pedro tuners are done |

Driving to positions is much more accurate. A timed move changes when the battery gets weaker.

## Make a new auto in four steps

1. In the `auto` folder, make a new Java class, such as `MyAuto`.
2. Copy this into it, under the `package` line:

```java
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

@Autonomous(name = "My Auto", group = "Robot")
public class MyAuto extends AutoBase {

    @Override
    public void runAuto() {
        shoot();
        driveForward(0.5);
        intakeFor(1.0);
        driveBackward(0.5);
        shoot();
    }
}
```

3. Change the actions inside `runAuto()`.
4. Build and install. "My Auto" is now in the Driver Station's autonomous list.

## Every action you can call

These work in **both** kinds of auto:

| Call | What the robot does |
|---|---|
| `shoot();` | Aims, spins up, shoots everything, stops |
| `shooterOff();` | Stops the flywheel instead of idling. `shoot()` turns it back on |
| `intakeFor(1.0);` | Collects for 1 second, then stops |
| `startIntake();` | Starts collecting **and carries on**, so the robot can drive too |
| `stopIntake();` | Stops collecting |
| `outtakeFor(0.5);` | Pushes pollen out for half a second |
| `flowerBarDown();` `flowerBarUp();` | Moves the flower bar |
| `openGate();` `closeGate();` | Moves the gate. `shoot()` already does this |
| `turretForward();` | Locks the turret straight ahead |
| `turretAim();` | Aims at the hive again |
| `driveForward(0.5);` `driveBackward(0.5);` | Drives for half a second |
| `strafeLeft(0.5);` `strafeRight(0.5);` | Slides sideways for half a second |
| `turnLeft(0.5);` `turnRight(0.5);` | Turns for half a second |
| `waitSeconds(0.5);` | Waits, while everything keeps working |

These only work in a **Pedro** auto:

| Call | What the robot does |
|---|---|
| `startAt(position);` | Tells the robot where it was placed. **Always first** |
| `driveTo(position);` | Drives in a straight line, turning on the way |
| `curveTo(bend, position);` | Drives in a curve that bends toward `bend` |
| `turnTo(90);` | Turns on the spot to face 90 degrees |

**Never use `sleep()` in an auto.** It freezes the shooter and the turret. Use `waitSeconds()`.

## Doing two things at once

Functions that start with `start` do not wait. This collects while driving:

```java
startIntake();
driveForward(1.0);
stopIntake();
```

The flower bar, gate and turret functions do not wait either. If the next action needs the flower bar to be down already, add `waitSeconds(0.5);` after it.

## Making your own action

If you use the same few lines more than once, give them a name. Write this under `runAuto()`:

```java
private void collectAndShoot() {
    startIntake();
    driveForward(0.6);
    stopIntake();
    driveBackward(0.6);
    shoot();
}
```

Now the auto can be this short:

```java
public void runAuto() {
    shoot();
    collectAndShoot();
    collectAndShoot();
}
```

To use an action in every auto, put it in `AutoBase.java` and make it `public`.

# Autonomous with Pedro Pathing

Pedro Pathing drives the robot to positions on the field. It reads the Pinpoint many times a second and corrects the wheels, so the robot goes to the right place even if it gets bumped.

**It needs all three Pedro tuners first.** Before that, a Pedro auto stops at INIT with the message "Foresight is not tuned". See "First time on the robot".

## Positions on the field

A position is three numbers: x, y and heading.

<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 330" width="100%" font-family="Helvetica, Arial, sans-serif" font-size="13">
<defs><marker id="c" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#234"/></marker></defs>
<rect x="235" y="30" width="250" height="250" fill="#f7f7f4" stroke="#456" stroke-width="2"/>
<path d="M235 30V280" stroke="#c33" stroke-width="6"/><path d="M485 30V280" stroke="#36c" stroke-width="6"/>
<g stroke="#234" stroke-width="1.6" marker-end="url(#c)"><path d="M360 155H462"/><path d="M360 155V50"/></g><circle cx="360" cy="155" r="4" fill="#234"/>
<circle cx="337" cy="155" r="6" fill="#c33"/><circle cx="383" cy="155" r="6" fill="#36c"/>
<rect x="277" y="80" width="25" height="25" fill="#e9f7ec" stroke="#272"/><path d="M289 92H318" stroke="#272" stroke-width="2"/>
<g fill="#234"><text x="425" y="147">+X</text><text x="368" y="62">+Y</text><text x="366" y="196">center is (0, 0)</text><text x="225" y="160" text-anchor="end" fill="#a22">RED side</text><text x="495" y="160" fill="#24a">BLUE side</text><text x="360" y="306" text-anchor="middle">audience</text><text x="225" y="98" text-anchor="end">SHOOT_SPOT (-40, 36), heading 0</text><path d="M228 94H275" stroke="#272"/><text x="495" y="60">dots: the two hives</text></g>
</svg>

- **x and y** are inches from the center of the field. +X is toward BLUE and +Y is away from the audience.
- **Heading** is the way the robot faces, in degrees. 0 faces the BLUE side, 90 faces away from the audience, 180 faces the RED side, and -90 faces the audience.
- The position is the **center** of the robot, not its edge.

**Write every position for RED.** For BLUE, the code turns it half way around the field for you:

<div class="src">auto/PedroAutoBase.java</div>

```java
/** BLUE's side is RED's side turned half way round the middle of the field. */
private Pose forAlliance(Pose redPose) {
    if (alliance == Alliance.RED) return redPose;
    return new Pose(-redPose.x(), -redPose.y(), AimMath.wrap(redPose.heading() + Math.PI));
}
```


So (-40, 36) facing 0 for RED becomes (40, -36) facing 180 for BLUE. You make one auto and it works for both. Pick the alliance during INIT with D-pad left or right.

All positions go in the settings file:

<div class="src">robot/RobotConstants.java</div>

```java
// ----- ExamplePedroAuto: MADE-UP positions, written for RED -----
// position(x, y, heading): inches from the field centre, and degrees. 0 faces BLUE.
public static final Pose SHOOT_SPOT = PedroAutoBase.position(-40, 36, 0);
public static final Pose COLLECT_SPOT = PedroAutoBase.position(-20, 50, 0);
public static final Pose CURVE_POINT = PedroAutoBase.position(-30, 55, 0);
public static final Pose PARK_SPOT = PedroAutoBase.position(-55, 50, 0);
/** How long to keep collecting after arriving, seconds. */
public static double COLLECT_S = 0.5;
```


## How to find a position

1. Run TeleOp and do the X reset in the RED corner.
2. Push or drive the robot to the spot you want.
3. Read "Position" on the Driver Station: it shows x, y and heading.
4. Type those three numbers into `RobotConstants.Auto`.

## A full example

`ExamplePedroAuto.java` shoots, collects more, comes back and shoots again:

<div class="src">auto/ExamplePedroAuto.java</div>

```java
/**
 * An example auto with Pedro Pathing: shoot, collect more pollen, come back, and shoot again.
 *
 * THE POSITIONS ARE MADE UP. Change them in RobotConstants.Auto, check that nothing on the field is
 * in the way, then delete the @Disabled line to show this auto on the Driver Station.
 *
 * Start in the reset corner, the same place as when you hold X in TeleOp.
 */
@Disabled
@Autonomous(name = "Example Pedro Auto", group = "Robot")
public class ExamplePedroAuto extends PedroAutoBase {

    @Override
    public void runAuto() {
        startAt(FieldTargets.resetPose(Alliance.RED));

        // Shoot the pollen we start with.
        driveTo(Auto.SHOOT_SPOT);
        shoot();

        // Collect more while driving.
        startIntake();
        driveTo(Auto.COLLECT_SPOT);
        waitSeconds(Auto.COLLECT_S);
        stopIntake();

        // Come back in a curve and shoot again.
        curveTo(Auto.CURVE_POINT, Auto.SHOOT_SPOT);
        shoot();

        driveTo(Auto.PARK_SPOT);
    }
}
```


**The positions are made up.** Before you run it:

1. Finish the three Pedro tuners.
2. Measure real positions and check that nothing on the field is in the way.
3. Delete the `@Disabled` line above the class. That line hides it from the Driver Station.
4. Test with plenty of space and a hand on the STOP button.

## Adding a stop to the route

To drive somewhere new and shoot, add the position to `RobotConstants.Auto`:

```java
public static final Pose SECOND_SPOT = PedroAutoBase.position(-45, 20, 0);
```

Then call it in your auto:

```java
driveTo(Auto.SECOND_SPOT);
shoot();
```

## Straight lines and curves

<div class="src">auto/PedroAutoBase.java</div>

```java
/** Drives in a straight line, turning to the new heading on the way. */
public void driveTo(Pose redPose) {
    Pose from = follower.pose();
    Pose to = forAlliance(redPose);
    if (from.distance(to) < SHORTEST_PATH_IN) {
        holdUntilTurned(to);
        return;
    }
    follow(line(from, to).linear(from, to));
}

/** Drives in a curve that bends toward a point, to go around something. */
public void curveTo(Pose redBendToward, Pose redPose) {
    Pose from = follower.pose();
    Pose to = forAlliance(redPose);
    follow(curve(from, forAlliance(redBendToward), to).linear(from, to));
}
```


- `line(from, to)` is a straight path from where the robot is now.
- `curve(from, bend, to)` pulls the path toward the bend point. The robot does not touch that point.
- `linear(from, to)` turns the robot smoothly from the old heading to the new one.

Pedro has other headings too. `.tangent()` faces the way the robot is driving, and `.constant(heading)` never turns.

## What stops it from going wrong

<div class="src">auto/PedroAutoBase.java</div>

```java
/** Follows a path until it is finished, takes too long, or we no longer know where we are. */
private void follow(Path path) {
    if (!running() || pose() == null) return;
    double endS = nowS() + RobotConstants.Auto.DRIVE_TIMEOUT_S;
    follower.follow(path);
    while (running() && follower.following()) {
        loopOnce();
        if (pose() == null || nowS() >= endS) {
            follower.stop();   // something is wrong: do not keep pushing
            loopOnce();
            return;
        }
    }
}
```


Each drive stops when it arrives, when it takes longer than `DRIVE_TIMEOUT_S`, or when the Pinpoint stops working. After a problem, the auto goes on to the next action. If the position is lost, Pedro drives are skipped, but `shoot()` still runs.

# How the auto actions work

You do not need this chapter to make an auto. It explains `AutoBase.java`.

## One loop of the robot

Every action calls `loopOnce()` again and again until it is finished:

<div class="src">auto/AutoBase.java</div>

```java
/** One loop of the whole robot. Every action calls this again and again until it is finished. */
final void loopOnce() {
    double now = nowS();
    double dt = now - lastLoopS;
    lastLoopS = now;

    updateDriving();
    turretStates.update(pose(), 0, 0, alliance, now);
    inputs.shootRpm = RobotConstants.Shooter.SHOOT_RPM;
    if (RobotConstants.Shooter.SHOT_TABLE_ENABLED) {
        inputs.shootRpm = ShotTable.rpmAt(turretStates.distanceIn());
        robot.hood.setAngleDeg(ShotTable.hoodDegAt(turretStates.distanceIn()));
    }
    inputs.nowS = now;
    robotStates.update(inputs);
    inputs.shootPressed = false;
    robot.update(dt);
    showTelemetry();
}
```


It is almost the same list as TeleOp's `loop()`, with the same state machines. That is why shooting works the same way in both.

## Waiting without freezing

<div class="src">auto/AutoBase.java</div>

```java
/** Waits, while the shooter, turret and servos keep working. */
public void waitSeconds(double seconds) {
    double endS = nowS() + seconds;
    while (running() && nowS() < endS) loopOnce();
}
```


`sleep(500)` would do nothing for half a second. This keeps running the robot until the time is up. `running()` turns false when STOP is pressed, so every action ends at once.

## Shooting

It "presses Y" for one loop, then waits for the shoot sequence to finish.

<div class="src">auto/AutoBase.java</div>

```java
/** Aims, spins up, shoots everything, and stops. The same as pressing Y. */
public void shoot() {
    waitForTurret();
    inputs.shooterOff = false;
    inputs.shootPressed = true;
    loopOnce();   // the "press" lasts for one loop
    // With a shooter fault the sequence never starts, so the auto just carries on.
    while (running() && robotStates.sequence().running()) loopOnce();
}

private void waitForTurret() {
    double endS = nowS() + RobotConstants.Auto.AIM_TIMEOUT_S;
    loopOnce();   // gives the turret its newest angle before we ask if it is there
    while (running() && !robot.turret.isOnTarget() && nowS() < endS) loopOnce();
}
```


## Driving by time

<div class="src">auto/AutoBase.java</div>

```java
public void strafeLeft(double seconds) {
    driveFor(0, -RobotConstants.Auto.DRIVE_POWER, 0, seconds);
}

private void driveFor(double forward, double strafeRight, double turnRight, double seconds) {
    if (!running()) return;
    drive(forward, strafeRight, turnRight);
    waitSeconds(seconds);
    stopDriving();
}
```


<!-- pagebreak -->

## Starting and stopping

`finally` always runs, even after an error or STOP, so no motor is ever left on.

<div class="src">auto/AutoBase.java</div>

```java
@Override
public final void runOpMode() {
    setUp();
    while (opModeInInit()) {
        chooseAlliance();
        telemetry.addData("Alliance", "%s (dpad left RED, dpad right BLUE)", alliance);
        showInitHelp();
        telemetry.update();
        idle();
    }
    try {
        lastLoopS = nowS();
        if (running()) runAuto();
    } finally {
        // Runs at the end, on STOP, and after an error: never leave a motor on.
        stopDriving();
        robot.stop();
    }
}
```



# Robot configuration names

Type these exactly on the Driver Station, including capital letters.

| Name | Type | What it is |
|---|---|---|
| `frontLeft`, `frontRight`, `backLeft`, `backRight` | Motor | Wheels |
| `intake` | Motor | Intake |
| `transfer` | Motor | Transfer |
| `shooter` | Motor, **encoder cable needed** | Flywheel motor 1 |
| `shooter2` | Motor, **encoder cable needed** | Flywheel motor 2 |
| `servoLeft`, `servoRight` | Servo | Turret |
| `pollenHood` | Servo | Hood |
| `gate_pollen` | Servo | Gate |
| `flower_servo_1` | Servo | Flower bar |
| `pinpoint` | goBILDA Pinpoint Odometry Computer | I2C bus 1, 2 or 3 |

The two odometry pods plug into the Pinpoint, not into the hub. The turret servos must be `Servo`, not `Continuous Rotation Servo`.

These names are in the code exactly once:

<div class="src">robot/RobotConstants.java</div>

```java
/** Names must match the Robot Configuration on the Driver Station exactly. */
public static final class Names {
    private Names() { }

    public static final String FRONT_LEFT = "frontLeft";
    public static final String FRONT_RIGHT = "frontRight";
    public static final String BACK_LEFT = "backLeft";
    public static final String BACK_RIGHT = "backRight";

    public static final String INTAKE = "intake";
    public static final String TRANSFER = "transfer";
    public static final String SHOOTER = "shooter";
    public static final String SHOOTER_2 = "shooter2";

    public static final String TURRET_LEFT = "servoLeft";
    public static final String TURRET_RIGHT = "servoRight";
    public static final String HOOD = "pollenHood";
    public static final String GATE = "gate_pollen";
    public static final String FLOWER_BAR = "flower_servo_1";

    public static final String PINPOINT = "pinpoint";
}
```


`hardwareMap.get` looks up a name. If it is missing, INIT fails and shows you which name. Only the Pinpoint uses `hardwareMap.tryGet`, which gives `null` instead of failing.

# First time on the robot

Do these in order. Each one depends on the one before.

**Safety:** the gate, hood, flower bar and turret move as soon as you press INIT in TeleOp or auto. Do steps 1 and 2 first, and keep hands clear.

## 1. Hardware Check (robot on blocks)

Shows every device as OK or MISSING. Pick a motor with the D-pad and hold A to run it forward. Wheels must roll the robot forward, the intake must pull in, and **each** shooter motor must throw pollen out when run alone. If one is wrong, change its `_DIRECTION` in `RobotConstants.java`.

<div class="src">tests/HardwareCheck.java</div>

```java
@Override
public void loop() {
    boolean held = gamepad1.a || gamepad1.b;
    // No switching while a motor runs, so the next one never starts by surprise.
    if (!held) pickMotor();

    double power = 0.0;
    if (gamepad1.a && !gamepad1.b) power = RobotConstants.Testing.MOTOR_POWER;
    if (gamepad1.b && !gamepad1.a) power = -RobotConstants.Testing.MOTOR_POWER;

    runOnlySelected(power);
    showSelected(power);
    showDevices();
}

/** Every other motor gets zero power, so the two shooter motors can never fight here. */
private void runOnlySelected(double power) {
    for (int i = 0; i < motors.size(); i++) {
        DcMotorEx motor = motors.get(i).motor;
        if (motor != null) motor.setPower(i == selected ? power : 0.0);
    }
}
```


Only one motor can ever run, so the two shooter motors cannot fight here.

To flip a motor, change `FORWARD` to `REVERSE`, or the other way around:

<div class="src">robot/RobotConstants.java</div>

```java
public static final DcMotorSimple.Direction INTAKE_DIRECTION = DcMotorSimple.Direction.FORWARD;
```



## 2. Turret Setup (hands and wires clear)

1. Point the turret straight ahead by hand, then press PLAY. The left servo powers on.
2. Press D-pad left. The turret must turn **left**.
3. Press A to go back to center, then B for the right servo only. D-pad left must turn it left again.
4. Only then press Y for both together.

If a servo turns the wrong way, change `LEFT_DIRECTION` or `RIGHT_DIRECTION` in `RobotConstants.Turret`. If the turret does not point forward at center, lift the gears apart and mesh them again.

The program refuses to power both servos until each one has moved alone:

<div class="src">tests/TurretSetup.java</div>

```java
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

private void moveSlowly(double dt) {
    double maxStep = RobotConstants.Testing.TURRET_SPEED_DEG_PER_S * dt;
    double error = targetDeg - commandDeg;
    if (Math.abs(error) <= maxStep) {
        commandDeg = targetDeg;
    } else {
        commandDeg += Math.signum(error) * maxStep;
    }
    sendPosition();
}
```



## 3. Measure the robot

Put the robot's width and the distance from its center to its back into `RobotConstants.Field`. The X reset uses them.

<div class="src">robot/RobotConstants.java</div>

```java
/** Robot centre to its back, and its width, inches. MEASURE: these are 33950's robot. */
public static double ROBOT_CENTRE_TO_BACK_IN = 7.8;
public static double ROBOT_WIDTH_IN = 17.84;
```



## 4. Pedro tuners (on the floor, with space)

Run them in order from Pedro's tuning page. After each one, copy the result, then build and install again.

| Tuner | Copy the result into |
|---|---|
| 1. Mecanum Tuner | The four directions in `RobotConstants.Drive` |
| 2. Pinpoint Tuner (choose SWING_ARM) | The offsets and directions in `RobotConstants.Odometry` |
| 3. Foresight Tuner | The marked line in `pedro/Constants.java` |

Auto aim needs the first two. The third is only for autonomous paths.

The Mecanum result goes here:

<div class="src">robot/RobotConstants.java</div>

```java
// BAD WOLF. CHECK with the Pedro Mecanum Tuner.
public static final DcMotorSimple.Direction FRONT_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
public static final DcMotorSimple.Direction BACK_LEFT_DIRECTION = DcMotorSimple.Direction.REVERSE;
public static final DcMotorSimple.Direction FRONT_RIGHT_DIRECTION = DcMotorSimple.Direction.FORWARD;
public static final DcMotorSimple.Direction BACK_RIGHT_DIRECTION = DcMotorSimple.Direction.FORWARD;
```


The Pinpoint result goes here. The zeros are the pod offsets that still need measuring:

<div class="src">robot/RobotConstants.java</div>

```java
/**
 * The two swing arm pods on the Pinpoint. UNTUNED: run the Pinpoint Tuner, then copy the numbers
 * it shows into here. To measure by hand, use inches from the robot's turning centre.
 */
public static final class Odometry {
    private Odometry() { }

    public static final GoBildaPinpointDriver.GoBildaOdometryPods POD_TYPE =
            GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_SWINGARM_POD;
    /** How far LEFT of centre the forward pod is (negative if it is on the right). MEASURE. */
    public static double X_POD_OFFSET_IN = 0.0;
    /** How far FORWARD of centre the sideways pod is (negative if it is behind). MEASURE. */
    public static double Y_POD_OFFSET_IN = 0.0;
    /** x must go up when the robot is pushed forward, y must go up when it is pushed left. CHECK. */
    public static final GoBildaPinpointDriver.EncoderDirection X_POD_DIRECTION =
            GoBildaPinpointDriver.EncoderDirection.FORWARD;
    public static final GoBildaPinpointDriver.EncoderDirection Y_POD_DIRECTION =
            GoBildaPinpointDriver.EncoderDirection.FORWARD;
}
```


The Foresight result replaces the `null` line:

<div class="src">pedro/Constants.java</div>

```java
// ===== 3. FORESIGHT TUNER: paste its code over the next line. UNTUNED =====
public static ForesightConfig foresightConfig = null;
// ===== end of Foresight block =====
```


The tuners themselves are listed in `pedro/Tuning.java`:

<div class="src">pedro/Tuning.java</div>

```java
/** Odometry pod directions and offsets. Choose SWING_ARM pods. Copy them into RobotConstants.Odometry. */
@Tuner(name = "2. Pinpoint Tuner")
public static Procedure pinpointTuner() {
    return new PinpointTuner();
}
```



## 5. Shooter Auto Tune (robot on blocks, no pollen, full battery)

**The flywheel starts as soon as you press PLAY.** It runs by itself for under 2 minutes, then shows PASS or FAIL. B aborts.

- PASS: the new gains work until the app restarts. To keep them, copy the printed block into `RobotConstants.ShooterGains`, between PASTE START and PASTE END.
- FAIL: nothing changes. Read the reason, fix it, and press A to try again.

It works on a copy of the gains, so a failed tune cannot break anything:

<div class="src">tuning/ShooterAutoTune.java</div>

```java
/** Keeps the new gains on PASS, puts the old ones back otherwise. Returns the lines to show. */
private List<String> finishTune(FlywheelTunerCore.Result result) {
    List<String> lines = new ArrayList<>();
    if (result.pass) {
        FlywheelTunerCore.apply(core.config(), ShooterGains.SHOOTER);
    } else {
        FlywheelTunerCore.apply(ShooterGains.SHOOTER, core.config());
    }
    if (result.aborted) {
        lines.add("ABORTED: nothing applied.");
        return lines;
    }

    lines.add("RESULT: " + (result.pass ? "PASS" : "FAIL: " + result.failure));
    lines.addAll(FlywheelTunerCore.table(result));
    if (result.pass) {
        lines.add("APPLIED LIVE: TeleOp uses these gains until the app restarts.");
        lines.add("NOT SAVED until you paste this block into robot/RobotConstants.java (ShooterGains):");
    } else {
        lines.add("NOT APPLIED: the robot keeps its old gains.");
    }
    lines.addAll(result.paste);
    return lines;
}
```


The tuner runs the wheel at several powers to find the feedforward, then tries different gains, then checks the result. Its settings are in `tuning/shooter/TunerSettings.java`:

<div class="src">tuning/shooter/TunerSettings.java</div>

```java
public static double[] SETPOINTS_RPM = {500.0, RobotConstants.Shooter.SHOOT_RPM};

/** No tune below this battery voltage: a sagging battery spoils the feedforward. */
public static double MIN_BATTERY_V = 11.5;
```


Whatever happens, the flywheel is switched off at the end. `finally` runs even after a crash:

<div class="src">tuning/ShooterAutoTune.java</div>

```java
} finally {
    // Runs on STOP and on a crash: never leave the flywheel powered.
    second.stop();
    first.setPower(0.0);
```



## 6. TeleOp

Check the gate, hood and flower bar positions. Then reset in the corner, drive around, and check that the turret keeps pointing at the hive.

# Changing things

| I want to... | Change |
|---|---|
| Shoot faster or slower | `RobotConstants.Shooter.SHOOT_RPM` |
| Change the idle speed | `RobotConstants.Shooter.IDLE_RPM` |
| Feed for longer | `RobotConstants.Shooter.SHOOT_TIME_S` |
| Make the last pollen go farther | `RobotConstants.Shooter.BOOST_RPM_PER_SHOT` |
| Move the gate positions | `RobotConstants.Gate.OPEN` and `CLOSED` |
| Move the flower bar positions | `RobotConstants.FlowerBar.STOWED` and `DOWN` |
| Change the starting hood position | `RobotConstants.Hood.DEFAULT_POS` |
| Rename a device | `RobotConstants.Names`, and the Driver Station |
| Swap what a button does | `handleOtherButtons()` in `TeleOpBadWolf.java` |
| Change what the auto does | The list of actions in `AutonomousGeetha.java` |
| Change auto times or positions | `RobotConstants.Auto` |
| Fix a trigger that is too sensitive | `RobotConstants.Controls.TRIGGER_HELD` |

Good values found with the D-pad or hood stick are lost when the OpMode stops. Write them into `RobotConstants.java` to keep them.

## Example: shoot faster

In `RobotConstants.java`, change the number, then build and install:

```java
public static double SHOOT_RPM = 3200.0;   // was 3120.0
```

## Example: move the gate toggle from B to A

In `TeleOpBadWolf.java`, change the button in **both** places, so a button held at PLAY does not count as a press:

```java
// in createButtons()
bButton = new Button(gamepad1.a || gamepad2.a);

// in handleOtherButtons()
if (bButton.pressed(gamepad1.a || gamepad2.a)) gateOpen = !gateOpen;
```

It would also be good to rename `bButton` to `aButton`, and to update the list of controls at the top of the file.


## Running the tests

The project has automatic tests that check the logic on a computer, without a robot. Run them after changing the code:

```bash
./gradlew :TeamCode:testDebugUnitTest
```

A test sets something up, does something, and checks the result. This one checks that shooting starts after two seconds even if the flywheel is not ready:

<div class="src">test: statemachine/ShootSequenceTest.java</div>

```java
@Test
public void staysInSpinUpWhileNotReady() {
    sequence.press(START_S);
    sequence.update(false, START_S + 0.5);
    sequence.update(false, START_S + 1.99);
    assertEquals(Phase.SPIN_UP, sequence.phase());
}

@Test
public void shootsAnywayAfterTwoSeconds() {
    sequence.press(START_S);
    sequence.update(false, START_S + 2.01);
    assertEquals(Phase.SHOOT, sequence.phase());
    assertFalse(sequence.startedAtSpeed());
}
```


If you change a number on purpose, such as the 2 seconds, a test may fail. Read it, and update it if the new behavior is what you want.


# When something goes wrong

| What you see | What to check |
|---|---|
| INIT fails and shows a name | That device is missing or misspelled in the Robot Configuration |
| "shooter encoder not reading" | The encoder cable on `shooter`, then its direction |
| "shooter2 is switched off" | Both shooter encoder cables and directions. Run Hardware Check |
| Y takes 2 seconds, then shoots weakly | The flywheel never reaches its speed. Charge the battery and run Shooter Auto Tune |
| Turret servos buzz or get hot | **Stop.** Run Turret Setup, because they may be fighting |
| Turret turns away from the hive | A turret servo direction, or the reset was done in the wrong place |
| Aim is good at first, then drifts | Run the Pinpoint Tuner. Check that the pods touch the floor |
| "no position" | The Pinpoint's cable, its name, and that it is not on I2C bus 0 |
| "OUT OF REACH" | Normal when the hive is behind the robot. Turn the robot |
| "Foresight is not tuned" at INIT | Run all three Pedro tuners, or use an auto that extends `AutoBase` |
| Auto drives to the wrong place | The start position, the alliance picked at INIT, then the Pinpoint Tuner |
| An auto is missing from the list | Delete its `@Disabled` line, then build and install |
| Robot drives strangely | Run the Mecanum Tuner and copy its directions |
| Flywheel pulses while idling | Raise `IDLE_RPM` |

## Where the messages come from

If you see a message on the Driver Station, search the project for its words. Most are in `showFaults()`, shown earlier. The position status comes from `pinpointStatus()`, and the reach message from here:

<div class="src">teleop/TeleOpBadWolf.java</div>

```java
private String aimInWords() {
    if (!robot.turret.isReachable()) return "OUT OF REACH, turn the robot";
    return robot.turret.isOnTarget() ? "on target" : "still turning";
}
```


## A checklist for finding bugs

1. Read the FAULT lines on the screen first.
2. Look at "Robot": is it in the state you expect?
3. If the state is wrong, the problem is in the buttons or the state machine.
4. If the state is right but a part does not move, the problem is in the wiring, the name, or `RobotConstants`.

To see any value while the robot runs, add a line to `showTelemetry()`:

```java
telemetry.addData("Gate toggled by B", gateOpen);
```

