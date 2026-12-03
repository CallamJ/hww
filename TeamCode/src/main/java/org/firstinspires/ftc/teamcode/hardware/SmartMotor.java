package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.robotcore.hardware.*;
import com.qualcomm.robotcore.hardware.configuration.typecontainers.MotorConfigurationType;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Rotation;

import java.util.Collections;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * A motor that behaves like the SDK's {@link DcMotorEx}, with position and velocity cached once per
 * loop. Every method here uses the motor's direction, and positions and targets share one zero, so
 * {@link #getCurrentPosition()}, {@link #setTargetPosition(int)}, {@link #getVelocity()} and
 * {@link #setVelocity(double)} always agree, including in {@code RUN_TO_POSITION}.
 * <p>
 * Where it differs from the SDK:
 * <ul>
 *   <li>Velocities above 32,767 ticks/s, which the hub sends wrapped (an 8192-count Through Bore
 *   above about 240 RPM), are corrected. Slower readings are the SDK's.</li>
 *   <li>{@link #resetEncoder()} zeroes in software: the hub's count is untouched, the motor keeps
 *   running, and a {@linkplain Hardware#encoder(String) separate encoder} on this port never
 *   notices. {@link #resetHubCount()} (or {@code setMode(STOP_AND_RESET_ENCODER)}) zeroes the count on
 *   the hub itself, which lasts until the hub loses power.</li>
 * </ul>
 * {@link #getEncoder()} is a view that follows this motor, with an extra zero and direction flip of
 * its own. Anything given {@link #getRaw()} sees the hub's own counts.
 */
public class SmartMotor extends Device implements DcMotorEx, WrappedDevice<DcMotorEx> {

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

    SmartMotor(DcMotorEx motor, String name){
        this(motor, name, null);
    }

    /** @param loop counts loops (cache refreshes); null for its {@link Hardware}'s. */
    SmartMotor(DcMotorEx motor, String name, LongSupplier loop){
        super(name);
        this.motor = motor;
        this.loop = loop != null ? loop : this::ownerLoop;
        this.rawPosition = cache(this::readRawPosition);
        this.rawVelocity = cache(this::readRawVelocity);
        this.encoder = new SmartEncoder(this, name, true);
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

    /**
     * The sign the SDK puts on this motor's counts: -1 when reversed, flipped again for motor types
     * the SDK marks CCW (goBILDA 5202/5203, REV HD Hex and Core Hex, NeveRest).
     */
    int sdkSign() {
        int sign = motor.getDirection() == Direction.REVERSE ? -1 : 1;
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

    /** Where this motor's zero is in the hub's own count right now. */
    private int hubZero() {
        return zero - shift - (hubResetPending ? hubResetFrom : 0);
    }

    /** The encoder on this port counted the way the hub counts, for {@link Hardware#encoder}. */
    SmartEncoder separateEncoder() {
        if (separateEncoder == null) {
            separateEncoder = new SmartEncoder(this, getName(), false);
        }
        return separateEncoder;
    }

    @Override
    public DcMotorEx getRaw() {
        return motor;
    }

    /**
     * Starts building software position control on this motor, measured by its own encoder:
     * {@code motor.positionControl().unitsPerTick(...).controller(...).tolerance(...).build()}.
     * See {@link PositionControl}.
     */
    public PositionControl.Builder positionControl() {
        return new PositionControl.Builder(Collections.singletonList(this), this::setPower, this::getCurrentPosition, this::useRawPower);
    }

    /**
     * Position control measured by another sensor, e.g. {@code potentiometer::getAngle}. The source
     * should already be in mechanism units (or set {@code unitsPerTick} to scale it).
     */
    public PositionControl.Builder positionControl(DoubleSupplier position) {
        return new PositionControl.Builder(Collections.singletonList(this), this::setPower, position, this::useRawPower);
    }

    /**
     * Starts building software velocity control on this motor, measured by its own encoder in
     * ticks per second. See {@link VelocityControl}.
     */
    public VelocityControl.Builder velocityControl() {
        return new VelocityControl.Builder(Collections.singletonList(this), this::setPower, this::getVelocity, this::useRawPower);
    }

    /**
     * Velocity control measured by another source, e.g. {@code motor.getEncoder()::getVelocity} for
     * an encoder that counts against the motor, with {@code getEncoder().setDirection(REVERSE)}.
     */
    public VelocityControl.Builder velocityControl(DoubleSupplier velocity) {
        return new VelocityControl.Builder(Collections.singletonList(this), this::setPower, velocity, this::useRawPower);
    }

    /** Software control sends plain power, so the hub's own speed loop mustn't reinterpret it. */
    void useRawPower() {
        motor.setMode(RunMode.RUN_WITHOUT_ENCODER);
    }

    /**
     * @return this motor's encoder as a view that follows the motor (its direction and
     * {@link #resetEncoder()}), with an extra zero and direction flip of its own, e.g. for an
     * external encoder on this port that counts against the motor's power. Its settings don't
     * affect the motor's own readings. For an encoder that only borrows this port, use
     * {@link Hardware#encoder(String)} instead.
     */
    public SmartEncoder getEncoder(){
        return encoder;
    }

    /**
     * Returns the assigned type for this motor. If no particular motor type has been
     * configured, then {@link MotorConfigurationType#getUnspecifiedMotorType()} will be returned.
     * Note that the motor type for a given motor is initially assigned in the robot
     * configuration user interface, though it may subsequently be modified using methods herein.
     *
     * @return the assigned type for this motor
     */
    @Override
    public MotorConfigurationType getMotorType() {
        return motor.getMotorType();
    }

    /**
     * Sets the assigned type of this motor. Usage of this method is very rare.
     *
     * @param motorType the new assigned type for this motor
     * @see #getMotorType()
     */
    @Override
    public void setMotorType(MotorConfigurationType motorType) {
        motor.setMotorType(motorType);
    }

    /**
     * Returns the underlying motor controller on which this motor is situated.
     *
     * @return the underlying motor controller on which this motor is situated.
     * @see #getPortNumber()
     */
    @Override
    public DcMotorController getController() {
        return motor.getController();
    }

    /**
     * Returns the port number on the underlying motor controller on which this motor is situated.
     *
     * @return the port number on the underlying motor controller on which this motor is situated.
     * @see #getController()
     */
    @Override
    public int getPortNumber() {
        return motor.getPortNumber();
    }

    /**
     * Sets the behavior of the motor when a power level of zero is applied.
     *
     * @param zeroPowerBehavior the new behavior of the motor when a power level of zero is applied.
     * @see ZeroPowerBehavior
     * @see #setPower(double)
     */
    @Override
    public void setZeroPowerBehavior(ZeroPowerBehavior zeroPowerBehavior) {
        motor.setZeroPowerBehavior(zeroPowerBehavior);
    }

    /**
     * Returns the current behavior of the motor were a power level of zero to be applied.
     *
     * @return the current behavior of the motor were a power level of zero to be applied.
     */
    @Override
    public ZeroPowerBehavior getZeroPowerBehavior() {
        return motor.getZeroPowerBehavior();
    }

    /**
     * Sets the zero power behavior of the motor to {@link ZeroPowerBehavior#FLOAT FLOAT}, then
     * applies zero power to that motor.
     *
     * <p>Note that the change of the zero power behavior to {@link ZeroPowerBehavior#FLOAT FLOAT}
     * remains in effect even following the return of this method. <STRONG>This is a breaking
     * change</STRONG> in behavior from previous releases of the SDK. Consider, for example, the
     * following code sequence:</p>
     *
     * <pre>
     *     motor.setZeroPowerBehavior(ZeroPowerBehavior.BRAKE); // method not available in previous releases
     *     motor.setPowerFloat();
     *     motor.setPower(0.0);
     * </pre>
     *
     * <p>Starting from this release, this sequence of code will leave the motor floating. Previously,
     * the motor would have been left braked.</p>
     *
     * @see #setPower(double)
     * @see #getPowerFloat()
     * @see #setZeroPowerBehavior(ZeroPowerBehavior)
     * @deprecated This method is deprecated in favor of direct use of
     * {@link #setZeroPowerBehavior(ZeroPowerBehavior) setZeroPowerBehavior()} and
     * {@link #setPower(double) setPower()}.
     */
    @Override
    public void setPowerFloat() {
        motor.setPowerFloat();
    }

    /**
     * Returns whether the motor is currently in a float power level.
     *
     * @return whether the motor is currently in a float power level.
     * @see #setPowerFloat()
     */
    @Override
    public boolean getPowerFloat() {
        return motor.getPowerFloat();
    }

    /**
     * Sets the desired encoder target position to which the motor should advance or retreat
     * and then actively hold thereat. This behavior is similar to the operation of a servo.
     * The maximum speed at which this advance or retreat occurs is governed by the power level
     * currently set on the motor. While the motor is advancing or retreating to the desired
     * target position, {@link #isBusy()} will return true.
     *
     * <p>Note that adjustment to a target position is only effective when the motor is in
     * {@link RunMode#RUN_TO_POSITION RUN_TO_POSITION}
     * RunMode. Note further that, clearly, the motor must be equipped with an encoder in order
     * for this mode to function properly.</p>
     *
     * @param position the desired encoder target position
     * @see #getCurrentPosition()
     * @see #setMode(RunMode)
     * @see RunMode#RUN_TO_POSITION
     * @see #getTargetPosition()
     * @see #isBusy()
     */
    @Override
    public void setTargetPosition(int position) {
        motor.setTargetPosition(position + hubZero() * sdkSign());
    }

    /**
     * Returns the current target encoder position for this motor.
     *
     * @return the current target encoder position for this motor.
     * @see #setTargetPosition(int)
     */
    @Override
    public int getTargetPosition() {
        return motor.getTargetPosition() - hubZero() * sdkSign();
    }

    /**
     * Returns true if the motor is currently advancing or retreating to a target position.
     *
     * @return true if the motor is currently advancing or retreating to a target position.
     * @see #setTargetPosition(int)
     */
    @Override
    public boolean isBusy() {
        return motor.isBusy();
    }

    /**
     * Returns the last bulk-read position of the encoder for this motor, from its zero (see
     * {@link #resetEncoder()}). The units for this reading, that is, the number of ticks per
     * revolution, are specific to the motor/encoder in question, and thus are not specified here.
     *
     * @return the current reading of the encoder for this motor
     * @see #getTargetPosition()
     * @see RunMode#STOP_AND_RESET_ENCODER
     */
    @Override
    public int getCurrentPosition() {
        return (getCount() - zero) * sdkSign();
    }

    /**
     * Sets the current run mode for this motor. {@code STOP_AND_RESET_ENCODER} zeroes the hub's count
     * as in the SDK (see {@link #resetHubCount()}); a separate encoder on this port carries on
     * unbroken.
     *
     * @param mode the new current run mode for this motor
     * @see RunMode
     * @see #getMode()
     */
    @Override
    public void setMode(RunMode mode) {
        if (mode == RunMode.STOP_AND_RESET_ENCODER) {
            int raw = rawPosition.read();
            // The hub's count is about to be 0, and this loop's readings still show `raw`.
            hubResetFrom = raw;
            hubResetPending = true;
            hubResetLoop = loop.getAsLong();
            zero = raw + shift;
            encoder.clearOffset();
        }
        motor.setMode(mode);
    }

    /**
     * Returns the current run mode for this motor
     *
     * @return the current run mode for this motor
     * @see RunMode
     * @see #setMode(RunMode)
     */
    @Override
    public RunMode getMode() {
        return motor.getMode();
    }

    /**
     * Sets the logical direction in which this motor operates.
     *
     * @param direction the direction to set for this motor
     * @see #getDirection()
     */
    @Override
    public void setDirection(Direction direction) {
        motor.setDirection(direction);
    }

    /**
     * Returns the current logical direction in which this motor is set as operating.
     *
     * @return the current logical direction in which this motor is set as operating.
     * @see #setDirection(Direction)
     */
    @Override
    public Direction getDirection() {
        return motor.getDirection();
    }

    /**
     * Sets the power level of the motor, expressed as a fraction of the maximum
     * possible power / speed supported according to the run mode in which the
     * motor is operating.
     *
     * <p>Setting a power level of zero will brake the motor</p>
     *
     * @param power the new power level of the motor, a value in the interval [-1.0, 1.0]
     * @see #getPower()
     * @see DcMotor#setMode(RunMode)
     */
    @Override
    public void setPower(double power) {
        motor.setPower(power);
    }

    /**
     * Returns the current configured power level of the motor.
     *
     * @return the current level of the motor, a value in the interval [0.0, 1.0]
     * @see #setPower(double)
     */
    @Override
    public double getPower() {
        return motor.getPower();
    }

    /**
     * Returns an indication of the manufacturer of this device.
     *
     * @return the device's manufacturer
     */
    @Override
    public Manufacturer getManufacturer() {
        return motor.getManufacturer();
    }

    /**
     * Returns a string suitable for display to the user as to the type of device.
     * Note that this is a device-type-specific name; it has nothing to do with the
     * name by which a user might have configured the device in a robot configuration.
     *
     * @return device manufacturer and name
     */
    @Override
    public String getDeviceName() {
        return motor.getDeviceName();
    }

    /**
     * Get connection information about this device in a human readable format
     *
     * @return connection info
     */
    @Override
    public String getConnectionInfo() {
        return motor.getConnectionInfo();
    }

    /**
     * Version
     *
     * @return get the version of this device
     */
    @Override
    public int getVersion() {
        return motor.getVersion();
    }

    /**
     * Resets the device's configuration to that which is expected at the beginning of an OpMode.
     * For example, motors will reset the their direction to 'forward'.
     */
    @Override
    public void resetDeviceConfigurationForOpMode() {
        motor.resetDeviceConfigurationForOpMode();
    }

    /**
     * Closes this device
     */
    @Override
    public void close() {
        motor.close();
    }

    /**
     * Individually energizes this particular motor
     *
     * @see #setMotorDisable()
     * @see #isMotorEnabled()
     */
    @Override
    public void setMotorEnable() {
        motor.setMotorEnable();
    }

    /**
     * Individually de-energizes this particular motor
     *
     * @see #setMotorEnable()
     * @see #isMotorEnabled()
     */
    @Override
    public void setMotorDisable() {
        motor.setMotorDisable();
    }

    /**
     * Returns whether this motor is energized
     *
     * @see #setMotorEnable()
     * @see #setMotorDisable()
     */
    @Override
    public boolean isMotorEnabled() {
        return motor.isMotorEnabled();
    }

    /**
     * Sets the velocity of the motor
     *
     * @param angularRate the desired ticks per second
     */
    @Override
    public void setVelocity(double angularRate) {
        motor.setVelocity(angularRate);
    }

    /**
     * Sets the velocity of the motor
     *
     * @param angularRate the desired angular rate, in units per second
     * @param unit        the units in which angularRate is expressed
     * @see #getVelocity(AngleUnit)
     */
    @Override
    public void setVelocity(double angularRate, AngleUnit unit) {
        motor.setVelocity(angularRate, unit);
    }

    /**
     * Returns the current velocity of the motor, in ticks per second, corrected above 32,767
     * ticks/s where the hub's reading wraps.
     *
     * @return the current velocity of the motor
     */
    @Override
    public double getVelocity() {
        return rawVelocity.read() * sdkSign();
    }

    /**
     * Returns the current velocity of the motor, in angular units per second
     *
     * @param unit the units in which the angular rate is desired
     * @return the current velocity of the motor
     * @see #setVelocity(double, AngleUnit)
     */
    @Override
    public double getVelocity(AngleUnit unit) {
        // Converted the way the SDK does it, from the corrected ticks per second.
        return unit.getUnnormalized().fromDegrees(getVelocity() / motor.getMotorType().getTicksPerRev() * 360.0);
    }

    /**
     * Sets the PID control coefficients for one of the PID modes of this motor.
     * Note that in some controller implementations, setting the PID coefficients for one
     * mode on a motor might affect other modes on that motor, or might affect the PID
     * coefficients used by other motors on the same controller (this is not true on the
     * REV Expansion Hub).
     *
     * @param mode            either {@link RunMode#RUN_USING_ENCODER} or {@link RunMode#RUN_TO_POSITION}
     * @param pidCoefficients the new coefficients to use when in that mode on this motor
     * @see #getPIDCoefficients(RunMode)
     * @deprecated Use {@link #setPIDFCoefficients(RunMode, PIDFCoefficients)} instead
     */
    @Override
    public void setPIDCoefficients(RunMode mode, PIDCoefficients pidCoefficients) {
        motor.setPIDCoefficients(mode, pidCoefficients);
    }

    /**
     * {@link #setPIDFCoefficients} is a superset enhancement to {@link #setPIDCoefficients}. In addition
     * to the proportional, integral, and derivative coefficients previously supported, a start-forward
     * coefficient may also be specified. Further, a selection of motor control algorithms is offered:
     * the originally-shipped Legacy PID algorithm, and a PIDF algorithm which avails itself of the
     * start-forward coefficient. Note that the start-forward coefficient is not used by the Legacy PID
     * algorithm; thus, the start-forward coefficient must be indicated as zero if the Legacy PID
     * algorithm is used. Also: the internal implementation of these algorithms may be different: it
     * is not the case that the use of PIDF with the F term as zero necessarily exhibits exactly the
     * same behavior as the use of the LegacyPID algorithm, though in practice they will be quite close.
     * <p>
     * Readers are reminded that {@link RunMode#RUN_TO_POSITION} mode makes use of <em>both</em>
     * the coefficients set for RUN_TO_POSITION <em>and</em> the coefficients set for RUN_WITH_ENCODER,
     * due to the fact that internally the RUN_TO_POSITION logic calculates an on-the-fly velocity goal
     * on each control cycle, then (logically) runs the RUN_WITH_ENCODER logic. Because of that double-
     * layering, only the proportional ('p') coefficient makes logical sense for use in the RUN_TO_POSITION
     * coefficients.
     *
     * @see #setVelocityPIDFCoefficients(double, double, double, double)
     * @see #setPositionPIDFCoefficients(double)
     * @see #getPIDFCoefficients(RunMode)
     * @noinspection JavadocDeclaration
     */
    @Override
    public void setPIDFCoefficients(RunMode mode, PIDFCoefficients pidfCoefficients) throws UnsupportedOperationException {
        motor.setPIDFCoefficients(mode, pidfCoefficients);
    }

    /**
     * A shorthand for setting the PIDF coefficients for the {@link RunMode#RUN_USING_ENCODER}
     * mode. {@link MotorControlAlgorithm#PIDF} is used.
     *
     * @see #setPIDFCoefficients(RunMode, PIDFCoefficients)
     */
    @Override
    public void setVelocityPIDFCoefficients(double p, double i, double d, double f) {
        motor.setVelocityPIDFCoefficients(p, i, d, f);
    }

    /**
     * A shorthand for setting the PIDF coefficients for the {@link RunMode#RUN_TO_POSITION}
     * mode. {@link MotorControlAlgorithm#PIDF} is used.
     * <p>
     * Readers are reminded that {@link RunMode#RUN_TO_POSITION} mode makes use of <em>both</em>
     * the coefficients set for RUN_TO_POSITION <em>and</em> the coefficients set for RUN_WITH_ENCODER,
     * due to the fact that internally the RUN_TO_POSITION logic calculates an on-the-fly velocity goal
     * on each control cycle, then (logically) runs the RUN_WITH_ENCODER logic. Because of that double-
     * layering, only the proportional ('p') coefficient makes logical sense for use in the RUN_TO_POSITION
     * coefficients.
     *
     * @see #setVelocityPIDFCoefficients(double, double, double, double)
     * @see #setPIDFCoefficients(RunMode, PIDFCoefficients)
     */
    @Override
    public void setPositionPIDFCoefficients(double p) {
        motor.setPositionPIDFCoefficients(p);
    }

    /**
     * Returns the PID control coefficients used when running in the indicated mode
     * on this motor.
     *
     * @param mode either {@link RunMode#RUN_USING_ENCODER} or {@link RunMode#RUN_TO_POSITION}
     * @return the PID control coefficients used when running in the indicated mode on this motor
     * @deprecated Use {@link #getPIDFCoefficients(RunMode)} instead
     */
    @Override
    public PIDCoefficients getPIDCoefficients(RunMode mode) {
        return motor.getPIDCoefficients(mode);
    }

    /**
     * Returns the PIDF control coefficients used when running in the indicated mode
     * on this motor.
     *
     * @param mode either {@link RunMode#RUN_USING_ENCODER} or {@link RunMode#RUN_TO_POSITION}
     * @return the PIDF control coefficients used when running in the indicated mode on this motor
     * @see #setPIDFCoefficients(RunMode, PIDFCoefficients)
     */
    @Override
    public PIDFCoefficients getPIDFCoefficients(RunMode mode) {
        return motor.getPIDFCoefficients(mode);
    }

    /**
     * Sets the target positioning tolerance of this motor
     *
     * @param tolerance the desired tolerance, in encoder ticks
     * @see DcMotor#setTargetPosition(int)
     */
    @Override
    public void setTargetPositionTolerance(int tolerance) {
        motor.setTargetPositionTolerance(tolerance);
    }

    /**
     * Returns the current target positioning tolerance of this motor
     *
     * @return the current target positioning tolerance of this motor
     */
    @Override
    public int getTargetPositionTolerance() {
        return motor.getTargetPositionTolerance();
    }

    /**
     * Returns the current consumed by this motor.
     *
     * @param unit current units
     * @return the current consumed by this motor.
     */
    @Override
    public double getCurrent(CurrentUnit unit) {
        return motor.getCurrent(unit);
    }

    /**
     * Returns the current alert for this motor.
     *
     * @param unit current units
     * @return the current alert for this motor
     */
    @Override
    public double getCurrentAlert(CurrentUnit unit) {
        return motor.getCurrentAlert(unit);
    }

    /**
     * Sets the current alert for this motor
     *
     * @param current current alert
     * @param unit    current units
     */
    @Override
    public void setCurrentAlert(double current, CurrentUnit unit) {
        motor.setCurrentAlert(current, unit);
    }

    /**
     * Returns whether the current consumption of this motor exceeds the alert threshold.
     *
     * @return whether the current consumption of this motor exceeds the alert threshold.
     */
    @Override
    public boolean isOverCurrent() {
        return motor.isOverCurrent();
    }

    /**
     * Makes this motor's position read 0 here, in software: positions, targets and
     * {@link #getEncoder()} (whose own zero is cleared) all count from here, from this loop on. Nothing is sent to the hub, so the
     * motor keeps running, and a separate encoder on this port never notices. The zero lasts until
     * the opmode ends; for one that lasts into the next opmode, use {@link #resetHubCount()}.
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
        setMode(RunMode.STOP_AND_RESET_ENCODER);
        motor.setMode(initial);
    }
}
