package org.firstinspires.ftc.teamcode.hardware.controllers;

import java.util.function.DoubleSupplier;

/**
 * Output a controller adds from what it knows about the mechanism, rather than from error: holding
 * a lift up against gravity, or the power a flywheel needs to spin at a given speed. Pass one to a
 * controller builder's {@code feedforward(...)}. For velocity control, {@code kV(...)} and
 * {@code kS(...)} on {@link VelocityPID.Builder} set up {@link #velocity} for you.
 * <p>
 * Write your own as a lambda of {@code (target, measured) -> power}, and combine them with
 * {@link #plus(Feedforward)}.
 */
@FunctionalInterface
public interface Feedforward {
    Feedforward NONE = (target, measured) -> 0;

    /**
     * @param target   the controller's target (position or velocity)
     * @param measured the current measured position or velocity
     * @return power to add to the controller's output
     */
    double calculate(double target, double measured);

    default Feedforward plus(Feedforward other) {
        return (target, measured) -> calculate(target, measured) + other.calculate(target, measured);
    }

    /** A constant power, e.g. holding a lift or slide up against gravity. */
    static Feedforward constant(double kG) {
        return constant(() -> kG);
    }

    /** A constant power that can be tuned live. */
    static Feedforward constant(DoubleSupplier kG) {
        return (target, measured) -> kG.getAsDouble();
    }

    /**
     * Gravity on a rotating arm: {@code kG * cos(angle)}, strongest when level. The measured
     * position must be the arm's angle in degrees with 0 = horizontal; otherwise write your own,
     * e.g. {@code (t, m) -> kG * Math.cos(Math.toRadians(m / TICKS_PER_DEGREE + OFFSET))}.
     */
    static Feedforward arm(double kG) {
        return arm(() -> kG);
    }

    /** {@link #arm(double)} with a gain that can be tuned live. */
    static Feedforward arm(DoubleSupplier kG) {
        return (target, measured) -> kG.getAsDouble() * Math.cos(Math.toRadians(measured));
    }

    /**
     * Velocity feedforward for flywheels and other speed-controlled mechanisms:
     * {@code kV * target + kS * sign(target)}. kV is power per unit of speed; kS is the power
     * needed to overcome friction and start turning.
     */
    static Feedforward velocity(double kV, double kS) {
        return velocity(() -> kV, () -> kS);
    }

    /** {@link #velocity(double, double)} with gains that can be tuned live. */
    static Feedforward velocity(DoubleSupplier kV, DoubleSupplier kS) {
        return (target, measured) -> kV.getAsDouble() * target + kS.getAsDouble() * Math.signum(target);
    }
}
