package dev.cjomaa.hww.hardware;

import dev.cjomaa.hww.utilities.Direction;

/**
 * Cached position and velocity on a motor port, with an independent software offset and direction. HWW
 * corrects velocity overflow above 32,767 ticks/s.
 * <ul>
 * <li>{@code motor.getEncoder()} follows the motor's direction and zero. {@link SmartMotor#resetEncoder()}
 * and {@link SmartMotor#resetHubCount()} also clear this view's offset. This view suits encoders on the
 * mechanism the motor drives.</li>
 * <li>{@code hardware.encoder(name)} and {@code hub.encoder(port)} follow the hub's raw count direction and
 * preserve continuity across motor resets. Motor direction, type, and software zero have no effect on this
 * view. This suits independent encoders such as dead wheels.</li>
 * </ul>
 * {@link #setDirection} and the zeroing methods on this view affect only this encoder.
 */
public class SmartEncoder {
    private final SmartMotor port;
    private final String name;
    private final boolean followsMotor;
    private int offset;  // continuous counts from the base zero (the motor's, or the hub's)
    private Direction direction = Direction.FORWARD;

    SmartEncoder(SmartMotor port, String name, boolean followsMotor) {
        this.port = port;
        this.name = name;
        this.followsMotor = followsMotor;
    }

    /** @return the port's motor name, or a description of the port if it isn't configured. */
    public String getName() {
        return name;
    }

    /** @return ticks from this encoder's zero, in its direction. */
    public int getPosition() {
        return (port.getCount() - baseZero() - offset) * sign();
    }

    /** @return ticks per second in this encoder's direction. */
    public double getVelocity() {
        return port.getRawVelocity() * sign();
    }

    /** Makes the current position read 0. */
    public void reset() {
        offset = port.getCount() - baseZero();
    }

    /** Makes the current position read {@code position}. */
    public void resetAs(int position) {
        offset = port.getCount() - baseZero() - position * sign();
    }

    /** Moves this encoder's zero by {@code offset} ticks, so readings drop by {@code offset}. */
    public void addOffset(int offset) {
        this.offset += offset * sign();
    }

    /**
     * Sets the direction, relative to the motor's for {@code motor.getEncoder()} and to the hub's
     * count for a separate encoder. The zero stays where it is: reading 50 becomes -50.
     */
    public void setDirection(Direction direction) {
        if (direction == null) {
            throw new IllegalArgumentException("direction cannot be null");
        }
        this.direction = direction;
    }

    public Direction getDirection() {
        return direction;
    }

    /** @return true for {@code motor.getEncoder()}, false for a separate encoder. */
    public boolean followsMotor() {
        return followsMotor;
    }

    /** Drops this view's own zero, when the motor it follows is reset. */
    void clearOffset() {
        offset = 0;
    }

    private int baseZero() {
        return followsMotor ? port.getZero() : 0;
    }

    private int sign() {
        int own = direction == Direction.REVERSE ? -1 : 1;
        return followsMotor ? port.sdkSign() * own : own;
    }
}
