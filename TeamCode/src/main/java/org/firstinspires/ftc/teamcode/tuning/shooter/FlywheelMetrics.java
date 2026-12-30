package org.firstinspires.ftc.teamcode.tuning.shooter;

import java.util.Locale;

/**
 * The arithmetic of the shooter tuner: how steady a hold was, how fast a recovery was, and the
 * feedforward line fit. Ported from team 33950 (BioHORS). FlywheelTunerCore calls it. There is no
 * hardware in here, so the tests can check it with made-up numbers.
 *
 * Every array has one entry per loop: time in seconds, speed in rpm, power from 0 to 1.
 * "from" is the first entry used and "to" is one past the last.
 */
public final class FlywheelMetrics {

    private FlywheelMetrics() {
    }

    /**
     * What the power sweep found. The model, at the reference voltage (12 V):
     *   power = kS + speed / maxTicksPerSec
     */
    public static final class Feedforward {
        /** Power that only beats friction. */
        public final double kS;
        /** Speed at full power, encoder ticks per second. */
        public final double maxTicksPerSec;
        /** How well a straight line fits, 0 to 1. Low means noise, or a slipping flywheel. */
        public final double r2;

        public Feedforward(double kS, double maxTicksPerSec, double r2) {
            this.kS = kS;
            this.maxTicksPerSec = maxTicksPerSec;
            this.r2 = r2;
        }
    }

    /**
     * Fits the feedforward from sweep points: the power sent, the battery voltage and the steady
     * speed (ticks per second) of each. Each power is scaled by volts / vRef first, because the
     * same power on a fuller battery spins the wheel faster.
     */
    public static Feedforward fitFeedforward(double[] power, double[] volts, double[] speed, double vRef) {
        int n = power.length;
        if (n < 2 || volts.length != n || speed.length != n) {
            throw new IllegalArgumentException("need at least two matching sweep points");
        }
        double[] y = new double[n];
        for (int i = 0; i < n; i++) y[i] = power[i] * volts[i] / vRef;
        double[] line = fitLine(speed, y);
        double slope = line[1];
        if (!(slope > 0)) throw new IllegalStateException("the flywheel did not speed up with power");
        return new Feedforward(Math.max(0.0, line[0]), 1.0 / slope, line[2]);
    }

    /** Least-squares line y = a + b x. Returns {a, b, r2}. */
    static double[] fitLine(double[] x, double[] y) {
        int n = x.length;
        double meanX = 0, meanY = 0;
        for (int i = 0; i < n; i++) {
            meanX += x[i] / n;
            meanY += y[i] / n;
        }
        double sxx = 0, sxy = 0, syy = 0;
        for (int i = 0; i < n; i++) {
            sxx += (x[i] - meanX) * (x[i] - meanX);
            sxy += (x[i] - meanX) * (y[i] - meanY);
            syy += (y[i] - meanY) * (y[i] - meanY);
        }
        double b = sxx == 0 ? 0 : sxy / sxx;
        double a = meanY - b * meanX;
        double r2 = (sxx == 0 || syy == 0) ? 0 : (sxy * sxy) / (sxx * syy);
        return new double[] {a, b, r2};
    }

    /** A steady hold at one target. */
    public static final class Hold {
        /** Mean of (speed - target), rpm. */
        public final double meanErrorRpm;
        /** Standard deviation of the speed, rpm. */
        public final double stdRpm;
        /** Highest minus lowest speed, rpm. */
        public final double peakToPeakRpm;
        /** Share of samples within +-window of the target, 0..1. */
        public final double inWindow;

