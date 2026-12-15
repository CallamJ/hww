package dev.cjomaa.hww.hardware;

import dev.cjomaa.hww.commands.Command;
import dev.cjomaa.hww.hardware.controllers.VelocityControlAlgorithm;
import dev.cjomaa.hww.hardware.filters.SlewRateLimiter;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * Holds a mechanism at a speed in its own units (RPM, inches per second, ...). Build one from the
 * motor, then just set targets: {@link Hardware} runs it at the end of every loop.
 * <pre>{@code
 * VelocityControl flywheel = hardware.motor("shooter").velocityControl()
 *         .unitsPerTick(Gearing.encoder(28).rpmPerTick())   // RPM
 *         .controller(VelocityPID.builder().kP(0.0005).kV(0.00042).kS(0.03).build())
 *         .maxAcceleration(3000)                          // RPM per second
 *         .referenceVoltage(12.5)                         // output scaled against the battery
 *         .tolerance(100)
 *         .build();
 *
 * flywheel.setTarget(3000);
 * if (!flywheel.isBusy()) { ... }   // up to speed
 * }</pre>
 * Building it takes over the motor: it switches the motor to plain power ({@code RUN_WITHOUT_ENCODER})
 * and sets its power every loop. Direction comes from the motor. Nothing moves until the first
 * {@link #setTarget}. {@link #stop()} slows to 0 under control; {@link #disable()} cuts power.
 */
public final class VelocityControl implements Updatable {
    private final DoubleConsumer output;
    private final DoubleSupplier rawVelocity;
    private final double unitsPerTick;
    private final VelocityControlAlgorithm controller;
    private final double tolerance;
    private final SlewRateLimiter ramp;
    private final double referenceVolts;
    private final DoubleSupplier batteryVolts;

    private boolean enabled = true;
    private boolean hasTarget;
    private double target;
    private double command;
    private double power;

    private VelocityControl(Builder builder) {
        this.output = builder.output;
        this.rawVelocity = builder.rawVelocity;
        this.unitsPerTick = builder.unitsPerTick;
        this.controller = builder.controller;
        this.referenceVolts = builder.referenceVolts;
        this.batteryVolts = builder.batteryVolts;
        this.tolerance = builder.tolerance;
        this.ramp = builder.maxAcceleration > 0
                ? new TimedSlewRateLimiter(builder.maxAcceleration, builder.clock)
                : null;
    }

    /** Sets the speed to hold, in mechanism units. */
    public void setTarget(double target) {
        if (!hasTarget && ramp != null) {
            ramp.reset(getVelocity());
        }
        this.target = target;
        this.hasTarget = true;
    }

    /** Slows to a stop under control; the mechanism is driven toward 0. */
    public void stop() {
        setTarget(0);
    }

    /**
     * @return a command that sets the speed to {@code speed} and finishes once it's up to speed (no
     * longer {@link #isBusy()}). It requires this control. Cancelling it leaves the speed set.
     */
    public Command spinUpTo(double speed) {
        return Command.build()
                .onStart(() -> setTarget(speed))
                .doneWhen(() -> !isBusy())
                .requires(this);
    }

    /** @return a command that slows to a stop under control and finishes once stopped. It requires this control. */
    public Command spinDown() {
        return spinUpTo(0);
    }

    /** @return the speed being held; NaN before the first target. */
    public double getTarget() {
        return hasTarget ? target : Double.NaN;
    }

    /** @return the speed the controller is aiming at right now: the target, or partway there while ramping. */
    public double getCommandedVelocity() {
        return hasTarget ? command : Double.NaN;
    }

    /** @return the current speed, in mechanism units. */
    public double getVelocity() {
        return rawVelocity.getAsDouble() * unitsPerTick;
    }

    /** @return true until within the tolerance of the target. False when disabled or before the first target. */
    public boolean isBusy() {
        return enabled && hasTarget && Math.abs(target - getVelocity()) > tolerance;
    }

    /** @return the power sent on the last update. */
    public double getPower() {
        return power;
    }

    public VelocityControlAlgorithm getController() {
        return controller;
    }

    /** Stops driving the mechanism and sets its power to 0, letting it coast or brake per its zero-power behavior. */
    public void disable() {
        enabled = false;
        power = 0;
        output.accept(0);
    }

    /** Resumes holding the target, ramping from the current speed. */
    public void enable() {
        if (enabled) {
            return;
        }
        enabled = true;
        controller.reset();
        if (ramp != null) {
            ramp.reset(getVelocity());
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** {@link Hardware} calls this once per loop; call it yourself only if the control wasn't built from Hardware. */
    @Override
    public void update() {
        if (!enabled || !hasTarget) {
            return;
        }
        command = ramp != null ? ramp.compute(target) : target;
        power = BatteryMonitor.compensate(controller.calculate(command, getVelocity()),
                referenceVolts, referenceVolts > 0 ? batteryVolts.getAsDouble() : Double.NaN);
        output.accept(power);
    }

    /** A slew limiter on the control's clock, so tests can step time. */
    private static final class TimedSlewRateLimiter extends SlewRateLimiter {
        private final LongSupplier clock;

        TimedSlewRateLimiter(double rate, LongSupplier clock) {
            super(rate);
            this.clock = clock;
        }

        @Override
        protected long nanoTime() {
            return clock.getAsLong();
        }
    }

    /** Settings for a {@link VelocityControl}; start from {@code motor.velocityControl()}. */
    public static final class Builder {
        private final List<? extends Device> devices;
        private final DoubleConsumer output;
        private final DoubleSupplier rawVelocity;
        private final Runnable prepare;
        private double unitsPerTick = 1;
        private VelocityControlAlgorithm controller;
        private double tolerance = Double.NaN;
        private double maxAcceleration;
        private LongSupplier clock = System::nanoTime;
        private double referenceVolts;
        private DoubleSupplier batteryVolts;

        Builder(List<? extends Device> devices, DoubleConsumer output, DoubleSupplier rawVelocity, Runnable prepare) {
            this.devices = devices;
            this.output = output;
            this.rawVelocity = rawVelocity;
            this.prepare = prepare;
        }

        /**
         * Mechanism units per encoder tick (or per unit of the velocity source). Work it out with
         * {@link Gearing}, e.g. {@code Gearing.encoder(28).rpmPerTick()} for RPM. Defaults to 1.
         */
        public Builder unitsPerTick(double unitsPerTick) {
            if (unitsPerTick == 0 || Double.isNaN(unitsPerTick)) {
                throw new IllegalArgumentException("unitsPerTick must be non-zero");
            }
            this.unitsPerTick = unitsPerTick;
            return this;
        }

        /** The algorithm that turns target and speed into power, e.g. a {@code VelocityPID}. Required. */
        public Builder controller(VelocityControlAlgorithm controller) {
            this.controller = controller;
            return this;
        }

        /** How close to the target speed counts as up to speed, for {@link #isBusy()}. Required. */
        public Builder tolerance(double tolerance) {
            if (!(tolerance >= 0)) {
                throw new IllegalArgumentException("tolerance must be 0 or more");
            }
            this.tolerance = tolerance;
            return this;
        }

        /** Ramps target changes at up to this many units per second, for smooth spin-up and spin-down. */
        public Builder maxAcceleration(double maxAcceleration) {
            if (!(maxAcceleration > 0)) {
                throw new IllegalArgumentException("maxAcceleration must be positive");
            }
            this.maxAcceleration = maxAcceleration;
            return this;
        }

        /**
         * Scales the output against the battery: power x {@code referenceVolts} / battery voltage,
         * limited to ±1, so the mechanism behaves the same however charged the battery is, and a flywheel holds its speed as the battery drains.
         * Covers every term. It can't add voltage that isn't there: full power on a weak
         * battery stays full power. Reads {@code Hardware.getBatteryVoltage()}.
         * <p>
         * Two ways to use it:
         * <ul>
         *   <li><b>On before tuning</b> (simplest): pick any fixed value, e.g. 12, and tune as usual;
         *   the gains absorb it.</li>
         *   <li><b>Added to gains you've already tuned</b>: pass the battery voltage you tuned them
         *   at, so they behave as they did then.</li>
         * </ul>
         *
         * @param referenceVolts the battery voltage the output is scaled relative to, e.g. 12.5.
         */
        public Builder referenceVoltage(double referenceVolts) {
            if (!(referenceVolts >= 6 && referenceVolts <= 20)) {
                throw new IllegalArgumentException(
                        "referenceVoltage is a battery voltage, e.g. 12.5, not " + referenceVolts);
            }
            this.referenceVolts = referenceVolts;
            return this;
        }

        /** For tests: where the battery voltage comes from. */
        Builder batteryVoltage(DoubleSupplier batteryVolts) {
            this.batteryVolts = batteryVolts;
            return this;
        }

        /** For tests: the clock used for ramping. */
        Builder clock(LongSupplier clock) {
            this.clock = clock;
            return this;
        }

        public VelocityControl build() {
            if (controller == null) {
                throw new IllegalStateException(
                        "VelocityControl needs a controller, e.g. .controller(VelocityPID.builder()...build())");
            }
            if (Double.isNaN(tolerance)) {
                throw new IllegalStateException(
                        "VelocityControl needs a tolerance, so isBusy() knows when it's up to speed");
            }
            batteryVolts = PositionControl.batterySource(referenceVolts, batteryVolts, devices);
            Hardware owner = Device.claimForControl(devices);
            prepare.run();
            VelocityControl control = new VelocityControl(this);
            if (owner != null) {
                owner.register(control);
            }
            return control;
        }
    }
}
