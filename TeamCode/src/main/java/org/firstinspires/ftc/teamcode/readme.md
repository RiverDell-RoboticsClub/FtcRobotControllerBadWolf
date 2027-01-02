# Bad Wolf robot code (team 6980)

This robot collects pollen and shoots it into the hive. A turret aims the shooter by itself.

## Where things are

| Folder or file | What is in it |
|---|---|
| `robot/RobotConstants.java` | **Start here.** Every name, speed, servo position, time and field position |
| `teleop/` | The driver program: what each button does |
| `auto/` | The autonomous programs. `AutoBase` has the actions, such as `shoot()` |
| `statemachine/` | Decides what the robot is doing now: idle, intaking, shooting, aiming |
| `subsystems/` | One file for each part: drivetrain, intake, gate, hood, turret, shooter |
| `robot/Robot.java` | Finds all the hardware and holds all the parts |
| `panels/` | The shooter numbers you can change live in Panels |
| `aim/` | The math that points the turret at the hive |
| `pedro/` | Pedro Pathing setup and its tuners |
| `tests/` | Small programs for checking the robot in the pit |
| `tuning/` | Shooter Auto Tune. `tuning/shooter/` is the complicated part: **you never need to open it** |
| `CONTROL-HUB-WIRING.md`, `EXPANSION-HUB-WIRING.md` | Device names and ports |

## I want to change...

| What | Where |
|---|---|
| A motor or servo name | `robot/RobotConstants.java`, `Names` |
| Which way a motor or servo turns | `robot/RobotConstants.java`, the `_DIRECTION` lines |
| Gate, hood or flower bar positions | `robot/RobotConstants.java`, `Gate`, `Hood`, `FlowerBar` |
| Shooting speed or idle speed | `robot/RobotConstants.java`, `Shooter`: `SHOOT_RPM`, `IDLE_RPM` |
| Auto times and positions | `robot/RobotConstants.java`, `Auto` |
| What the auto does | `auto/AutonomousGeetha.java`. Copy it to make a new auto |
| Shooter tuning numbers | `robot/RobotConstants.java`, `ShooterGains` (Shooter Auto Tune finds them) |
| Shooter numbers, live while the robot runs | Panels, http://192.168.43.1:8001. See `docs/Shooter-Tuning-Guide.pdf` |
| What a button does | `teleop/TeleOpBadWolf.java` |
| What happens while shooting | `statemachine/RobotStateMachine.java` |

Comments marked **CHECK** or **MEASURE** are guesses. Confirm them on the real robot.

## First time on the robot

Do these in order. Keep hands clear, and put the robot on blocks for steps 1, 2 and 4.

1. **Hardware Check**: shows any missing device and runs one motor at a time. Fix wrong names and directions.
2. **Turret Setup**: test the left servo alone, then the right one alone. Both must turn the turret the
   same way before you run them together. If they fight each other, press STOP right away.
3. **Pedro tuners**, on the floor with open space: 1. Mecanum, 2. Pinpoint, 3. Foresight.
   Copy the Mecanum directions into `robot/RobotConstants.java`, `Drive`, the Pinpoint
   numbers into `Odometry` in the same file, and the Foresight result into `pedro/Constants.java`.
4. **Shooter Auto Tune**: full battery, no pollen in the robot. The flywheel starts as soon as you press
   PLAY. When it says PASS, copy its numbers into `robot/RobotConstants.java`, `ShooterGains`.
5. **TeleOpBadWolf**: drive.

## Controls

Before pressing start: d-pad left picks RED, d-pad right picks BLUE.

| Button | Gamepad | What it does |
|---|---|---|
| Left stick | 1 | Drive |
| Right stick, left and right | 1 | Turn |
| Right trigger | 1 or 2 | Intake |
| Left trigger | 1 | Outtake. In MANUAL: hold to turn the whole robot to face the hive |
| Y | 1 or 2 | Spin up and shoot. Press again to cancel |
| B | 1 or 2 | Open or close the gate |
| X, hold | 1 or 2 | Reset the position (robot pushed into its corner) and center the turret |
| X, double tap | 1 or 2 | MANUAL on or off (turret locked straight ahead) |
| Left / right bumper | 1 or 2 | Nudge the turret left / right |
| D-pad left / right | 1 or 2 | Shooting speed down / up |
| D-pad down | 1 or 2 | Shooter off / on |
| D-pad up | 1 or 2 | Flower bar up / down |
| Right stick, up and down | 2 | Move the hood |
