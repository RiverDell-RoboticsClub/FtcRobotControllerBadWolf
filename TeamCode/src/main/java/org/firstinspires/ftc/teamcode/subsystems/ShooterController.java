package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import java.util.function.DoubleSupplier;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterSafety;

/**
 * Holds the flywheel at a target speed. Ported from team 33950 (BioHORS).
 *
 * How to use it: setTargetRpm(), setShooterOn(true), then call update() once every loop.
 * isAtTarget() says when the wheel is up to speed. The gains are in RobotConstants.ShooterGains.
 *
 * Each loop the motor power comes from one of two places:
 *   Far from the target: "bang-bang". Full power if too slow, no power if too fast.
 *   Near the target: feedforward (the power this speed should need) plus PID (fixes what is left).
 *
 * Only "shooter" has its encoder read. "shooter2" copies its power (see SecondShooterMotor).
 *
 * If the motor is pushed hard but the encoder reads nothing, or reads backwards, encoderFault()
 * turns true and stays true until the OpMode is restarted. The PID is then switched off, because
 * it would keep adding power for a speed it can never see.
 */
public class ShooterController {

    /** The settings for one flywheel. They are read every loop, so changes take effect at once. */
    public static class Config {
        public String label;

        /** Encoder ticks for one turn of the FLYWHEEL. */
        public double ticksPerRev;

        // Feedback gains.
        public double kP;
        public double kI;
        public double kD;
        /** Multiplies the feedforward. 1.0 trusts ffReferenceMaxTicksPerSec exactly. */
        public double kF;
        /** Extra power that only overcomes friction. 0 = off. */
        public double kS;
        /** The most the integral may build up to, in rpm x seconds. */
        public double integralLimit;

        // Smoothing.
        /** Closer to 1 = smoother, slower derivative. */
        public double derivativeAlpha;
        /** 1 = use the raw speed. Lower = smoother but later. */
        public double rpmFilterAlpha;
        /** 1 = no power smoothing. Lower = gentler power changes. */
        public double powerSmoothingAlpha;

        public double targetRpm;
        /** Within this many rpm of the target counts as "at target". */
        public double rpmTolerance;

        /** Measured top speed: encoder ticks per second at full power, at this battery voltage. */
        public double ffReferenceVoltage;
        public double ffReferenceMaxTicksPerSec;

        /** Keep false: reverse power on a spinning flywheel only heats the motor. */
        public boolean allowReverse;

        /** Bang-bang starts this many rpm away from the target. 0 = never. */
        public double bangBangRpm;
        /** No bang-bang below this target: at a slow speed full power would overshoot. */
        public double bangBangMinTargetRpm;

        /**
         * Different gains for different target speeds, slowest first. Between two speeds the gain
         * slides from one to the other. NaN means "use the plain kP, kI or kD above".
         * Slow speeds need softer gains, because the encoder reads in steps of about 43 rpm.
         * Null = always use the plain gains.
         */
        public double[] gainScheduleRpm;
        public double[] gainScheduleKp;
        public double[] gainScheduleKi;
        public double[] gainScheduleKd;
    }

    /** Smaller power changes are not sent, because every send to the hub takes loop time. */
    private static final double POWER_WRITE_EPSILON = 0.002;
    /** Used if the battery reading is missing. */
    private static final double FALLBACK_VOLTS = 11.0;

    private final Config config;
    private final DcMotorEx motor;
    private DoubleSupplier volts;
    private SecondShooterMotor secondMotor; // null when there is only one motor
    private final DoubleSupplier clock;   // seconds
    private double lastUpdateS;

    private boolean shooterOn = false;
    private double targetRpm;
    private double currentRpm = 0.0;
    private double lastRpm = 0.0;
    private double integralSum = 0.0;
    private double derivative = 0.0;
    private boolean bangBang = false;
    /** Going into or out of bang-bang must happen at once, or the wheel overshoots. */
    private boolean skipSmoothing = false;
    private double lastAppliedPower = 0.0;
    private double lastWrittenPower = Double.NaN; // NaN = nothing sent yet

    private double encoderSilentS = 0.0;
    private double encoderBackwardS = 0.0;
    private boolean encoderFault = false;
    private boolean encoderReversed = false;

    /** Set the motor's direction before this. {@code volts} gives the battery voltage. */
    public ShooterController(Config config, DcMotorEx motor, DoubleSupplier volts) {
        this(config, motor, volts, () -> System.nanoTime() / 1e9);
    }

