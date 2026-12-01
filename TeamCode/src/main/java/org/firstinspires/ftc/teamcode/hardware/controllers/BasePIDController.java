package org.firstinspires.ftc.teamcode.hardware.controllers;

import org.firstinspires.ftc.teamcode.hardware.filters.DataFilter;

import java.util.function.DoubleSupplier;

/**
 * The PID maths shared by {@link PID} and {@link VelocityPID}.
 * <p>
 * Time is measured between calls in seconds, so gains don't depend on loop speed: the integral
 * builds up kI × error × seconds, and the derivative is kD × change in error per second. The first
 * call after construction or {@link #reset()} has no previous sample, so it applies only the
 * proportional, static and feedforward terms. The integral is clamped to ±integralLimit (default
 * 1, a full motor power). An optional filter smooths the rate of change of error before kD is
 * applied, for noisy sensors such as potentiometers. Calling twice within 0.1 ms counts as the
 * same loop: the integral and derivative aren't advanced.
 * <p>
 * Whether the mechanism has arrived is decided by whatever uses the controller, e.g.
 * {@code PositionControl.isBusy()}, not here.
 */
public abstract class BasePIDController {
    private static final double SAME_LOOP_SECONDS = 1e-4;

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
     * Forgets the integral and the previous sample. Call it when control resumes after a pause,
     * or after the mechanism was moved by something else, so old error doesn't kick the output.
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
                integral = clamp(integral + kI.getAsDouble() * error * dt, integralLimit);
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

    /** Current time; overridable so the timing maths can be tested without sleeping. */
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
