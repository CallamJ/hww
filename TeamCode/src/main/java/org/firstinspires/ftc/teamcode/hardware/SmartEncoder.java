package org.firstinspires.ftc.teamcode.hardware;

import org.firstinspires.ftc.teamcode.utilities.Direction;

/**
 * The encoder on a motor port, read from that port's per-loop cache, with a software zero and a
 * direction of its own. Velocities are corrected above 32,767 ticks/s. There are two kinds, told
 * apart by where they come from:
 * <ul>
 *   <li>{@code motor.getEncoder()} follows the motor: FORWARD counts like
 *   {@link SmartMotor#getCurrentPosition()}, from the motor's zero. Reversing the motor reverses
 *   this too, and resetting the motor ({@link SmartMotor#resetEncoder()} or
 *   {@link SmartMotor#resetHubCount()}) makes this read 0 as well. Use it for the motor's own
 *   encoder, or an external one on the mechanism that motor drives.</li>
 *   <li>{@code hardware.encoder(name)} or {@code hub.encoder(port)} stands alone: FORWARD counts the
 *   way the hub does, starting from the hub's count, and nothing done to the port's motor changes
 *   it (its direction, its type, its zero, or a reset of the hub's count). Use it for an encoder
 *   that only borrows the port, such as a dead wheel or a turret encoder.</li>
 * </ul>
 * Either way, {@link #setDirection} and the zeroing methods here affect only this object.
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
