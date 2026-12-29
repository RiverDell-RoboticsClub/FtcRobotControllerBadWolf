---
title: Bad Wolf Robot Code Guide
subtitle: What changed in the rebuild, and how all of the code works
author: FTC Team 6980, Bad Wolf
date: December 29, 2026
---

# Start here

This guide explains the whole robot program for the rebuilt robot. You do not need to know the old code. Read the first three chapters to understand the robot, and use the rest when you need it.

**What the robot does:** it collects pollen, holds it behind a gate, and shoots it into our hive. A turret keeps the shooter pointed at the hive while the robot drives.

**The idea behind the code:** every loop, the drivers' buttons go into two *state machines*. A state machine is a list of things the robot can be doing, plus rules for moving between them. The state machines tell the mechanisms what to do.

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

## Before the first match: what is still a guess

The code was built and tested on a computer. **It has not run on the robot.** These values are starting guesses, so check them in the order given in the chapter "First time on the robot".

- Which way every motor and servo turns
- Gate, hood and flower bar positions (from the old robot)
- Shooter gains (from team 33950's robot, which was tuned with one shooter motor)
- Odometry pod offsets (still zero)
- The robot's width, and the distance from its center to its back (33950's numbers)
- That the shooter motors turn the flywheel 1:1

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
| Autonomous | Commented out, used `sleep()` | A step-by-step state machine |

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

## How to reset the position

The auto aim only works if the robot knows where it is. If the turret points at the wrong place:

1. Drive into the alliance's reset corner. For RED, the robot's back is flat on the left wall (seen from the audience) and its left side is flat on the far wall. BLUE is the opposite corner, turned around.
2. Hold X for half a second. The turret centers, then starts aiming again.

TeleOp always starts by assuming the robot is in that corner, so **reset after auto**.

## When auto aim is not working

- Shots land a little to one side: use the bumpers.
- The aim is completely wrong: reset with X.
- Still wrong, or the Pinpoint has failed: double tap X for MANUAL. The turret locks forward. If the robot still knows its position, hold left trigger and it turns itself to the hive. If the screen shows a position fault, aim by driving.

# How the code is organized

Everything is in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`.

| Folder | What is in it | How often you will open it |
|---|---|---|
| `config/` | Every name, speed and position | **Often** |
| `teleop/` | What each button does | **Often** |
| `auto/` | The autonomous | **Often** |
| `statemachine/` | Decides what the robot is doing | Sometimes |
| `subsystems/` | One file for each mechanism | Sometimes |
| `robot/` | Finds the hardware, holds all the parts | Rarely |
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

```java
if (bButton.pressed(gamepad1.b || gamepad2.b)) gateOpen = !gateOpen;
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

Rules that always apply:

- Y again, outtake, or a broken shooter encoder cancels shooting.
- If B has the gate toggled open, it stays open in every state.
- D-pad down turns the shooter off and cancels shooting. Pressing Y turns it back on.

The choice of state is one short method:

```java
public static RobotState nextState(ShootSequence.Phase phase, boolean intake, boolean outtake) {
    if (phase == ShootSequence.Phase.SHOOT) return RobotState.SHOOTING;
    if (phase == ShootSequence.Phase.SPIN_UP) return RobotState.SPINNING_UP;
    if (outtake) return RobotState.OUTTAKING;
    if (intake) return RobotState.INTAKING;
    return RobotState.IDLE;
}
```

# The Y shoot sequence

File: `statemachine/ShootSequence.java`. One press shoots everything, up to about four pollen.

1. **Spin up.** The flywheel goes from idle to 3120 rpm. The gate stays closed.
2. **Shoot.** Once the flywheel is at speed (or after 2 seconds, whichever is first), the gate opens and the intake and transfer feed at full power for 1.8 seconds.
3. **Stop.** The gate closes and the flywheel goes back to idle.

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

# The turret and auto aim

Files: `subsystems/Turret.java` moves the servos. `statemachine/TurretStateMachine.java` decides where to point.

## The gears

Each servo's 40 tooth gear turns a 15 tooth gear on a shared axle. A 21 tooth gear on that axle turns the 45 tooth turret gear.

```text
(40 / 15) x (21 / 45) = 1.2444 turret degrees for every servo degree
```

## Why it cannot aim all the way round

