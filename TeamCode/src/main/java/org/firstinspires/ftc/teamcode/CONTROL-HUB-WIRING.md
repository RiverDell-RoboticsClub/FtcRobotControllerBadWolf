# **Control Hub**

## Devices to configure

This list covers the whole robot: both hubs together. Add each device to the Robot Configuration on
the Driver Station with exactly this name. Capital letters and underscores count. The names live in
`config/RobotConstants.java`, in `Names`.

| Name             | Type in the Robot Configuration   | What it is                        | Encoder cable? | Notes |
|------------------|-----------------------------------|-----------------------------------|----------------|-------|
| `frontLeft`      | Motor (pick the real motor type)  | Front left wheel                  | Not used       | |
| `frontRight`     | Motor (pick the real motor type)  | Front right wheel                 | Not used       | |
| `backLeft`       | Motor (pick the real motor type)  | Back left wheel                   | Not used       | |
| `backRight`      | Motor (pick the real motor type)  | Back right wheel                  | Not used       | |
| `intake`         | Motor (pick the real motor type)  | Pulls pollen in                   | Not used       | |
| `transfer`       | Motor (pick the real motor type)  | Moves pollen up to the shooter    | Not used       | |
| `shooter`        | Motor (pick the real motor type)  | First flywheel motor              | **REQUIRED**   | The code measures flywheel speed here |
| `shooter2`       | Motor (pick the real motor type)  | Second motor on the same flywheel | **REQUIRED**   | The code checks this motor against the first |
| `servoLeft`      | Servo                             | Turret, left servo                | ########       | Moves together with `servoRight` |
| `servoRight`     | Servo                             | Turret, right servo               | ########       | Moves together with `servoLeft` |
| `pollenHood`     | Servo                             | Shooter hood                      | ########       | |
| `gate_pollen`    | Servo                             | Gate in front of the shooter      | ########       | |
| `flower_servo_1` | Servo                             | Flower bar                        | ########       | |
| `pinpoint`       | goBILDA Pinpoint Odometry Computer | Tracks the robot's position      | ########       | I2C, on any bus except 0. The two swingarm pods plug into the Pinpoint, not the hub |

Things to know before wiring:

- **Shooter encoders:** plug in the encoder cable for both `shooter` and `shooter2`.
- **Turret servos:** set both to angular (not continuous) mode, and do not run either one as a CR Servo.
  They need enough servo power for two servos moving at once. If the turret is weak or the servos
  cut out, power them from a REV Servo Power Module.
- **Pinpoint:** I2C bus 0 is used by the hub's own `imu`, so use bus 1, 2 or 3.

## Port table

Fill this in when the robot is wired. The code only uses the names, so any port of the right type works.

| Port          | Device | Configured Name | Encoder? | Notes |
|---------------|--------|-----------------|----------|-------|
| Motor-0       |        |                 |          |       |
| Motor-1       |        |                 |          |       |
| Motor-2       |        |                 |          |       |
| Motor-3       |        |                 |          |       |
| #######       | ###### | ############### | ######## | ##### |
| Servo - 0     |        |                 | ######## |       |
| Servo - 1     |        |                 | ######## |       |
| Servo - 2     |        |                 | ######## |       |
| Servo - 3     |        |                 | ######## |       |
| Servo - 4     |        |                 | ######## |       |
| Servo - 5     |        |                 | ######## |       |
| #######       | ###### | ############### | ######## | ##### |
| I2C - 0       | imu    | imu             | ######## |       |
| I2C - 1       |        |                 | ######## |       |
| I2C - 2       |        |                 | ######## |       |
| I2C - 3       |        |                 | ######## |       |
| #######       | ###### | ############### | ######## | ##### |
| Digital - 0-1 |        |                 | ######## |       |
| Digital - 2-3 |        |                 | ######## |       |
| Digital - 4-5 |        |                 | ######## |       |
| Digital - 6-7 |        |                 | ######## |       |
| #######       | ###### | ############### | ######## | ##### |
| Analog - 0-1  |        |                 | ######## |       |
| Analog - 2-3  |        |                 | ######## |       |
