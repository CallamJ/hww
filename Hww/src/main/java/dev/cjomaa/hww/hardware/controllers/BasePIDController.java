package dev.cjomaa.hww.hardware.controllers;

import dev.cjomaa.hww.hardware.filters.DataFilter;

import java.util.function.DoubleSupplier;

/**
 * Shared PID calculations for {@link PID} and {@link VelocityPID}. Each step uses elapsed seconds to
 * accumulate {@code kI * error * dt} and compute the derivative from the rate of change of error. The
 * integral contribution is limited to ±{@code integralLimit} (default 1). An optional filter smooths the
 * error rate before multiplication by {@code kD}.
 * <p>
 * The first step after construction or {@link #reset()} applies only proportional, static, and feedforward
 * terms. Calls less than 0.1 ms apart do not advance the integral or derivative. After a longer gap, the
 * integral advances by at most 0.1 s of error, so a pause between calls can't fill it in one step. The mechanism
 * control evaluates arrival using its own tolerance.
 */
public abstract class BasePIDController {
    static final double SAME_LOOP_SECONDS = 1e-4;
    private static final double MAX_INTEGRAL_SECONDS = 0.1;

    private final DoubleSupplier kP, kI, kD;
    private final Feedforward feedforward;
    private final double integralLimit;
    private final DataFilter derivativeFilter;

    private double integral;
    private double lastError;
    private long lastTimeNanos;
    private boolean hasLastSample;

    protected double result, pResult, iResult, dResult, sResult, fResult;

    protected BasePIDController(DoubleSupplier kP, DoubleSupplier kI, DoubleSupplier kD,
                                Feedforward feedforward, double integralLimit, DataFilter derivativeFilter) {
        this.kP = kP;
        this.kI = kI;
        this.kD = kD;
        this.feedforward = feedforward == null ? Feedforward.NONE : feedforward;
        this.integralLimit = Math.abs(integralLimit);
        this.derivativeFilter = derivativeFilter == null ? DataFilter.NONE : derivativeFilter;
    }

    /**
     * Clears accumulated error and sample history. Reset before resuming control after a pause or manual
     * movement.
     */
    public void reset() {
        integral = 0;
        lastError = 0;
        hasLastSample = false;
        derivativeFilter.reset();
    }

    /**
     * Runs one control step.
     *
     * @param error      target minus measured, adjusted by the subclass if needed (e.g. wrapped)
     * @param staticTerm extra power toward the target outside the deadband (PID's kS)
     * @param deadband   within this distance of the target, only the feedforward is applied
     * @return the output, also available from {@link #result()}
     */
    protected double step(double target, double measured, double error, double staticTerm, double deadband) {
        long now = nanoTime();
        double dt = hasLastSample ? (now - lastTimeNanos) / 1e9 : 0;
        boolean timeElapsed = hasLastSample && dt >= SAME_LOOP_SECONDS;
        boolean active = Math.abs(error) > deadband;

        double p = 0, i = 0, d = 0, s = 0;
        if (active) {
            p = kP.getAsDouble() * error;
            if (timeElapsed) {
                double integralSeconds = Math.min(dt, MAX_INTEGRAL_SECONDS);
                integral = clamp(integral + kI.getAsDouble() * error * integralSeconds, integralLimit);
                d = kD.getAsDouble() * derivativeFilter.compute((error - lastError) / dt);
            } else if (hasLastSample) {
                d = dResult;
            }
            i = integral;
            s = staticTerm;
        }
        double f = feedforward.calculate(target, measured);

        if (!hasLastSample || timeElapsed) {
            lastError = error;
            lastTimeNanos = now;
        }
        hasLastSample = true;

        pResult = p;
        iResult = i;
        dResult = d;
        sResult = s;
        fResult = f;
        result = p + i + d + s + f;
        return result;
    }

    /** Returns the time used to calculate the interval between samples. Tests can override the clock. */
    protected long nanoTime() {
        return System.nanoTime();
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    /** @return the output from the last step. */
    public double result() {
        return result;
    }

    public double pResult() {
        return pResult;
    }

    public double iResult() {
        return iResult;
    }

    public double dResult() {
        return dResult;
    }

    /** @return the static-friction term from the last step (always 0 for {@link VelocityPID}). */
    public double sResult() {
        return sResult;
    }

    /** @return the feedforward term from the last step. */
    public double fResult() {
        return fResult;
    }
}
