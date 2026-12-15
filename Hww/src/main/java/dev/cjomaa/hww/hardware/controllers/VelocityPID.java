package dev.cjomaa.hww.hardware.controllers;

import dev.cjomaa.hww.hardware.filters.DataFilter;

import java.util.function.DoubleSupplier;

/**
 * Velocity control: output = kP·error + integral + kD·(error change per second)
 * + kV·target + kS·sign(target) + feedforward. Most of the power usually comes from kV.
 * The loop always runs; see {@link BasePIDController} for how time and the integral are handled.
 * <p>
 * Usually you hand this to a {@code VelocityControl}, which works in mechanism units and decides
 * when the mechanism is up to speed. To use it directly:
 * <pre>{@code
 * VelocityPID flywheel = VelocityPID.builder()
 *         .kP(0.0005).kV(0.00042).kS(0.03)
 *         .build();
 * motor.setPower(flywheel.calculate(targetTicksPerSec, motor.getVelocity()));
 * }</pre>
 */
public class VelocityPID extends BasePIDController implements VelocityControlAlgorithm {
    private double lastPosition;
    private long lastPositionNanos;
    private boolean hasLastPosition;
    private double currentVelocity;

    protected VelocityPID(DoubleSupplier kP, DoubleSupplier kI, DoubleSupplier kD,
                          Feedforward feedforward, double integralLimit, DataFilter derivativeFilter) {
        super(kP, kI, kD, feedforward, integralLimit, derivativeFilter);
    }

    /** Use when you have a velocity measurement, e.g. {@code motor.getVelocity()}. */
    @Override
    public double calculate(double targetVelocity, double measuredVelocity) {
        currentVelocity = measuredVelocity;
        return step(targetVelocity, measuredVelocity, targetVelocity - measuredVelocity, 0, 0);
    }

    /**
     * Use when you only have a position, e.g. a potentiometer: velocity is estimated from the
     * change in position per second between calls. The first call after construction or
     * {@link #reset()} assumes the mechanism is stopped.
     */
    public double calculateFromPosition(double targetVelocity, double position) {
        long now = nanoTime();
        if (hasLastPosition) {
            double dt = (now - lastPositionNanos) / 1e9;
            if (dt > 0) {
                currentVelocity = (position - lastPosition) / dt;
            }
        } else {
            currentVelocity = 0;
        }
        lastPosition = position;
        lastPositionNanos = now;
        hasLastPosition = true;
        return step(targetVelocity, currentVelocity, targetVelocity - currentVelocity, 0, 0);
    }

    /** @return the velocity used in the last step, measured or estimated. */
    public double getCurrentVelocity() {
        return currentVelocity;
    }

    /** Also forgets the last position used by {@link #calculateFromPosition}. */
    @Override
    public void reset() {
        super.reset();
        hasLastPosition = false;
        currentVelocity = 0;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder extends CoefficientBuilderBase<Builder> {
        private DoubleSupplier kV = () -> 0;
        private DoubleSupplier kS = () -> 0;

        private Builder() {
        }

        @Override
        protected Builder self() {
            return this;
        }

        /** Power per unit of target speed, e.g. per tick per second. */
        public Builder kV(double kV) {
            return kV(() -> kV);
        }

        public Builder kV(DoubleSupplier kV) {
            this.kV = kV;
            return this;
        }

        /** Power to overcome friction, applied in the direction of the target speed. */
        public Builder kS(double kS) {
            return kS(() -> kS);
        }

        public Builder kS(DoubleSupplier kS) {
            this.kS = kS;
            return this;
        }

        public VelocityPID build() {
            return new VelocityPID(kP, kI, kD, Feedforward.velocity(kV, kS).plus(feedforward), integralLimit,
                    derivativeFilter);
        }
    }
}
