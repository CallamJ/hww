package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import org.firstinspires.ftc.teamcode.commands.Command;

import java.util.Collections;
import java.util.function.DoubleSupplier;

/**
 * Holds a mechanism at a position in its own units, using the hub's built-in loop
 * ({@code RUN_TO_POSITION}) on the motor's encoder. Build one from the motor, then just set targets:
 * {@link Hardware} sends them at the end of every loop.
 * <pre>{@code
 * HubPositionControl lift = hardware.motor("lift").hubPositionControl()
 *         .unitsPerTick(GoBilda.yellowJacket(312).spool(38, DistanceUnit.MM).inchesPerTick())
 *         .tolerance(0.25)
 *         .maxPower(0.8)
 *         .positionKP(5)            // optional: the hub's own gains, see below
 *         .build();
 *
 * lift.setTarget(12);
 * schedule(lift.moveTo(12));
 * }</pre>
 * The hub runs two loops: one turns the position error into a speed goal (only its P is used,
 * {@code positionKP}), and the speed loop chases that goal ({@code velocityKP/KI/KD/KF}, the same
 * gains as the hub's velocity mode). These gains are in the hub's own units, working on raw ticks
 * rather than {@code unitsPerTick}, so numbers tuned on a {@code PID} don't carry over. Unset gains
 * keep the SDK's defaults for the configured motor type, which it restores at the start of every
 * opmode. Each gain also takes a {@code DoubleSupplier} for live tuning; gains are re-sent only
 * when one changes.
 * <p>
 * Compared with {@link PositionControl}: the loop runs on the hub, so it keeps working however slow
 * the opmode loop gets, but there are no motion profiles, feedforward, gravity compensation,
 * absolute sensors, wrapping travel or motor groups. Use {@link PositionControl} for those.
 * <p>
 * Building it takes over the motor like any control: a second control on it throws, and it
 * switches the motor to plain power until the first target. Targets count from the motor's zero,
 * so {@code resetEncoder()} and {@code resetHubCount()} keep them right. A target is sent only when
 * it changes (each send is its own hub request). Nothing moves until the first {@link #setTarget}.
 * {@link #isBusy()} compares this loop's position with the target using the tolerance, which is
 * also set as the hub's own.
 */
public final class HubPositionControl implements Updatable {
    private final SmartMotor motor;
    private final DcMotorEx raw;
    private final double unitsPerTick;
    private final double tolerance;
    private final HubGains gains;
    private double maxPower;

    private double offset;
    private boolean enabled = true;
    private boolean hasTarget;
    private double target;
    private boolean running;
    private int sentTarget;
    private double sentPower = Double.NaN;

    private HubPositionControl(Builder builder) {
        this.motor = builder.motor;
        this.raw = builder.motor.getRaw();
        this.unitsPerTick = builder.unitsPerTick;
        this.tolerance = builder.tolerance;
        this.maxPower = builder.maxPower;
        this.gains = new HubGains(motor.getName(), builder.positionP,
                builder.velocityP, builder.velocityI, builder.velocityD, builder.velocityF);
    }

    /** Sets the position to move to and hold, in mechanism units. */
    public void setTarget(double target) {
        if (!Double.isFinite(target)) {
            throw new IllegalArgumentException(motor.getName() + ": target must be a number, not " + target);
        }
        this.target = target;
        this.hasTarget = true;
    }

    /** @return the position being held; NaN before the first target. */
    public double getTarget() {
        return hasTarget ? target : Double.NaN;
    }

    /**
     * @return a command that sets the target to {@code target} and finishes once there (no longer
     * {@link #isBusy()}). It requires this control. Cancelling it leaves the target set.
     */
    public Command moveTo(double target) {
        return Command.build()
                .onStart(() -> setTarget(target))
                .doneWhen(() -> !isBusy())
                .requires(this);
    }

    /** @return this loop's position, in mechanism units. */
    public double getPosition() {
        return motor.getPosition() * unitsPerTick + offset;
    }

    /** @return the target minus the position; NaN before the first target. */
    public double getError() {
        return hasTarget ? target - getPosition() : Double.NaN;
    }

    /** @return true until within the tolerance of the target. False when disabled or before the first target. */
    public boolean isBusy() {
        return enabled && hasTarget && Math.abs(target - getPosition()) > tolerance;
    }

    /** Caps the power the hub uses to get there, from 0 (exclusive) to 1. */
    public void setMaxPower(double maxPower) {
        this.maxPower = Builder.checkMaxPower(maxPower);
    }

    public double getMaxPower() {
        return maxPower;
    }

