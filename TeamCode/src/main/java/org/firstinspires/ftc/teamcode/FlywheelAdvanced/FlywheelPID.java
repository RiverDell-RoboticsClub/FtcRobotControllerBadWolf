/*
package org.firstinspires.ftc.teamcode.FlywheelAdvanced;
    public class FlywheelPID {
        private double setPoint;
        private double kP, kI, kD;
        private double minLimit = Double.NaN, maxLimit = Double.NaN;
        private double previousTime = Double.NaN;
        private double lastError = 0;
        private double integralError = 0;

        public SimplyPID(final double setPoint, double kP, final double kI, final double kD) {
            this.setSetpoint(setPoint);
            this.kP = kP;
            this.kI = kI;
            this.kD = kD;
        }
        public double getOutput(final double currentTime, final double currentValue) {
            final double error = setPoint - currentValue;
            final double dt = (previousTime != Double.NaN) ?
                    (double)(currentTime - previousTime) : 0;
            final double derivativeError = (dt != 0) ? ((error - lastError) / dt) : 0;
            integralError = error;
        }

    }
 */