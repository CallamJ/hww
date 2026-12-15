package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotor.RunMode;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Rotation;
import dev.cjomaa.hww.utilities.Direction;

import java.util.Collections;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * An FTC motor with cached position and velocity readings. Use {@link #setPower(double)} for
 * direct power control, or {@link #hubPositionControl()} and {@link #hubVelocityControl()} to
 * run a closed loop on the hub.
 * <pre>{@code
 * SmartMotor lift = hardware.motor("lift");
 * lift.setDirection(Direction.REVERSE);
 * lift.setBrake(true);
 * lift.setPower(0.5);
 * lift.getPosition();      // ticks from this motor's zero
 * lift.resetEncoder();     // zero here, in software
 * }</pre>
 * Readings follow the motor's direction. Velocities above 32,767 ticks/s, which the hub sends
 * wrapped (an 8192-count Through Bore above about 240 RPM), are corrected.
 * <p>
 * {@link #resetEncoder()} zeroes in software: the hub's count is untouched, the motor keeps
 * running, and a {@linkplain Hardware#encoder(String) separate encoder} on this port never notices.
 * {@link #resetHubCount()} zeroes the count on the hub itself, which lasts until the hub loses
 * power.
 * <p>
 * {@link #getRaw()} is the SDK motor, for libraries and anything not covered here. It counts from
 * the hub's zero, not this motor's, and a reset done through it isn't seen here.
 */
public class SmartMotor extends Device implements WrappedDevice<DcMotorEx> {

    private final DcMotorEx motor;

    // Counts are kept as a "continuous count": the hub's raw count (before the SDK applies the
    // motor's direction and type) plus `shift`, which takes in the old count at each firmware
    // reset, so the continuous count never jumps. Every software zero on this port (this motor's,
    // its view's, a separate encoder's) is a position in it.
    private final HardwareCache<Integer> rawPosition;
    private final HardwareCache<Double> rawVelocity;
    private final VelocityUnwrapper unwrapper = new VelocityUnwrapper(System::nanoTime);
    private final LongSupplier loop;
    private int shift;
    private int zero;
    // A firmware reset shows in readings from the next loop on (until then the bulk cache still
    // holds the old count), so its count joins `shift` once that loop's readings arrive.
    private boolean hubResetPending;
    private int hubResetFrom;
    private long hubResetLoop;
    private final SmartEncoder encoder;
    private SmartEncoder separateEncoder;
    private HubPositionControl hubPositionControl;

    SmartMotor(DcMotorEx motor, String name) {
        this(motor, name, null);
    }

    /** @param loop counts loops (cache refreshes); null for its {@link Hardware}'s. */
    SmartMotor(DcMotorEx motor, String name, LongSupplier loop) {
        super(name);
        this.motor = motor;
        this.loop = loop != null ? loop : this::ownerLoop;
        this.rawPosition = cache(this::readRawPosition);
        this.rawVelocity = cache(this::readRawVelocity);
        this.encoder = new SmartEncoder(this, name, true);
    }

    @Override
    public DcMotorEx getRaw() {
        return motor;
    }

    // ---------------------------------------------------------------------------------------------
    // Power and direction
    // ---------------------------------------------------------------------------------------------

    /**
     * Sets the power, from -1 to 1. While a control drives this motor it sets the power every loop,
     * so don't also set it here.
     */
    public void setPower(double power) {
        motor.setPower(power);
    }

    /** @return the power last set. */
    public double getPower() {
        return motor.getPower();
    }

    /**
     * Sets which way positive power turns the motor. Readings, targets and {@link #getEncoder()}
     * follow it, from the same zero.
     */
    public void setDirection(Direction direction) {
        if (direction == null) {
            throw new IllegalArgumentException("direction cannot be null");
        }
        motor.setDirection(direction.toMotorDirection());
    }

    public Direction getDirection() {
        return motor.getDirection() == DcMotorSimple.Direction.REVERSE ? Direction.REVERSE : Direction.FORWARD;
    }

    /** Whether the motor brakes at zero power (true) or coasts (false). */
    public void setBrake(boolean brake) {
        motor.setZeroPowerBehavior(brake ? DcMotor.ZeroPowerBehavior.BRAKE : DcMotor.ZeroPowerBehavior.FLOAT);
    }

    /** @return true if the motor brakes at zero power, false if it coasts. */
    public boolean isBrakeEnabled() {
        return motor.getZeroPowerBehavior() == DcMotor.ZeroPowerBehavior.BRAKE;
    }

    // ---------------------------------------------------------------------------------------------
    // Readings
    // ---------------------------------------------------------------------------------------------

    /** @return this loop's position in encoder ticks, from this motor's zero (see {@link #resetEncoder()}). */
    public int getPosition() {
        return (getCount() - zero) * sdkSign();
    }

    /**
     * @return this loop's velocity in encoder ticks per second, corrected above 32,767 ticks/s where
     * the hub's reading wraps.
     */
    public double getVelocity() {
        return rawVelocity.read() * sdkSign();
    }

    /** @return the current draw. A separate hub request on every call (a few milliseconds), not cached. */
    public double getCurrent(CurrentUnit unit) {
        return motor.getCurrent(unit);
    }

    /** Sets the current above which {@link #isOverCurrent()} reports true, e.g. to spot a stall. */
    public void setCurrentAlert(double current, CurrentUnit unit) {
        motor.setCurrentAlert(current, unit);
    }

    /** @return whether the current is above the alert level. It comes with this loop's bulk reading, so it costs no extra hub request. */
    public boolean isOverCurrent() {
        return motor.isOverCurrent();
    }

    // ---------------------------------------------------------------------------------------------
    // Zeroing
    // ---------------------------------------------------------------------------------------------

    /**
     * Makes this motor's position read 0 here, in software: positions, targets and
     * {@link #getEncoder()} (whose own zero is cleared) all count from here, from this loop on.
     * Nothing is sent to the hub, so the motor keeps running, and a separate encoder on this port
     * never notices. The zero lasts until the opmode ends; for one that lasts into the next opmode,
     * use {@link #resetHubCount()}.
     */
    public void resetEncoder() {
        zero = getCount();
        encoder.clearOffset();
    }

    /**
     * Zeroes the count on the hub itself ({@code STOP_AND_RESET_ENCODER}, then back to the current
     * mode), so it lasts until the hub loses power: a later opmode that doesn't reset reads from
     * here. The motor stops for the reset. This motor and {@link #getEncoder()} read 0 at once; a
     * separate encoder on this port carries on unbroken (if the motor was moving, the few
     * milliseconds between this loop's reading and the reset are lost).
     */
    public void resetHubCount() {
        RunMode initial = motor.getMode();
        int raw = rawPosition.read();
        // The hub's count is about to be 0, and this loop's readings still show `raw`.
        hubResetFrom = raw;
        hubResetPending = true;
        hubResetLoop = loop.getAsLong();
        zero = raw + shift;
        encoder.clearOffset();
        motor.setMode(RunMode.STOP_AND_RESET_ENCODER);
        if (hubPositionControl != null) {
            // Its target is in the hub's count, which just moved: resend before RUN_TO_POSITION resumes.
            hubPositionControl.resendTarget();
        }
        motor.setMode(initial == RunMode.STOP_AND_RESET_ENCODER ? RunMode.RUN_WITHOUT_ENCODER : initial);
    }

    // ---------------------------------------------------------------------------------------------
    // Controls and encoders
    // ---------------------------------------------------------------------------------------------

    /**
     * Starts building software position control on this motor, measured by its own encoder:
     * {@code motor.positionControl().unitsPerTick(...).controller(...).tolerance(...).build()}.
     * See {@link PositionControl}.
     */
    public PositionControl.Builder positionControl() {
        return new PositionControl.Builder(Collections.singletonList(this), this::setPower, this::getPosition,
                this::useRawPower);
    }

    /**
     * Position control measured by another sensor, e.g. {@code potentiometer::getAngle}. The source
     * should already be in mechanism units (or set {@code unitsPerTick} to scale it).
     */
    public PositionControl.Builder positionControl(DoubleSupplier position) {
        return new PositionControl.Builder(Collections.singletonList(this), this::setPower, position,
                this::useRawPower);
    }

    /**
     * Starts building software velocity control on this motor, measured by its own encoder in
     * ticks per second. See {@link VelocityControl}.
     */
    public VelocityControl.Builder velocityControl() {
        return new VelocityControl.Builder(Collections.singletonList(this), this::setPower, this::getVelocity,
                this::useRawPower);
    }

    /**
     * Velocity control measured by another source, e.g. {@code motor.getEncoder()::getVelocity} for
     * an encoder that counts against the motor, with {@code getEncoder().setDirection(REVERSE)}.
     */
    public VelocityControl.Builder velocityControl(DoubleSupplier velocity) {
        return new VelocityControl.Builder(Collections.singletonList(this), this::setPower, velocity,
                this::useRawPower);
    }

    /**
     * Starts building position control run by the hub's own loop ({@code RUN_TO_POSITION}) on this
     * motor's encoder. See {@link HubPositionControl}.
     */
    public HubPositionControl.Builder hubPositionControl() {
        return new HubPositionControl.Builder(this);
    }

    /**
     * Starts building velocity control run by the hub's own loop ({@code RUN_USING_ENCODER}) on this
     * motor's encoder. See {@link HubVelocityControl}.
     */
    public HubVelocityControl.Builder hubVelocityControl() {
        return new HubVelocityControl.Builder(this);
    }

    /**
     * @return this motor's encoder as a view that follows the motor (its direction and
     * {@link #resetEncoder()}), with an extra zero and direction flip of its own, e.g. for an
     * external encoder on this port that counts against the motor's power. Its settings don't
     * affect the motor's own readings. For an encoder that only borrows this port, use
     * {@link Hardware#encoder(String)} instead.
     */
    public SmartEncoder getEncoder() {
        return encoder;
    }

    // ---------------------------------------------------------------------------------------------
    // Internals shared with controls and encoders
    // ---------------------------------------------------------------------------------------------

    /** Software control sends plain power, so the hub's own speed loop mustn't reinterpret it. */
    void useRawPower() {
        motor.setMode(RunMode.RUN_WITHOUT_ENCODER);
    }

    /**
     * The sign the SDK puts on this motor's counts: -1 when reversed, flipped again for motor types
     * the SDK marks CCW (goBILDA 5202/5203, REV HD Hex and Core Hex, NeveRest).
     */
    int sdkSign() {
        int sign = motor.getDirection() == DcMotorSimple.Direction.REVERSE ? -1 : 1;
        return motor.getMotorType().getOrientation() == Rotation.CCW ? -sign : sign;
    }

    /** This loop's continuous count, in the hub's raw direction. */
    int getCount() {
        int raw = rawPosition.read();  // may take in a firmware reset, so read shift after it
        return raw + shift;
    }

    /** This loop's corrected velocity, in the hub's raw direction. */
    double getRawVelocity() {
        return rawVelocity.read();
    }

    /** The continuous count where this motor reads 0. */
    int getZero() {
        return zero;
    }

    /**
     * @return the value to pass to the SDK motor's {@code setTargetPosition} so that it drives to
     * where {@link #getPosition()} reads {@code position}.
     */
    int toSdkTarget(int position) {
        int hubZero = zero - shift - (hubResetPending ? hubResetFrom : 0);
        return position + hubZero * sdkSign();
    }

    void setHubPositionControl(HubPositionControl control) {
        this.hubPositionControl = control;
    }

    /** The encoder on this port counted the way the hub counts, for {@link Hardware#encoder}. */
    SmartEncoder separateEncoder() {
        if (separateEncoder == null) {
            separateEncoder = new SmartEncoder(this, getName(), false);
        }
        return separateEncoder;
    }

    private long ownerLoop() {
        Hardware owner = getOwner();
        return owner == null ? 0 : owner.getLoop();
    }

    private int readRawPosition() {
        applyHubReset();
        return motor.getCurrentPosition() * sdkSign();
    }

    private double readRawVelocity() {
        applyHubReset();
        int sign = sdkSign();
        unwrapper.observe(motor.getCurrentPosition() * sign + shift);
        return unwrapper.correct(motor.getVelocity() * sign);
    }

    private void applyHubReset() {
        if (hubResetPending && loop.getAsLong() > hubResetLoop) {
            shift += hubResetFrom;
            hubResetPending = false;
        }
    }
}
