package dev.cjomaa.hww.hardware;

import java.util.function.DoubleSupplier;
import java.util.function.DoubleUnaryOperator;
import java.util.function.LongSupplier;

/**
 * The engine behind {@code PositionControl.Builder.absolute}: one position from a <b>relative</b>
 * sensor (a quadrature encoder: fine and smooth, but only counts movement and keeps any slip) and an
 * <b>absolute</b> one (a potentiometer or analog encoder: always knows the true position, but noisy),
 * both already in mechanism units. It starts from the absolute sensor, follows the relative one's
 * changes straight away, and pulls toward the absolute one with a weight based on elapsed time, so
 * noise averages out and slips are corrected over about the time constant (a complementary filter).
 * An infinite time constant takes only the starting position. Reading it more than once in a loop is
 * fine: corrections scale with the time since the last read.
 */
final class FusedPosition {
    private final DoubleSupplier relative;
    private final DoubleUnaryOperator absolute;
    private final double timeConstantSeconds;
    private final LongSupplier clock;

    private double startReference;
    private boolean started;
    private double estimate;
    private double lastRelative;
    private long lastNanos;
    private double disagreement;

    /**
     * @param relative            the relative sensor, in mechanism units.
     * @param absolute            given the current estimate, the absolute reading closest to it, in
     *                            mechanism units (so a wrapping sensor's seam never looks like a jump).
     * @param timeConstantSeconds how long the absolute sensor takes to correct about two thirds of a
     *                            gap; {@code Double.POSITIVE_INFINITY} for the starting position only.
     */
    FusedPosition(DoubleSupplier relative, DoubleUnaryOperator absolute, double timeConstantSeconds,
                  LongSupplier clock) {
        if (!(timeConstantSeconds > 0)) {
            throw new IllegalArgumentException("timeConstantSeconds must be positive");
        }
        this.relative = relative;
        this.absolute = absolute;
        this.timeConstantSeconds = timeConstantSeconds;
        this.clock = clock;
    }

    /**
     * Where the first absolute reading is matched to, for an absolute sensor that wraps: the middle
     * of the mechanism's travel (default 0). Starts over from the absolute sensor.
     */
    FusedPosition startNear(double reference) {
        startReference = reference;
        started = false;
        return this;
    }

    /** Starts over from the absolute sensor on the next read, e.g. after recalibrating it. */
    void reset() {
        started = false;
    }

    /** @return the combined position, in mechanism units. */
    double get() {
        long now = clock.getAsLong();
        double relativeNow = relative.getAsDouble();
        if (!started) {
            estimate = absolute.applyAsDouble(startReference);
            lastRelative = relativeNow;
            lastNanos = now;
            disagreement = 0;
            started = true;
            return estimate;
        }
        estimate += relativeNow - lastRelative;
        lastRelative = relativeNow;
        double absoluteNow = absolute.applyAsDouble(estimate);
        disagreement = absoluteNow - estimate;
        double seconds = (now - lastNanos) / 1e9;
        lastNanos = now;
        if (seconds > 0) {
            estimate += (1 - Math.exp(-seconds / timeConstantSeconds)) * disagreement;
        }
        return estimate;
    }

    /**
     * @return how far the absolute sensor disagreed with the relative one at the last read, before
     * correcting. Hovering near 0 is healthy; a gap that grows as the mechanism moves means one of the scales is off; jumps are slips.
     */
    double getDisagreement() {
        return disagreement;
    }
}