The gears can turn the full circle, but the servos cannot. A REV servo turns about 270 degrees, and 270 x 1.2444 = 336 degrees of turret. That is **168 degrees each way**, which leaves 24 degrees straight behind the robot that it cannot reach.

<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 270" width="100%" font-family="Helvetica, Arial, sans-serif" font-size="14">
<circle cx="360" cy="135" r="100" fill="#e9f7ec" stroke="#4a7"/>
<path d="M360 135L339.2 232.8A100 100 0 0 0 380.8 232.8Z" fill="#f3b6b6" stroke="#b44"/>
<rect x="330" y="105" width="60" height="60" rx="6" fill="#fff" stroke="#456"/><path d="M360 135V48" stroke="#234" stroke-width="3"/><path d="M360 38L352 54H368Z" fill="#234"/>
<text x="360" y="22" text-anchor="middle">front, 0 degrees</text><text x="248" y="139" text-anchor="end">left is positive, to +168</text><text x="472" y="139">right is negative, to -168</text><text x="395" y="250">cannot reach: 24 degrees behind</text>
</svg>

When the hive is behind the robot, the turret waits at its limit and the screen says "OUT OF REACH, turn the robot".

## The turret's states

| State | When | What it does |
|---|---|---|
| TRACKING | We know where we are | Points at our hive every loop |
| HOLDING | The Pinpoint is missing or not ready | Keeps the last aim |
| LOCKED_FORWARD | MANUAL (double tap X) | Points straight ahead |
| RESETTING | Just after an X reset | Points straight ahead for 0.9 s |

## How it finds the angle

1. The Pinpoint gives the robot's position and heading.
2. `FieldTargets` gives the position of our hive. The hive has a north and a south cell, and the code picks the one on the robot's half of the field.
3. The direction from the robot to that cell, minus the robot's heading, is the turret angle.
4. The bumper nudge is added.

The field uses inches from the center. X points toward the BLUE side, Y points away from the audience, and turning left makes the heading bigger.

## Two servos on one axle

Both servos always get the same position. If one is set to the wrong direction they push against each other, get hot and can break. Shooter motors have a check for this, but **servos cannot tell us**, so always use the Turret Setup OpMode after working on the turret.

Servos also cannot say where they are. "On target" is an estimate from how fast the turret should move.

# The shooter

Files: `subsystems/ShooterController.java` and `subsystems/SecondShooterMotor.java`. The gains are in `config/ShooterGains.java`.

The encoder on `shooter` measures the flywheel. Every loop the controller compares that with the target and sets the power. `shooter2` gets the same power, because both motors turn the same wheel.

| Piece | What it does |
|---|---|
| Feedforward (kF, kS) | The power that should hold this speed, corrected for battery voltage |
| kP | Adds power when the wheel is too slow |
| kI | Fixes a small error that stays |
| kD | Calms it down so it does not bounce |
| Bang-bang | Full power when far below the target, so it recovers quickly |

## Safety checks

- **Encoder fault:** the motor is being pushed but the encoder says it is not turning, or is turning backwards. Y stops working until the OpMode restarts. Check the `shooter` encoder cable.
- **Second motor fault:** the two motors are turning opposite ways, or the wheel is stuck or not being measured. `shooter2` is switched off so nothing burns. Check both encoder cables and directions.
- Both faults stay on until you press INIT again, even if the cause was only a jam.
- The code never drives the flywheel backwards. To slow down, it coasts.

## The 100 rpm idle

This is very slow for this motor: its encoder can only measure in steps of about 43 rpm. The wheel may pulse instead of turning smoothly. If it does, raise `IDLE_RPM`. Team 33950 uses 500. A faster idle also makes spinning up quicker.

A wheel this slow is also easy to jam. If pollen reaches it while it idles (for example B left the gate open while intaking), a safety check can switch the shooter off until you press INIT again. Keep the gate closed until you shoot.

## The shot table

`aim/ShotTable.java` can set the hood and the speed from the distance to the hive. It is **turned off**, because the hood positions have not been measured and a wrong one drives the hood into its end stop. To turn it on:

1. Measure the servo position at the hood's steepest and flattest angles, and put them in `RobotConstants.Hood`.
2. Set `SHOT_TABLE_ENABLED = true`.
3. Shoot from several distances and correct the table. Its numbers come from 33950's simulation.

