package dev.cjomaa.hww.hardware;

import java.util.function.LongSupplier;

/**
 * Undoes the wrap in a hub's velocity readings. The hub sends velocity as a 16-bit number, so above
 * 32,767 ticks/s (about 240 RPM on an 8192-count Through Bore) the reading is off by a multiple of
 * 65,536. The hub measures over 50 ms, so real velocities are always multiples of 20 ticks/s, and
 * since 65,536 leaves 16 over a multiple of 20, the low bits give the number of wraps modulo 5. A
 * speed estimate from position changes picks the rest, so it only has to be within about 160,000
 * ticks/s of the truth. Below 32,767 ticks/s the reading comes back unchanged.
 * <p>
 * Positions and velocities must be in one frame that never jumps ({@link SmartMotor}'s continuous
 * count, in the hub's own direction), so direction changes and encoder resets aren't taken for speed.
 */
final class VelocityUnwrapper {
    private static final int WRAP = 0x10000;
    private static final double FIVE_WRAPS = 5.0 * WRAP;

    private final LongSupplier clock;
    private final double[] estimates = new double[3];
    private int next;
    private int count;
    private boolean started;
    private int lastPosition;
    private long lastNanos;

    VelocityUnwrapper(LongSupplier nanoClock) {
        this.clock = nanoClock;
    }

    /** Feeds a position reading. Call it before {@link #correct} with the same loop's position. */
    void observe(int position) {
        long now = clock.getAsLong();
        if (!started) {
            // The first reading has nothing to compare with: the count may be anything left over
            // from an earlier opmode, and a jump from 0 to it isn't a speed.
            started = true;
        } else if (position != lastPosition && now > lastNanos) {
            estimates[next] = (position - lastPosition) / ((now - lastNanos) / 1e9);
            next = (next + 1) % estimates.length;
            count = Math.min(count + 1, estimates.length);
        } else {
            return;
        }
        lastPosition = position;
        lastNanos = now;
    }

    /** @return {@code reported} with the wraps put back. */
    double correct(double reported) {
        int low = (int) reported & 0xFFFF;
        long value = low + (long) (low % 20 / 4) * WRAP;
        value += Math.round((estimate() - value) / FIVE_WRAPS) * 5L * WRAP;
        return value;
    }

    /**
     * The median of the last three estimates, so one bad one (say, a reset done on the raw SDK motor) can't
     * throw it off. Until there are three, their average; with none, 0, so a mechanism already
     * spinning faster than about 160,000 ticks/s reads wrong on the very first reading only.
     */
    private double estimate() {
        double a = estimates[0], b = estimates[1], c = estimates[2];
        switch (count) {
            case 0:
                return 0;
            case 1:
                return a;
            case 2:
                return (a + b) / 2;
            default:
                return Math.max(Math.min(a, b), Math.min(Math.max(a, b), c));
        }
    }
}
