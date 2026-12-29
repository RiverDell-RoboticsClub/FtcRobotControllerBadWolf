# **Expansion Hub**

## Devices to configure

The full list of names, types and notes is in [CONTROL-HUB-WIRING.md](CONTROL-HUB-WIRING.md). It covers
both hubs. The robot has 8 motors, which is every motor port on the two hubs together, so four of
these go here:

`frontLeft`, `frontRight`, `backLeft`, `backRight`, `intake`, `transfer`, `shooter`, `shooter2`

If one of these is on this hub, remember:

- **`shooter` and `shooter2`:** both need their encoder cables plugged in.
- **`servoLeft` and `servoRight`:** the turret needs servo power for two servos moving at once.
- **`pinpoint`:** use I2C bus 1, 2 or 3, not bus 0.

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