    /**
     * Declares the current position to be {@code position}, e.g. 0 at a known starting point. If a
     * target was set, the mechanism holds here instead of jumping to the old target.
     */
    public void resetPosition(double position) {
        offset += position - getPosition();
        if (hasTarget) {
            target = position;
        }
    }

    /** Stops driving the mechanism and sets its power to 0, letting it coast or brake per the motor's setting. */
    public void disable() {
        enabled = false;
        running = false;
        sentPower = Double.NaN;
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
        int sdkTarget = motor.toSdkTarget(targetTicks());
        if (!running || sdkTarget != sentTarget) {
            raw.setTargetPosition(sdkTarget);
            sentTarget = sdkTarget;
        }
        if (!running) {
            raw.setTargetPositionTolerance(toleranceTicks());
            raw.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            running = true;
        }
        if (maxPower != sentPower) {
            raw.setPower(maxPower);
            sentPower = maxPower;
        }
    }

    /** After the hub's count is reset, sends the target in the new count straight away. */
    void resendTarget() {
        if (running) {
            sentTarget = motor.toSdkTarget(targetTicks());
            raw.setTargetPosition(sentTarget);
        }
    }

    private int targetTicks() {
        return (int) Math.round((target - offset) / unitsPerTick);
    }

    private int toleranceTicks() {
        long ticks = Math.round(tolerance / Math.abs(unitsPerTick));
        return (int) Math.max(0, Math.min(65535, ticks));
    }

    /** Settings for a {@link HubPositionControl}; start from {@code motor.hubPositionControl()}. */
    public static final class Builder {
        private final SmartMotor motor;
        private double unitsPerTick = 1;
        private double tolerance = Double.NaN;
        private double maxPower = 1;
        private DoubleSupplier positionP, velocityP, velocityI, velocityD, velocityF;

        Builder(SmartMotor motor) {
            this.motor = motor;
        }

        /**
         * Mechanism units per encoder tick. Work it out with {@link Gearing}, e.g.
         * {@code GoBilda.yellowJacket(312).degreesPerTick()}. Defaults to 1 (ticks).
         */
        public Builder unitsPerTick(double unitsPerTick) {
            if (unitsPerTick == 0 || !Double.isFinite(unitsPerTick)) {
                throw new IllegalArgumentException("unitsPerTick must be non-zero");
            }
            this.unitsPerTick = unitsPerTick;
            return this;
        }

        /** How close to the target counts as there, for {@link #isBusy()} and the hub. Required. */
        public Builder tolerance(double tolerance) {
            if (!(tolerance >= 0)) {
                throw new IllegalArgumentException("tolerance must be 0 or more");
            }
            this.tolerance = tolerance;
            return this;
        }

        /** Caps the power the hub uses, from 0 (exclusive) to 1. Defaults to 1. */
        public Builder maxPower(double maxPower) {
            this.maxPower = checkMaxPower(maxPower);
            return this;
        }

        /** The hub's position gain: speed goal per tick of error, in the hub's units. */
        public Builder positionKP(double kP) { return positionKP(() -> kP); }

        public Builder positionKP(DoubleSupplier kP) { this.positionP = kP; return this; }

        /** The hub's speed-loop gains, in the hub's units (shared with its velocity mode). */
        public Builder velocityKP(double kP) { return velocityKP(() -> kP); }

        public Builder velocityKP(DoubleSupplier kP) { this.velocityP = kP; return this; }

        public Builder velocityKI(double kI) { return velocityKI(() -> kI); }

        public Builder velocityKI(DoubleSupplier kI) { this.velocityI = kI; return this; }

        public Builder velocityKD(double kD) { return velocityKD(() -> kD); }

        public Builder velocityKD(DoubleSupplier kD) { this.velocityD = kD; return this; }

        public Builder velocityKF(double kF) { return velocityKF(() -> kF); }

        public Builder velocityKF(DoubleSupplier kF) { this.velocityF = kF; return this; }

        public HubPositionControl build() {
            if (Double.isNaN(tolerance)) {
                throw new IllegalStateException("HubPositionControl needs a tolerance, so isBusy() knows when it's there");
            }
            Hardware owner = Device.claimForControl(Collections.singletonList(motor));
            motor.useRawPower();
            HubPositionControl control = new HubPositionControl(this);
            motor.setHubPositionControl(control);
            if (owner != null) {
                owner.register(control);
            }
            return control;
        }

        static double checkMaxPower(double maxPower) {
            if (!(maxPower > 0 && maxPower <= 1)) {
                throw new IllegalArgumentException("maxPower must be above 0 and at most 1, not " + maxPower);
            }
            return maxPower;
        }
    }
}
