package dev.cjomaa.hww.hardware.controllers;

import dev.cjomaa.hww.hardware.filters.DataFilter;

import java.util.function.DoubleSupplier;

/**
 * Position control: output = kP·error + integral + kD·(error change per second)
 * + kS·sign(error) + feedforward.
 * <p>
 * kS is the power needed to overcome friction and get moving, applied toward the target. Within
 * the {@link Builder#deadband(double) deadband} only the feedforward is applied (so a lift still
 * holds against gravity) and the integral stops building; set one whenever you use kS, or kS will
 * flip back and forth at the target. See {@link BasePIDController} for how time and the integral
 * are handled.
 * <p>
 * Usually you hand this to a {@code PositionControl}, which works in mechanism units and decides
 * when the mechanism has arrived. To use it directly:
 * <pre>{@code
 * PID armPID = PID.builder()
 *         .kP(0.02).kD(0.001).kS(0.05)
 *         .feedforward(Feedforward.arm(0.15))
 *         .deadband(0.5)
 *         .build();
 * motor.setPower(armPID.calculate(targetDegrees, currentDegrees));
 * }</pre>
 */
public class PID extends BasePIDController implements PositionControlAlgorithm {
    private final DoubleSupplier kS;
    private final double deadband;
    private final double period;
    private final double wrapHysteresis;
    private double previousError;
    private boolean hasPreviousError;

    protected PID(DoubleSupplier kP, DoubleSupplier kI, DoubleSupplier kD, DoubleSupplier kS,
                  Feedforward feedforward, double integralLimit, DataFilter derivativeFilter,
                  double deadband, double period, double wrapHysteresis) {
        super(kP, kI, kD, feedforward, integralLimit, derivativeFilter);
        this.kS = kS;
        this.deadband = deadband;
        this.period = period;
        this.wrapHysteresis = wrapHysteresis;
    }

    @Override
    public double calculate(double target, double measured) {
        double error = wrap(target - measured);
        return step(target, measured, error, kS.getAsDouble() * Math.signum(error), deadband);
    }

    @Override
    public void reset() {
        super.reset();
        hasPreviousError = false;
    }

    /**
     * For continuous positions: the error the short way round, except near half a turn, where it
     * keeps last loop's direction unless the other way is shorter by more than the margin.
     */
    private double wrap(double error) {
        if (period <= 0) {
            return error;
        }
        double wrapped = error - period * Math.floor((error + period / 2) / period);
        if (hasPreviousError && wrapped != 0 && Math.signum(wrapped) != Math.signum(previousError)) {
            double otherWay = wrapped - Math.signum(wrapped) * period;
            if (Math.abs(otherWay) <= Math.abs(wrapped) + wrapHysteresis) {
                wrapped = otherWay;
            }
        }
        previousError = wrapped;
        hasPreviousError = true;
        return wrapped;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder extends CoefficientBuilderBase<Builder> {
        private DoubleSupplier kS = () -> 0;
        private double deadband;
        private double period;
        private double wrapHysteresis = Double.NaN;

        private Builder() {
        }

        @Override
        protected Builder self() {
            return this;
        }

        /** Power to overcome friction, applied toward the target while outside the deadband. */
        public Builder kS(double kS) {
            return kS(() -> kS);
        }

        public Builder kS(DoubleSupplier kS) {
            this.kS = kS;
            return this;
        }

        /**
         * Within this distance of the target, stop correcting: only the feedforward is applied.
         * Defaults to 0. Keep it at or below the tolerance you use to decide the mechanism has arrived.
         */
        public Builder deadband(double deadband) {
            this.deadband = deadband;
            return this;
        }

        /**
         * Treats positions as degrees that repeat every 360, so the controller takes the short way
         * round: from 170 to -170 it moves 20, not 340. Near half a turn it keeps going the way it was
         * going unless the other way is shorter by more than a margin (10 degrees by default; see
         * {@link #hysteresis}), so a noisy sensor can't flip it back and forth. Useful for drivetrain
         * heading; for a mechanism, {@code PositionControl} with {@code Travel.continuous()} does this.
         */
        public Builder continuous() {
            return continuous(360);
        }

        /** {@link #continuous()} for positions that repeat every {@code period}, e.g. {@code 2 * Math.PI}. */
        public Builder continuous(double period) {
            if (!(period > 0)) {
                throw new IllegalArgumentException("period must be positive");
            }
            this.period = period;
            return this;
        }

        /**
         * With {@link #continuous}: how much shorter the other way round must be before switching to
         * it near half a turn, in position units. Defaults to 1/36 of the period; 0 always takes the
         * strictly shortest way.
         */
        public Builder hysteresis(double margin) {
            if (!(margin >= 0)) {
                throw new IllegalArgumentException("margin must be 0 or more");
            }
            this.wrapHysteresis = margin;
            return this;
        }

        public PID build() {
            if (!Double.isNaN(wrapHysteresis) && period <= 0) {
                throw new IllegalStateException("hysteresis only applies with continuous()");
            }
            double margin = Double.isNaN(wrapHysteresis) ? period / 36 : wrapHysteresis;
            return new PID(kP, kI, kD, kS, feedforward, integralLimit, derivativeFilter, deadband, period, margin);
        }
    }
}