        Hold(double meanErrorRpm, double stdRpm, double peakToPeakRpm, double inWindow) {
            this.meanErrorRpm = meanErrorRpm;
            this.stdRpm = stdRpm;
            this.peakToPeakRpm = peakToPeakRpm;
            this.inWindow = inWindow;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "mean error %+.1f rpm, std %.1f, p2p %.0f, %.0f %% in window",
                    meanErrorRpm, stdRpm, peakToPeakRpm, 100 * inWindow);
        }
    }

    /** Statistics of {@code rpm[from..to)} against {@code target}, window +-{@code windowRpm}. */
    public static Hold hold(double[] rpm, int from, int to, double target, double windowRpm) {
        int n = Math.max(0, to - from);
        if (n == 0) return new Hold(Double.NaN, Double.NaN, Double.NaN, 0.0);
        double sum = 0, sq = 0, lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        int in = 0;
        for (int i = from; i < to; i++) {
            double r = rpm[i];
            sum += r;
            sq += r * r;
            lo = Math.min(lo, r);
            hi = Math.max(hi, r);
            if (Math.abs(r - target) <= windowRpm) in++;
        }
        double mean = sum / n;
        double std = Math.sqrt(Math.max(0.0, sq / n - mean * mean));
        return new Hold(mean - target, std, hi - lo, (double) in / n);
    }

    /** A step from one speed into a target. */
    public static final class Step {
        /** Seconds from the step until first within +-band of the target (NaN: never). */
        public final double riseS;
        /** Highest speed above the target, rpm (0 if it never went over). */
        public final double overshootRpm;
        /** Seconds from the step until it stays within +-band for good (NaN: never). */
        public final double settleS;
        /** Share of samples with the power at full (>= 0.999), 0..1. */
        public final double saturated;

        Step(double riseS, double overshootRpm, double settleS, double saturated) {
            this.riseS = riseS;
            this.overshootRpm = overshootRpm;
            this.settleS = settleS;
            this.saturated = saturated;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "rise %.2f s, overshoot %.0f rpm, settle %.2f s, %.0f %% at full power",
                    riseS, overshootRpm, settleS, 100 * saturated);
        }
    }

    /**
     * The step that starts at sample {@code from} (the target changed there) and runs to
     * {@code to}. {@code bandRpm} is the "arrived" band. {@code power} may be null.
     */
    public static Step step(double[] t, double[] rpm, double[] power, int from, int to, double target, double bandRpm) {
        double t0 = t[from];
        double rise = Double.NaN;
        double over = 0.0;
        int lastOut = -1;
        int sat = 0;
        for (int i = from; i < to; i++) {
            boolean in = Math.abs(rpm[i] - target) <= bandRpm;
            if (in && Double.isNaN(rise)) rise = t[i] - t0;
            if (!in) lastOut = i;
            over = Math.max(over, rpm[i] - target);
            if (power != null && power[i] >= 0.999) sat++;
        }
        double settle;
        if (lastOut < 0) settle = 0.0;
        else if (lastOut >= to - 1) settle = Double.NaN;
        else settle = t[lastOut + 1] - t0;
        int n = Math.max(1, to - from);
        return new Step(rise, Math.max(0.0, over), settle, (double) sat / n);
    }

    /**
     * Seconds from sample {@code cutEnd} (the shot's power cut just ended) until the speed is back
     * within +-{@code windowRpm} and stays there to {@code to} (NaN: it never does).
     */
    public static double recoveryS(double[] t, double[] rpm, int cutEnd, int to, double target, double windowRpm) {
        int lastOut = -1;
        for (int i = cutEnd; i < to; i++) if (Math.abs(rpm[i] - target) > windowRpm) lastOut = i;
        if (lastOut < 0) return 0.0;
        if (lastOut >= to - 1) return Double.NaN;
        return t[lastOut + 1] - t[cutEnd];
    }

    /** Lowest speed in {@code rpm[from..to)}. */
    public static double min(double[] rpm, int from, int to) {
        double lo = Double.MAX_VALUE;
        for (int i = from; i < to; i++) lo = Math.min(lo, rpm[i]);
        return lo;
    }

    /**
     * True if the speed swings across the target by more than +-{@code amplitudeRpm} on both
     * sides at least {@code minSwings} times in {@code rpm[from..to)}: a sustained oscillation, not
     * noise inside the window.
     */
    public static boolean oscillating(double[] rpm, int from, int to, double target, double amplitudeRpm, int minSwings) {
        int swings = 0;
        int side = 0;   // +1 last seen above target + amplitude, -1 below target - amplitude
        for (int i = from; i < to; i++) {
            double e = rpm[i] - target;
            int s = e > amplitudeRpm ? 1 : e < -amplitudeRpm ? -1 : 0;
            if (s != 0 && s != side) {
                if (side != 0) swings++;
                side = s;
            }
        }
        return swings >= minSwings;
    }
}
