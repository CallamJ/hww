package dev.cjomaa.hww.hardware;

import dev.cjomaa.hww.commands.Command;
import dev.cjomaa.hww.hardware.controllers.PositionControlAlgorithm;
import dev.cjomaa.hww.hardware.controllers.TrapezoidProfile;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.DoubleUnaryOperator;
import java.util.function.LongSupplier;

/**
 * Drives a mechanism to a position in its own units (degrees, inches, ...). Build one from the
 * motor, then just set targets: {@link Hardware} runs it at the end of every loop.
 * <pre>{@code
 * PositionControl turret = hardware.motor("turret").positionControl()
 *         .unitsPerTick(Gearing.encoder(288).degreesPerTick())
 *         .controller(PID.builder().kP(0.01).kD(0.0004).kS(0.05).deadband(0.5).build())
 *         .travel(Travel.wrapped(-270, 270))
 *         .tolerance(1)
 *         .build();
 *
 * turret.setTarget(90);
 * if (!turret.isBusy()) { ... }
 * }</pre>
 * Building it takes over the motor: it switches the motor to plain power ({@code RUN_WITHOUT_ENCODER})
 * and sets its power every loop. Direction comes from the motor ({@code motor.setDirection(...)}),
 * which flips both the power and the encoder. The control starts moving toward its first
 * {@link #setTarget} at the end of the loop, including during INIT. For manual operation use
 * {@link #setManualPower}, then {@link #holdCurrentPosition} when the driver lets go.
 * <p>
 * With {@link Builder#profile(double, double)}, the target moves smoothly toward the goal at
 * limited speed and acceleration, and the controller follows it; {@link Builder#kV} and
 * {@link Builder#kA} add power for the planned speed and acceleration.
 * <p>
 * <b>Two sensors.</b> With {@link Builder#absolute}, the control also reads an absolute sensor (a
 * potentiometer or {@link AnalogEncoder}) told its own scale, alongside the one it steers by. It
 * takes its starting position from the absolute sensor, so there's no homing, and with a time
 * constant it keeps pulling toward it, correcting slips and backlash while steering by the smooth
 * quadrature:
 * <pre>{@code
 * PositionControl arm = hub.motor(1).positionControl()
 *         .unitsPerTick(Melonbotics.encoder().stage(20, 60).degreesPerTick())         // quadrature -> arm
 *         .absolute(absolute, Gearing.encoder(360).stage(20, 60).degreesPerTick())    // absolute -> arm
 *         .startNear(45)                                                              // middle of travel
 *         ...
 * }</pre>
 */
public final class PositionControl implements Updatable {
    private final DoubleConsumer output;
    private final DoubleSupplier rawPosition;
    private final double unitsPerTick;
    private final PositionControlAlgorithm controller;
    private final Travel travel;
    private final double tolerance;
    private final double maxVelocity, maxAcceleration;
    private final DoubleSupplier kV, kA;
    private final LongSupplier clock;
    private final double referenceVolts;
    private final DoubleSupplier batteryVolts;

    private double offset;
    private final FusedPosition fused;
    private boolean enabled = true;
    private boolean hasTarget;
    private double manualPower = Double.NaN;
    private double requested = Double.NaN;
    private double target;
    private TrapezoidProfile profile;
    private long profileStartNanos;
    private double profileShift;
    private double power;

    private PositionControl(Builder builder) {
        this.output = builder.output;
        this.rawPosition = builder.rawPosition;
        this.unitsPerTick = builder.unitsPerTick;
        this.controller = builder.controller;
        this.referenceVolts = builder.referenceVolts;
        this.batteryVolts = builder.batteryVolts;
        this.travel = builder.travel;
        this.tolerance = builder.tolerance;
        this.maxVelocity = builder.maxVelocity;
        this.maxAcceleration = builder.maxAcceleration;
        this.kV = builder.kV;
        this.kA = builder.kA;
        this.clock = builder.clock;
        if (builder.absolute == null) {
            this.fused = null;
        } else {
            DoubleSupplier raw = builder.rawPosition;
            double scale = builder.unitsPerTick;
            this.fused = new FusedPosition(() -> raw.getAsDouble() * scale, builder.absolute,
                    builder.absoluteTimeConstant, builder.clock).startNear(builder.startReference);
        }
    }