    /** The tuner gives its own clock, so its tests can run on pretend time. */
    public ShooterController(Config config, DcMotorEx motor, DoubleSupplier volts, DoubleSupplier clock) {
        this.clock = clock;
        this.config = config;
        this.motor = motor;
        this.volts = volts;
        this.targetRpm = config.targetRpm;

        // We do our own speed control, so the hub's must be off. The encoder can still be read.
        motor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT); // coast, do not brake the wheel
        lastUpdateS = clock.getAsDouble();
    }

    /** Change where the battery voltage comes from (used by the tuner). */
    public void setVoltageSource(DoubleSupplier source) {
        volts = source;
    }

    /** Add the second motor on the same wheel. It gets this motor's power every loop. */
    public void setSecondMotor(SecondShooterMotor second) {
        secondMotor = second;
    }

    /** True when the second motor was switched off for fighting this one. */
    public boolean secondMotorFault() {
        return secondMotor != null && secondMotor.fault();
    }

    public void setTargetRpm(double rpm) {
        if (rpm != targetRpm) {
            // What the PID learned at the old speed is wrong for the new one.
            integralSum = 0.0;
            derivative = 0.0;
        }
        targetRpm = rpm;
    }

    public double getTargetRpm() {
        return targetRpm;
    }

    public void setShooterOn(boolean on) {
        shooterOn = on;
    }

    public boolean isShooterOn() {
        return shooterOn;
    }

    public boolean isAtTarget() {
        return Math.abs(targetRpm - currentRpm) <= config.rpmTolerance;
    }

    public double getCurrentRpm() {
        return currentRpm;
    }

    public double getLastAppliedPower() {
        return lastAppliedPower;
    }

    /** True once the encoder looked dead or backwards. Stays true until the OpMode restarts. */
    public boolean encoderFault() {
        return encoderFault;
    }

    /** True when the fault was a backwards encoder (check the motor direction and wiring). */
    public boolean encoderReversed() {
        return encoderReversed;
    }

    /** Call once per loop: reads the speed, works out the power and sends it. */
    public void update() {
        double now = clock.getAsDouble();
        double dt = now - lastUpdateS;
        if (dt <= 0) dt = 1e-3; // never divide by zero
        lastUpdateS = now;

        double measuredRpm = motor.getVelocity() * 60.0 / config.ticksPerRev;
        currentRpm = config.rpmFilterAlpha * measuredRpm + (1.0 - config.rpmFilterAlpha) * currentRpm;
        checkEncoder(measuredRpm, dt);

        double power = smooth(choosePower(dt));
        writePower(power, dt);
        lastAppliedPower = power;
    }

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

    private boolean useBangBang(double error) {
        return shooterOn && !encoderFault && config.bangBangRpm > 0
                && targetRpm > 0 && targetRpm >= config.bangBangMinTargetRpm
                && Math.abs(error) > config.bangBangRpm;
    }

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

    private double batteryVolts() {
        double reading = volts == null ? 0.0 : volts.getAsDouble();
        return reading > 1e-3 ? reading : FALLBACK_VOLTS;
    }

    private double smooth(double power) {
        if (skipSmoothing) return power;
        double smoothed = config.powerSmoothingAlpha * power
                + (1.0 - config.powerSmoothingAlpha) * lastAppliedPower;
        // Finish at a real zero instead of a tiny leftover power.
        if (power == 0.0 && Math.abs(smoothed) < POWER_WRITE_EPSILON) return 0.0;
        return smoothed;
    }

    private void writePower(double power, double dt) {
        boolean first = Double.isNaN(lastWrittenPower);
        boolean changed = Math.abs(power - lastWrittenPower) >= POWER_WRITE_EPSILON;
        boolean stopping = power == 0.0 && lastWrittenPower != 0.0;
        if (first || changed || stopping) {
            motor.setPower(power);
            lastWrittenPower = power;
        }
        if (secondMotor != null) secondMotor.update(lastWrittenPower, dt);
    }

    private double gainAt(double[] table, double plainGain) {
        return scheduledGain(config.gainScheduleRpm, table, plainGain, targetRpm);
    }

    /**
     * Looks up a gain for a target speed. Between two speeds it slides from one gain to the other;
     * past either end it keeps the end gain. With no table it returns {@code plainGain}.
     */
    public static double scheduledGain(double[] rpms, double[] table, double plainGain, double rpm) {
        if (rpms == null || table == null || rpms.length == 0 || table.length != rpms.length) return plainGain;
        if (rpm <= rpms[0]) return entry(table, 0, plainGain);
        for (int i = 1; i < rpms.length; i++) {
            if (rpm <= rpms[i]) {
                double fraction = (rpm - rpms[i - 1]) / Math.max(1e-9, rpms[i] - rpms[i - 1]);
                double before = entry(table, i - 1, plainGain);
                double after = entry(table, i, plainGain);
                return before + fraction * (after - before);
            }
        }
        return entry(table, table.length - 1, plainGain);
    }

    private static double entry(double[] table, int i, double plainGain) {
        return Double.isNaN(table[i]) ? plainGain : table[i];
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
