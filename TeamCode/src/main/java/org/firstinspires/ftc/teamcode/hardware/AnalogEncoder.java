package org.firstinspires.ftc.teamcode.hardware;

import org.firstinspires.ftc.teamcode.utilities.Direction;

/**
 * An absolute encoder that reports its angle as a voltage, rising evenly over one turn: Axon servo
 * feedback, analog magnetic encoders, and similar.
 * <pre>{@code
 * AnalogEncoder steer = new AnalogEncoder(hardware.controlHub().analog(0));
 * steer.setVoltageRange(0.02, 3.28);   // if it doesn't quite reach 0 V and 3.3 V
 * steer.reset();                       // the current position reads 0°
 *
 * // On the mechanism itself: absolute, and Travel.continuous() handles the 0/360 seam
 * crServo.positionControl(steer::getAngle).travel(Travel.continuous())...
 *
 * // On the motor side of a 20 -> 60 stage: count turns, then gear down
 * motor.positionControl(armEncoder::getTotalAngle)
 *      .unitsPerTick(Gearing.encoder(360).stage(20, 60).degreesPerTick())...
 * }</pre>
 * <b>Absolute only within one turn of the encoder.</b> On the mechanism itself (1:1), the angle is
 * known at power-on. Geared, one encoder turn covers less of the mechanism (a third, through a
 * 20 -> 60 stage); if the mechanism can move further than that, the reading at power-on is
 * ambiguous and it needs homing like any other encoder.
 * <p>
 * <b>Counting turns.</b> {@link #getTotalAngle()} keeps counting past 360 by noticing the jump each
 * time the reading crosses the seam, so the encoder must move less than half a turn between
 * readings. It is read every loop once the opmode is running, so that means less than half a turn
 * per loop: fine on a slow output (a 312 RPM shaft turns about a tenth of a turn per 20 ms loop),
 * hopeless on a bare motor shaft.
 * <p>
 * <b>With a quadrature output too</b> (Melonbotics' Encoder or AndyMark's HexBore, which have
 * helpers in their vendor classes): plug the quadrature side into a motor port's encoder input for
 * fast, fine, multi-turn counting, and start that count from the absolute reading. Set both
 * directions first so they count the same way:
 * <pre>{@code
 * AnalogEncoder absolute = AndyMark.hexBoreAnalogEncoder(hub.analog(0));   // its output tops out near 1 V
 * PositionControl turret = hub.motor(1).positionControl()     // quadrature in motor port 1's encoder input
 *         .unitsPerTick(AndyMark.hexBore().degreesPerTick())
 *         ...
 *         .build();
 * turret.resetPosition(absolute.getAngleNear(0));             // reads -10, not 350, just right of centre
 * }</pre>
 * If the mechanism can travel more than one turn (a cabled turret going 200° each way), angles in
 * the overlap are ambiguous: pass the last known position as the reference instead of 0.
 * <p>
 * This reads the input's unfiltered voltage, because a filter would average readings across the
 * seam (3.3 V and 0 V average to 180°). Like other sensor wrappers it holds no cache of its own;
 * build one per physical encoder and share it, since the offset and turn count live in this object.
 */
public class AnalogEncoder extends Device {
    private final SmartAnalogInput input;
    private double minVoltage;
    private double maxVoltage;
    private double offset;
    private Direction direction = Direction.FORWARD;

    private double lastAngle = Double.NaN;
    private int turns;

    /** An encoder whose voltage runs from 0 V to the port's maximum (3.3 V on a REV hub) over one turn. */
    public AnalogEncoder(SmartAnalogInput input) {
        super(input.getName());
        this.input = input;
        this.minVoltage = 0;
        this.maxVoltage = input.getMaxVoltage();
        // Count turns every loop, so they're tracked even when nothing reads the angle.
        Hardware owner = input.getOwner();
        if (owner != null) {
            owner.register(this::getTotalAngle);
        }
    }

    public SmartAnalogInput getInput() {
        return input;
    }

    /**
     * Sets the voltages at the start and end of a turn, for encoders that don't use the port's full
     * 0-3.3 V, such as one that stops a little short or one whose output only reaches about 1 V.
     * Measure them by turning it slowly through the seam and noting the lowest and highest
     * {@link #getVoltage()}. Restarts the turn count.
     */
    public void setVoltageRange(double minVoltage, double maxVoltage) {
        if (!(minVoltage < maxVoltage)) {
            throw new IllegalArgumentException("minVoltage must be less than maxVoltage");
        }
        this.minVoltage = minVoltage;
        this.maxVoltage = maxVoltage;
        restartTurnCount();
    }

    /** Which way counts up. Restarts the turn count. */
    public void setDirection(Direction direction) {
        if (direction == null) {
            throw new IllegalArgumentException("direction cannot be null");
        }
        this.direction = direction;
        restartTurnCount();
    }

    public Direction getDirection() {
        return direction;
    }

    /** Degrees added to the angle, e.g. to make the mechanism's zero read 0. Restarts the turn count. */
    public void setOffset(double degrees) {
        offset = degrees;
        restartTurnCount();
    }

    public double getOffset() {
        return offset;
    }

    /** Makes the current position read 0 degrees, and the total angle 0. */
    public void reset() {
        offset = 0;
        offset = -getAngle();
        restartTurnCount();
    }

    /** Removes the offset. Restarts the turn count. */
    public void clearOffset() {
        setOffset(0);
    }

    /** @return the angle within one turn, from 0 up to 360 degrees, with the direction and offset applied. */
    public double getAngle() {
        return wrap(direction.toSignum() * getRawAngle() + offset);
    }

    /**
     * @return the angle equivalent to {@link #getAngle()} that is closest to {@code reference}, within
     * half a turn either side: {@code getAngleNear(0)} reads -10 rather than 350. Use it to match the
     * absolute reading to a mechanism's own range, e.g. to start a quadrature count from it: pass the
     * middle of the mechanism's travel, so every position in that travel reads as itself (45 for an
     * arm that goes from -30 to 120).
     */
    public double getAngleNear(double reference) {
        double difference = wrap(getAngle() - reference + 180) - 180;
        return reference + difference;
    }

    /**
     * @return the angle counting whole turns, so it keeps going past 360 (and below 0). Starts within
     * one turn of 0 when first read, and from 0 after {@link #reset()}.
     */
    public double getTotalAngle() {
        double angle = getAngle();
        if (!Double.isNaN(lastAngle)) {
            double change = angle - lastAngle;
            if (change > 180) {
                turns--;
            } else if (change < -180) {
                turns++;
            }
        }
        lastAngle = angle;
        return turns * 360 + angle;
    }

    /** @return the angle from the voltage alone, from 0 up to 360 degrees, before direction and offset. */
    public double getRawAngle() {
        return wrap((getVoltage() - minVoltage) / (maxVoltage - minVoltage) * 360);
    }

    /** @return the unfiltered voltage this encoder reads. */
    public double getVoltage() {
        return input.getRawVoltage();
    }

    private void restartTurnCount() {
        lastAngle = Double.NaN;
        turns = 0;
    }

    private static double wrap(double degrees) {
        double wrapped = degrees % 360;
        if (wrapped < 0) {
            wrapped += 360;
        }
        // -1e-14 % 360 + 360 rounds to 360 itself.
        return wrapped >= 360 ? 0 : wrapped;
    }
}