# The other mechanisms

| File | What it does |
|---|---|
| `Drivetrain.java` | Mixes drive, strafe and turn into four wheel powers. If one goes over full power, all four shrink together so the direction stays right. Limited to 60% while the flower bar is down |
| `Intake.java`, `Transfer.java` | Four commands each: intake, outtake, feed the shooter, stop |
| `Gate.java` | Open or closed. Starts closed |
| `Hood.java` | Moves smoothly to a position. Starts at 0.7 |
| `FlowerBar.java` | One servo, up or down. Starts up |
| `MotionProfile.java`, `ProfiledServo.java` | Make a servo speed up and slow down instead of slamming |
| `Robot.java` | Finds every motor and servo by name and holds all the parts above |

# Autonomous

File: `auto/AutonomousGeetha.java`. **Place the robot facing the hive.** The turret stays straight ahead in auto.

| Step | What it does | Time |
|---|---|---|
| SHOOT | The same sequence as the Y button | Up to 3.8 s |
| PAUSE | Stand still | 0.5 s |
| STRAFE_LEFT | Strafe left at half power | 0.4 s |
| BACK_UP | Drive back at half power | 0.7 s |
| STRAFE_LEFT_AGAIN | Strafe left at half power | 0.8 s |
| DONE | Everything off | |

The path and times come from our old auto. The rebuilt robot will not move the same distance in the same time, so **retime them on the field**. The times are at the top of the file. If the shooter has a fault, it skips shooting and still drives.

Later, Pedro Pathing can replace these timed moves with real paths. `Constants.createFollower()` is ready for that once all three Pedro tuners are done.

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

# First time on the robot

Do these in order. Each one depends on the one before.

**Safety:** the gate, hood, flower bar and turret move as soon as you press INIT in TeleOp or auto. Do steps 1 and 2 first, and keep hands clear.

## 1. Hardware Check (robot on blocks)

Shows every device as OK or MISSING. Pick a motor with the D-pad and hold A to run it forward. Wheels must roll the robot forward, the intake must pull in, and **each** shooter motor must throw pollen out when run alone. If one is wrong, change its `_DIRECTION` in `RobotConstants.java`.

## 2. Turret Setup (hands and wires clear)

1. Point the turret straight ahead by hand, then press PLAY. The left servo powers on.
2. Press D-pad left. The turret must turn **left**.
3. Press A to go back to center, then B for the right servo only. D-pad left must turn it left again.
4. Only then press Y for both together.

If a servo turns the wrong way, change `LEFT_DIRECTION` or `RIGHT_DIRECTION` in `RobotConstants.Turret`. If the turret does not point forward at center, lift the gears apart and mesh them again.

## 3. Measure the robot

Put the robot's width and the distance from its center to its back into `RobotConstants.Field`. The X reset uses them.

## 4. Pedro tuners (on the floor, with space)

Run them in order from Pedro's tuning page. After each one, copy the result, then build and install again.

| Tuner | Copy the result into |
|---|---|
| 1. Mecanum Tuner | The four directions in `RobotConstants.Drive` |
| 2. Pinpoint Tuner (choose SWING_ARM) | The marked block in `pedro/Constants.java` |
| 3. Foresight Tuner | The marked line in `pedro/Constants.java` |

Auto aim needs the first two. The third is only for autonomous paths.

## 5. Shooter Auto Tune (robot on blocks, no pollen, full battery)

**The flywheel starts as soon as you press PLAY.** It runs by itself for under 2 minutes, then shows PASS or FAIL. B aborts.

- PASS: the new gains work until the app restarts. To keep them, copy the printed block into `config/ShooterGains.java` between PASTE START and PASTE END.
- FAIL: nothing changes. Read the reason, fix it, and press A to try again.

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
| Change the auto | The times and steps in `AutonomousGeetha.java` |

Good values found with the D-pad or hood stick are lost when the OpMode stops. Write them into `RobotConstants.java` to keep them.

## Running the tests

The project has automatic tests that check the logic on a computer, without a robot. Run them after changing the code:

```bash
./gradlew :TeamCode:testDebugUnitTest
```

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
| Robot drives strangely | Run the Mecanum Tuner and copy its directions |
| Flywheel pulses while idling | Raise `IDLE_RPM` |
