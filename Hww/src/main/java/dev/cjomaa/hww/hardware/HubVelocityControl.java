package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import dev.cjomaa.hww.commands.Command;

import java.util.Collections;
import java.util.Locale;
import java.util.function.DoubleSupplier;

/**
 * Holds a mechanism at a speed in its own units, using the hub's built-in loop
 * ({@code RUN_USING_ENCODER}) on the motor's encoder. Build one from the motor, then just set
 * targets: {@link Hardware} sends them at the end of every loop.
 * <pre>{@code
 * HubVelocityControl intake = hardware.motor("intake").hubVelocityControl()
 *         .unitsPerTick(Rev.coreHex().rpmPerTick())   // RPM
 *         .tolerance(10)
 *         .kP(10).kI(3)                               // optional: the hub's own gains, see below
 *         .build();
 *
 * schedule(intake.spinUpTo(100));
 * }</pre>
 * The hub's target is a 16-bit number of ticks per second, so it can't go above
 * {@value #MAX_TICKS_PER_SECOND} ticks/s: fine for a motor's own encoder (a 6000 RPM goBILDA is
 * 2,800 ticks/s), but an 8192-count Through Bore tops out at about 240 RPM. {@link #setTarget}
 * throws past that; use {@link VelocityControl}, which corrects high speeds.
 * <p>
 * Gains (kP, kI, kD, kF) are in the hub's own units, working on raw ticks rather than
 * {@code unitsPerTick}, so numbers tuned on a {@code VelocityPID} don't carry over; kF is roughly
 * 32,767 divided by the motor's top speed in ticks/s. Unset gains keep the SDK's defaults for the
 * configured motor type, which it restores at the start of every opmode. Each gain also takes a
 * {@code DoubleSupplier} for live tuning; gains are re-sent only when one changes.
 * <p>
 * Compared with {@link VelocityControl}: the loop runs on the hub, so it keeps working however slow
 * the opmode loop gets, but there is no ramping, voltage compensation, high-speed correction or
 * motor groups. Building it takes over the motor like any control (a second control on it throws).
 * A target is sent only when it changes. Nothing moves until the first {@link #setTarget}.
 */
public final class HubVelocityControl implements Updatable {
    /** The fastest target the hub's velocity loop accepts, in encoder ticks per second. */
    public static final int MAX_TICKS_PER_SECOND = 32767;

    private final SmartMotor motor;
    private final DcMotorEx raw;
    private final double unitsPerTick;
    private final double tolerance;
    private final HubGains gains;

    private boolean enabled = true;
    private boolean hasTarget;
    private double target;
    private boolean running;
    private int sentTicks;

    private HubVelocityControl(Builder builder) {
        this.motor = builder.motor;
        this.raw = builder.motor.getRaw();
        this.unitsPerTick = builder.unitsPerTick;
        this.tolerance = builder.tolerance;
        this.gains = new HubGains(motor.getName(), null, builder.p, builder.i, builder.d, builder.f);
    }

    /**
     * Sets the speed to hold, in mechanism units.
     *
     * @throws IllegalArgumentException if that's faster than the hub accepts
     */
    public void setTarget(double target) {
        double ticks = target / unitsPerTick;
        if (!(Math.abs(ticks) <= MAX_TICKS_PER_SECOND)) {
            throw new IllegalArgumentException(String.format(Locale.US,
                    "%s: a target of %.1f is %.0f ticks/s, but the hub's velocity loop tops out at %,d ticks/s "
                            + "(about 240 RPM on an 8192-count Through Bore). Use velocityControl() for this speed.",
                    motor.getName(), target, ticks, MAX_TICKS_PER_SECOND));
        }
        this.target = target;
        this.hasTarget = true;
    }

    /** Slows to a stop under the hub's control; the mechanism is driven toward 0. */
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

    /** @return a command that slows to a stop and finishes once stopped. It requires this control. */
    public Command spinDown() {
        return spinUpTo(0);
    }

    /** @return the speed being held; NaN before the first target. */
    public double getTarget() {
        return hasTarget ? target : Double.NaN;
    }

    /** @return this loop's speed, in mechanism units. */
    public double getVelocity() {
        return motor.getVelocity() * unitsPerTick;
    }

    /** @return true until within the tolerance of the target. False when disabled or before the first target. */
    public boolean isBusy() {
        return enabled && hasTarget && Math.abs(target - getVelocity()) > tolerance;
    }

    /** Stops driving the mechanism and sets its power to 0, letting it coast or brake per the motor's setting. */
    public void disable() {
        enabled = false;
        running = false;
        raw.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        raw.setPower(0);
    }

    /** Resumes holding the target. */
    public void enable() {
        enabled = true;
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
        gains.send(raw);
        int ticks = (int) Math.round(target / unitsPerTick);
        if (!running || ticks != sentTicks) {
            raw.setVelocity(ticks);  // the SDK switches the motor to RUN_USING_ENCODER
            sentTicks = ticks;
            running = true;
        }
    }

    /** Settings for a {@link HubVelocityControl}; start from {@code motor.hubVelocityControl()}. */
    public static final class Builder {
        private final SmartMotor motor;
        private double unitsPerTick = 1;
        private double tolerance = Double.NaN;
        private DoubleSupplier p, i, d, f;

        Builder(SmartMotor motor) {
            this.motor = motor;
        }

        /**
         * Mechanism units per encoder tick, e.g. {@code Rev.coreHex().rpmPerTick()} for RPM.
         * Defaults to 1 (ticks per second).
         */
        public Builder unitsPerTick(double unitsPerTick) {
            if (unitsPerTick == 0 || !Double.isFinite(unitsPerTick)) {
                throw new IllegalArgumentException("unitsPerTick must be non-zero");
            }
            this.unitsPerTick = unitsPerTick;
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

        /** The hub's speed-loop gains, in the hub's units. */
        public Builder kP(double kP) {
            return kP(() -> kP);
        }

        public Builder kP(DoubleSupplier kP) {
            this.p = kP;
            return this;
        }

        public Builder kI(double kI) {
            return kI(() -> kI);
        }

        public Builder kI(DoubleSupplier kI) {
            this.i = kI;
            return this;
        }

        public Builder kD(double kD) {
            return kD(() -> kD);
        }

        public Builder kD(DoubleSupplier kD) {
            this.d = kD;
            return this;
        }

        /** Roughly 32,767 divided by the motor's top speed in ticks/s. */
        public Builder kF(double kF) {
            return kF(() -> kF);
        }

        public Builder kF(DoubleSupplier kF) {
            this.f = kF;
            return this;
        }

        public HubVelocityControl build() {
            if (Double.isNaN(tolerance)) {
                throw new IllegalStateException(
                        "HubVelocityControl needs a tolerance, so isBusy() knows when it's up to speed");
            }
            Hardware owner = Device.claimForControl(Collections.singletonList(motor));
            motor.useRawPower();
            HubVelocityControl control = new HubVelocityControl(this);
            if (owner != null) {
                owner.register(control);
            }
            return control;
        }
    }
}
