package org.firstinspires.ftc.teamcode.tuning.shooter;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;

import java.lang.reflect.Proxy;
import java.util.Random;

/**
 * A pretend flywheel with the things that make a real one hard to tune: it can be slow to spin up,
 * the battery sags when it is pushed, air drag bends the speed line, and the hub reports speed in
 * steps of 20 ticks per second.
 */
final class RealisticFlywheel implements FlywheelTunerCore.Host {
    double spinUpS = 1.0;          // time constant: 63 % of the way to a new speed
    double restVolts = 13.4;
    double sagVolts = 2.0;         // how far a full-power start pulls the battery down
    double topTps = 2100;          // at 12 V without drag
    double friction = 0.045;
    double drag = 0.0;             // share of the top speed lost to air at full speed

    double slipsAboveTps = 1e9;    // the belt slips: the wheel gets no faster than this

    double power, speed, position, seconds, volts;
    private double reported, nextReport;
    private final Random random = new Random(7);

    final DcMotorEx motor = (DcMotorEx) Proxy.newProxyInstance(
            DcMotorEx.class.getClassLoader(), new Class<?>[] {DcMotorEx.class},
            (proxy, method, args) -> {
                switch (method.getName()) {
                    case "setPower": power = (Double) args[0]; return null;
                    case "getPower": return power;
                    case "getVelocity": return reported;
                    case "getCurrentPosition": return (int) position;
                    default: return null;
                }
            });

    FlywheelTunerCore newTuner() {
        volts = restVolts;
        return new FlywheelTunerCore(motor, FlywheelTunerCore.copy(ShooterGains.SHOOTER), this, "SHOOTER");
    }

    @Override public boolean keepGoing() { return true; }
    @Override public double seconds() { return seconds; }
    @Override public double volts() { return volts; }

    @Override public void loop(FlywheelTunerCore core) {
        double loopS = 0.018 + 0.006 * random.nextDouble();
        for (int i = 0; i < 10; i++) move(loopS / 10);
        seconds += loopS;
        if (seconds >= nextReport) {
            reported = 20.0 * Math.floor(speed / 20.0 + random.nextDouble());
            nextReport = seconds + 0.02;
        }
    }

    private void move(double dt) {
        // The harder the motors have to pull, the more the battery sags.
        double pull = Math.max(0, power * volts / 12.0 - speed / topTps);
        volts = restVolts - sagVolts * power * pull;
        double push = 0;
        if (power > 0) push = power * volts / 12.0 - speed / topTps;   // 0 power coasts (FLOAT)
        double share = speed / topTps;
        double lost = speed > 0 || push > friction ? friction + drag * share * share : Math.max(0, push);
        speed = Math.max(0, speed + (push - lost) * topTps * dt / spinUpS);
        if (power > 0) speed = Math.min(speed, slipsAboveTps);
        position += speed * dt;
    }
}