    /**
     * Sets where to go, in mechanism units. The {@link Travel} decides the actual position (e.g. the
     * short way round, or the equivalent angle inside the limits). Setting the same target again,
     * e.g. every loop, changes nothing. After manual power, even the old target starts a fresh move.
     */
    public void setTarget(double target) {
        if (hasTarget && target == requested) {
            return;
        }
        double position = getPosition();
        if (isManual()) {
            manualPower = Double.NaN;
            controller.reset();
        }
        this.requested = target;
        this.target = travel.chooseTarget(target, position, hasTarget ? this.target : Double.NaN);
        this.hasTarget = true;
        if (isProfiled()) {
            TrapezoidProfile.State start = isProfileRunning()
                    ? currentSetpoint()
                    : new TrapezoidProfile.State(position, 0, 0);
            startProfile(start.getPosition(), start.getVelocity());
        }
    }

    /** @return the position being driven to, after {@link Travel}, or NaN without a target (including manual). */
    public double getTarget() {
        return hasTarget ? target : Double.NaN;
    }

    /**
     * @return a command that sets the target and waits for arrival. It requires this control.
     * Cancelling it leaves the target set. Direct manual power pauses the wait until there's
     * a new target or hold. Schedule {@link #manualPower} to interrupt the move instead.
     */
    public Command moveTo(double target) {
        return Command.build()
                .onStart(() -> setTarget(target))
                .doneWhen(() -> !isManual() && !isBusy())
                .requires(this);
    }

    /**
     * Replaces the target with direct power until the next target, hold or disable. Applied at
     * the end of each loop, limited to ±1, without PID, feedforward, profiling or voltage scaling.
     * At a clamped or wrapped limit, power can only move back in. Ignored while disabled.
     * To interrupt a scheduled move, schedule {@link #manualPower} instead.
     *
     * @throws IllegalArgumentException if the power is NaN or infinite
     */
    public void setManualPower(double power) {
        if (enabled) {
            manualPower = checkedManualPower(power);
            hasTarget = false;
            profile = null;
        }
    }

    static double checkedManualPower(double power) {
        if (!Double.isFinite(power)) {
            throw new IllegalArgumentException("Manual power must be finite, got " + power);
        }
        return Math.max(-1, Math.min(1, power));
    }

    /** @return whether direct power is selected, including a request for zero power. */
    public boolean isManual() {
        return !Double.isNaN(manualPower);
    }

    /**
     * Holds this loop's measured position (limited to the travel range) without changing zero.
     * Drops any profile and starts the controller fresh. Call once when the driver lets go.
     *
     * @throws IllegalStateException if the reading is NaN or infinite, after cutting power
     */
    public void holdCurrentPosition() {
        double position = getPosition();
        if (!Double.isFinite(position)) {
            disable();
            throw new IllegalStateException("Can't hold position without a finite position reading");
        }
        holdAt(travel.limitPosition(position));
    }

    private void holdAt(double position) {
        manualPower = Double.NaN;
        controller.reset();
        profile = null;
        requested = Double.NaN;
        target = position;
        hasTarget = true;
    }

    /**
     * Requires this control, reads power every loop and holds the position when the command ends.
     * Runs until interrupted, e.g. {@code arm.manualPower(() -> -gamepad2.leftStickY).until(...)}.
     */
    public Command manualPower(DoubleSupplier power) {
        return Command.build()
                .onUpdate(() -> setManualPower(power.getAsDouble()))
                .onEnd(interrupted -> {
                    if (isManual()) holdCurrentPosition();
                })
                .requires(this);
    }

    /** @return the current position, in mechanism units. */
    public double getPosition() {
        return fused != null ? fused.get() : rawPosition.getAsDouble() * unitsPerTick + offset;
    }

    /**
     * @return how far the absolute sensor disagreed with the one steered by at the last reading,
     * before correcting, in mechanism units; NaN without {@link Builder#absolute}. Hovering near 0 is
     * healthy; a gap that grows as the mechanism moves means one of the two scales is off; sudden jumps are slips.
     */
    public double getAbsoluteDisagreement() {
        return fused != null ? fused.getDisagreement() : Double.NaN;
    }

