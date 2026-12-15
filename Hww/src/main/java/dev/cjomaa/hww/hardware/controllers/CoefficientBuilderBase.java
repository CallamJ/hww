package dev.cjomaa.hww.hardware.controllers;

import dev.cjomaa.hww.hardware.filters.DataFilter;

import java.util.function.DoubleSupplier;

/**
 * Builder settings shared by {@link PID} and {@link VelocityPID}. Every gain takes either a number
 * or a {@link DoubleSupplier} for live tuning, e.g. {@code kP(() -> TurretTuning.kP)} with a static
 * field on a Panels {@code @Configurable} class.
 */
public abstract class CoefficientBuilderBase<T extends CoefficientBuilderBase<T>> {
    protected DoubleSupplier kP = () -> 0;
    protected DoubleSupplier kI = () -> 0;
    protected DoubleSupplier kD = () -> 0;
    protected Feedforward feedforward = Feedforward.NONE;
    protected double integralLimit = 1;
    protected DataFilter derivativeFilter = DataFilter.NONE;

    CoefficientBuilderBase() {
    }

    protected abstract T self();

    /** Power per unit of error. */
    public T kP(double kP) {
        return kP(() -> kP);
    }

    /** Power per unit of error × seconds. */
    public T kI(double kI) {
        return kI(() -> kI);
    }

    /** Power per unit of error change per second. */
    public T kD(double kD) {
        return kD(() -> kD);
    }

    public T kP(DoubleSupplier kP) {
        this.kP = kP;
        return self();
    }

    public T kI(DoubleSupplier kI) {
        this.kI = kI;
        return self();
    }

    public T kD(DoubleSupplier kD) {
        this.kD = kD;
        return self();
    }

    /**
     * Adds output from a model of the mechanism; see {@link Feedforward}. Calling it more than once
     * adds the terms together, e.g. {@code .feedforward(Feedforward.arm(kG)).feedforward(myTerm)}.
     */
    public T feedforward(Feedforward feedforward) {
        this.feedforward = this.feedforward == Feedforward.NONE ? feedforward : this.feedforward.plus(feedforward);
        return self();
    }

    /**
     * Smooths the rate of change of error before kD is applied, for noisy sensors such as
     * potentiometers, e.g. {@code new LowPassFilter(0.05)}. Each controller needs its own filter.
     */
    public T derivativeFilter(DataFilter derivativeFilter) {
        this.derivativeFilter = derivativeFilter;
        return self();
    }

    /** Largest power the integral term may contribute, either way. Defaults to 1. */
    public T integralLimit(double integralLimit) {
        this.integralLimit = integralLimit;
        return self();
    }
}