    /** @return target minus position, the short way round for continuous travel, or 0 without a target. */
    public double getError() {
        return hasTarget ? travel.error(target, getPosition()) : 0;
    }

    /**
     * @return true while the mechanism is still moving to its target: the profile hasn't finished,
     * or it's further than the tolerance away. False when disabled, manual or without a target.
     */
    public boolean isBusy() {
        if (!enabled || !hasTarget) {
            return false;
        }
        return isProfileRunning() || Math.abs(getError()) > tolerance;
    }

    /**
     * @return where the controller is currently aiming: the profile's moving setpoint, or the target
     * itself (stopped) without a profile.
     */
    public TrapezoidProfile.State getSetpoint() {
        if (isProfiled() && profile != null) {
            return currentSetpoint();
        }
        return new TrapezoidProfile.State(getTarget(), 0, 0);
    }

    /** @return the power sent on the last update. */
    public double getPower() {
        return power;
    }

    public PositionControlAlgorithm getController() {
        return controller;
    }

    /**
     * Declares the current position to be {@code position}, e.g. 0 at a known starting point. If a
     * target or manual power was set, the mechanism holds here. Not available
     * with {@link Builder#absolute}, where the absolute sensor decides where zero is.
     */
    public void resetPosition(double position) {
        if (fused != null) {
            throw new IllegalStateException(
                    "This control takes its position from its absolute sensor; calibrate that sensor's offset instead");
        }
        offset += position - getPosition();
        if (hasTarget || isManual()) {
            holdAt(position);
        } else {
            controller.reset();
        }
    }

    /** Cuts power immediately. Keeps a position target for {@link #enable()}, but drops manual power. */
    public void disable() {
        enabled = false;
        manualPower = Double.NaN;
        profile = null;
        power = 0;
        output.accept(0);
    }

    /** Resumes driving toward the target, starting fresh from where the mechanism is now. */
    public void enable() {
        if (enabled) {
            return;
        }
        enabled = true;
        controller.reset();
        if (hasTarget && isProfiled()) {
            startProfile(getPosition(), 0);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** {@link Hardware} calls this once per loop; call it yourself only if the control wasn't built from Hardware. */
    @Override
    public void update() {
        if (isManual()) {
            power = travel.manualPower(manualPower, getPosition());
            output.accept(power);
            return;
        }
        if (!enabled || !hasTarget) {
            return;
        }
        double position = getPosition();
        if (travel.isContinuous()) {
            // Re-pick the short way only if the mechanism ended up well over half a turn from the
            // target, and remember it, so sensor noise near half a turn can't flip the direction.
            double anchored = travel.reanchor(target, position);
            if (anchored != target) {
                profileShift += anchored - target;
                target = anchored;
            }
        }
        double aim = target;
        double feedforward = 0;
        if (isProfiled() && profile != null) {
            TrapezoidProfile.State setpoint = currentSetpoint();
            aim = setpoint.getPosition();
            feedforward = kV.getAsDouble() * setpoint.getVelocity() + kA.getAsDouble() * setpoint.getAcceleration();
        }
        power = BatteryMonitor.compensate(controller.calculate(aim, position) + feedforward,
                referenceVolts, referenceVolts > 0 ? batteryVolts.getAsDouble() : Double.NaN);
        output.accept(power);
    }

    private boolean isProfiled() {
        return maxVelocity > 0;
    }

    private boolean isProfileRunning() {
        return isProfiled() && profile != null && !profile.isFinished(elapsedSeconds());
    }

    private TrapezoidProfile.State currentSetpoint() {
        TrapezoidProfile.State state = profile.sample(elapsedSeconds());
        return profileShift == 0 ? state
                : new TrapezoidProfile.State(state.getPosition() + profileShift, state.getVelocity(),
                        state.getAcceleration());
    }

    private void startProfile(double startPosition, double startVelocity) {
        profile = new TrapezoidProfile(maxVelocity, maxAcceleration, startPosition, startVelocity, target);
        profileStartNanos = clock.getAsLong();
        profileShift = 0;
    }

    private double elapsedSeconds() {
        return (clock.getAsLong() - profileStartNanos) / 1e9;
    }

    /**
     * Where a control with voltage compensation reads the battery: the supplier given for tests, or
     * the {@link Hardware} its device came from. Checked before the device is claimed, so a refusal
     * leaves it free.
     */
    static DoubleSupplier batterySource(double referenceVolts, DoubleSupplier given, List<? extends Device> devices) {
        if (referenceVolts <= 0 || given != null) {
            return given;
        }
        Hardware owner = Device.ownerOf(devices);
        if (owner == null) {
            throw new IllegalStateException(
                    "referenceVoltage reads the battery through Hardware, so the device must come from hardware or a hub");
        }
        owner.getBatteryVoltage(); // starts the periodic reads
        return owner::getBatteryVoltage;
    }

    /** Settings for a {@link PositionControl}; start from {@code motor.positionControl()}. */
    public static final class Builder {
        private final List<? extends Device> devices;
        private final DoubleConsumer output;
        private final DoubleSupplier rawPosition;
        private final Runnable prepare;
        private double unitsPerTick = 1;
        private PositionControlAlgorithm controller;
        private Travel travel = Travel.free();
        private double tolerance = Double.NaN;
        private double maxVelocity, maxAcceleration;
        private DoubleSupplier kV, kA;
        private LongSupplier clock = System::nanoTime;
        private double referenceVolts;
        private DoubleSupplier batteryVolts;
        private DoubleUnaryOperator absolute;
        private double absoluteTimeConstant = Double.POSITIVE_INFINITY;
        private double startReference;
        private boolean startNearSet;

        Builder(List<? extends Device> devices, DoubleConsumer output, DoubleSupplier rawPosition, Runnable prepare) {
            this.devices = devices;
            this.output = output;
            this.rawPosition = rawPosition;
            this.prepare = prepare;
        }

        /**
         * Mechanism units per encoder tick (or per unit of the position source). Work it out with
         * {@link Gearing}, e.g. {@code Gearing.encoder(28).gearbox(19.2).stage(20, 60).degreesPerTick()}. Defaults to 1.
         */
        public Builder unitsPerTick(double unitsPerTick) {
            if (unitsPerTick == 0 || Double.isNaN(unitsPerTick)) {
                throw new IllegalArgumentException("unitsPerTick must be non-zero");
            }
            this.unitsPerTick = unitsPerTick;
            return this;
        }

        /** The algorithm that turns target and position into power, e.g. a {@code PID}. Required. */
        public Builder controller(PositionControlAlgorithm controller) {
            this.controller = controller;
            return this;
        }

        /** How the mechanism may move; see {@link Travel}. Defaults to {@link Travel#free()}. */
        public Builder travel(Travel travel) {
            this.travel = travel;
            return this;
        }

        /** How close counts as arrived, for {@link #isBusy()}, in mechanism units. Required. */
        public Builder tolerance(double tolerance) {
            if (!(tolerance >= 0)) {
                throw new IllegalArgumentException("tolerance must be 0 or more");
            }
            this.tolerance = tolerance;
            return this;
        }

        /** Moves the target smoothly at up to {@code maxVelocity} and {@code maxAcceleration}, in units per second (squared). */
        public Builder profile(double maxVelocity, double maxAcceleration) {
            if (!(maxVelocity > 0) || !(maxAcceleration > 0)) {
                throw new IllegalArgumentException("maxVelocity and maxAcceleration must be positive");
            }
            this.maxVelocity = maxVelocity;
            this.maxAcceleration = maxAcceleration;
            return this;
        }

        /** Power per unit/second of planned speed along the profile. Needs {@link #profile}. */
        public Builder kV(double kV) {
            return kV(() -> kV);
        }

        public Builder kV(DoubleSupplier kV) {
            this.kV = kV;
            return this;
        }

        /** Power per unit/second² of planned acceleration along the profile. Needs {@link #profile}. */
        public Builder kA(double kA) {
            return kA(() -> kA);
        }

        public Builder kA(DoubleSupplier kA) {
            this.kA = kA;
            return this;
        }

        /**
         * Adds an absolute encoder, told its own scale like the sensor this control steers by: how
         * far the mechanism moves per encoder degree, e.g.
         * {@code Gearing.encoder(360).stage(20, 60).degreesPerTick()}. The control takes its starting
         * position from it (matched to {@link #startNear}, so its 0/360 seam never matters) and then
         * steers by its main sensor. Only the start comes from it; add a time constant to keep
         * correcting.
         */
        public Builder absolute(AnalogEncoder encoder, double unitsPerDegree) {
            return absolute(encoder, unitsPerDegree, Double.POSITIVE_INFINITY);
        }

        /**
         * Like {@link #absolute(AnalogEncoder, double)}, and keeps pulling toward the absolute
         * encoder, correcting slips and backlash over about {@code timeConstantSeconds} (shorter fixes
         * them faster but lets more of its noise through; 0.5-2 s is typical).
         */
        public Builder absolute(AnalogEncoder encoder, double unitsPerDegree, double timeConstantSeconds) {
            requireScale(unitsPerDegree, "unitsPerDegree");
            this.absolute = estimate -> unitsPerDegree * encoder.getAngleNear(estimate / unitsPerDegree);
            return absoluteTimeConstant(timeConstantSeconds);
        }

        /**
         * Adds an absolute sensor that doesn't wrap, such as a potentiometer ({@code pot::getAngle}),
         * scaled into mechanism units by {@code unitsPerUnit}. Only the starting position comes from it.
         */
        public Builder absolute(DoubleSupplier source, double unitsPerUnit) {
            return absolute(source, unitsPerUnit, Double.POSITIVE_INFINITY);
        }

        /** Like {@link #absolute(DoubleSupplier, double)}, and keeps correcting over about {@code timeConstantSeconds}. */
        public Builder absolute(DoubleSupplier source, double unitsPerUnit, double timeConstantSeconds) {
            requireScale(unitsPerUnit, "unitsPerUnit");
            this.absolute = estimate -> unitsPerUnit * source.getAsDouble();
            return absoluteTimeConstant(timeConstantSeconds);
        }

        /**
         * The middle of the mechanism's travel, in mechanism units (default 0). An absolute encoder
         * repeats every turn, so its first reading is taken as the position closest to this. Needs
         * {@link #absolute}. Geared, one encoder turn covers less of the mechanism (120° through
         * 20 -> 60), so the true starting position must be within half that of this value.
         */
        public Builder startNear(double reference) {
            this.startReference = reference;
            this.startNearSet = true;
            return this;
        }

        private Builder absoluteTimeConstant(double timeConstantSeconds) {
            if (!(timeConstantSeconds > 0)) {
                throw new IllegalArgumentException(
                        "timeConstantSeconds must be positive (Double.POSITIVE_INFINITY for the start only)");
            }
            this.absoluteTimeConstant = timeConstantSeconds;
            return this;
        }

        private static void requireScale(double scale, String name) {
            if (scale == 0 || Double.isNaN(scale) || Double.isInfinite(scale)) {
                throw new IllegalArgumentException(name + " must be non-zero");
            }
        }

        /**
         * Scales the output against the battery: power x {@code referenceVolts} / battery voltage,
         * limited to ±1, so the mechanism behaves the same however charged the battery is.
         * Covers every term (PID, feedforward, {@link #kV}, {@link #kA}). It can't add voltage that isn't there: full power on a weak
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

        /** For tests: the clock used for profile timing. */
        Builder clock(LongSupplier clock) {
            this.clock = clock;
            return this;
        }

        public PositionControl build() {
            if (controller == null) {
                throw new IllegalStateException(
                        "PositionControl needs a controller, e.g. .controller(PID.builder()...build())");
            }
            if (Double.isNaN(tolerance)) {
                throw new IllegalStateException(
                        "PositionControl needs a tolerance, so isBusy() knows when it has arrived");
            }
            if ((kV != null || kA != null) && maxVelocity <= 0) {
                throw new IllegalStateException(
                        "kV and kA only apply with a profile; add .profile(maxVelocity, maxAcceleration)");
            }
            if (kV == null) kV = () -> 0;
            if (kA == null) kA = () -> 0;
            if (startNearSet && absolute == null) {
                throw new IllegalStateException("startNear only applies with an absolute sensor; add .absolute(...)");
            }
            batteryVolts = batterySource(referenceVolts, batteryVolts, devices);
            Hardware owner = Device.claimForControl(devices);
            prepare.run();
            PositionControl control = new PositionControl(this);
            if (owner != null) {
                owner.register(control);
            }
            return control;
        }
    }
}
