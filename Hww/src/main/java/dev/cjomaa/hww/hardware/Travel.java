package dev.cjomaa.hww.hardware;

import androidx.annotation.NonNull;

/**
 * How a {@link PositionControl} mechanism is allowed to move, and so how a requested target is
 * turned into the position it actually goes to. The choice is made when the target is set.
 * <p>
 * The angle-based options assume degrees (positions repeating every 360); pass a period for other
 * units, e.g. 1 for revolutions or {@code 2 * Math.PI} for radians.
 * <p>
 * {@link #continuous} and {@link #wrapped} sometimes have two equally good ways to reach a target,
 * e.g. exactly half a turn away. So a noisy sensor or a target that wobbles each loop can't make the
 * mechanism flip between them, they keep their previous choice unless the other is better by more
 * than a margin: 1/36 of the period (10 degrees) by default; change it with {@link #hysteresis}.
 */
public final class Travel {
    private enum Kind { FREE, CONTINUOUS, WRAPPED, CLAMPED }

    private static final double DEFAULT_HYSTERESIS_FRACTION = 1.0 / 36;

    private final Kind kind;
    private final double min, max, period;
    private final double hysteresis;

    private Travel(Kind kind, double min, double max, double period, double hysteresis) {
        this.kind = kind;
        this.min = min;
        this.max = max;
        this.period = period;
        this.hysteresis = hysteresis;
    }

    /** No limits and no wrapping: the target is used as given. The default. */
    public static Travel free() {
        return new Travel(Kind.FREE, 0, 0, 0, 0);
    }

    /** Turns forever (slip-ring turret, swerve steering): takes the short way round. */
    public static Travel continuous() {
        return continuous(360);
    }

    /** {@link #continuous()} for positions that repeat every {@code period}. */
    public static Travel continuous(double period) {
        requirePositive(period);
        return new Travel(Kind.CONTINUOUS, 0, 0, period, period * DEFAULT_HYSTERESIS_FRACTION);
    }

    /**
     * Turns, but must stay within [min, max], e.g. a cabled turret: the target wraps to whichever
     * equivalent angle (the target ± whole turns) inside the range is nearest. If none is inside (only
     * possible with less than a full turn of range), goes to the end of the range nearest the target.
     * Unlike {@link #clamped}, asking for 350 with a range of -270 to 270 goes to -10, not 270.
     */
    public static Travel wrapped(double min, double max) {
        return wrapped(min, max, 360);
    }

    /** {@link #wrapped(double, double)} for positions that repeat every {@code period}. */
    public static Travel wrapped(double min, double max, double period) {
        requireRange(min, max);
        requirePositive(period);
        return new Travel(Kind.WRAPPED, min, max, period, period * DEFAULT_HYSTERESIS_FRACTION);
    }

    /**
     * Moves within [min, max] and doesn't wrap, e.g. an arm or lift with hard stops: targets outside
     * the range are clamped to its nearest end.
     */
    public static Travel clamped(double min, double max) {
        requireRange(min, max);
        return new Travel(Kind.CLAMPED, min, max, 0, 0);
    }

    /**
     * Sets how much better another way to reach the target must be before {@link #continuous} or
     * {@link #wrapped} switches to it, in position units (default 1/36 of the period). Raise it for
     * noisy sensors or targets; 0 always takes the strictly best way.
     *
     * @return a copy of this travel with the margin
     */
    public Travel hysteresis(double margin) {
        if (kind != Kind.CONTINUOUS && kind != Kind.WRAPPED) {
            throw new IllegalStateException("hysteresis only applies to Travel.continuous() and Travel.wrapped(...)");
        }
        if (!(margin >= 0)) {
            throw new IllegalArgumentException("margin must be 0 or more");
        }
        return new Travel(kind, min, max, period, margin);
    }

    /** @return the position to actually go to when {@code requested} is asked for from {@code current}. */
    double chooseTarget(double requested, double current) {
        return chooseTarget(requested, current, Double.NaN);
    }

    /**
     * @param previous the target chosen last time, or NaN if none
     * @return the position to actually go to when {@code requested} is asked for from {@code current}
     */
    double chooseTarget(double requested, double current, double previous) {
        switch (kind) {
            case CONTINUOUS: {
                double nearCurrent = current + wrap(requested - current);
                if (Double.isNaN(previous)) {
                    return nearCurrent;
                }
                return sticky(previous + wrap(requested - previous), nearCurrent, current);
            }
            case WRAPPED:
                return chooseWithinRange(requested, current, previous);
            case CLAMPED:
                return limitPosition(requested);
            default:
                return requested;
        }
    }

    /** Holding after a manual move must never pick an equivalent angle a whole turn away. */
    double limitPosition(double position) {
        return kind == Kind.CLAMPED || kind == Kind.WRAPPED
                ? Math.max(min, Math.min(max, position)) : position;
    }

    /** Positive power increases position. At either end, only allow power back into the range. */
    double manualPower(double power, double position) {
        if (kind != Kind.CLAMPED && kind != Kind.WRAPPED) {
            return power;
        }
        if (!Double.isFinite(position) || (position <= min && power < 0) || (position >= max && power > 0)) {
            return 0;
        }
        return power;
    }

    /**
     * For continuous travel: if the mechanism ended up more than half a turn plus the margin from
     * {@code target} (e.g. pushed round, or a sensor that wraps at ±180), returns the equivalent
     * target the short way from {@code current}; otherwise {@code target} unchanged.
     */
    double reanchor(double target, double current) {
        if (kind != Kind.CONTINUOUS) {
            return target;
        }
        double error = target - current;
        return Math.abs(error) > period / 2 + hysteresis ? current + wrap(error) : target;
    }

    /** @return the error to correct, consistent with {@link #reanchor}. */
    double error(double target, double current) {
        return reanchor(target, current) - current;
    }

    boolean isContinuous() {
        return kind == Kind.CONTINUOUS;
    }

    private double chooseWithinRange(double requested, double current, double previous) {
        double minTurns = Math.ceil((min - requested) / period);
        double maxTurns = Math.floor((max - requested) / period);
        if (minTurns > maxTurns) {
            // No equivalent angle fits: go to whichever end of the range is closest to the target, round
            // the circle, but keep the end chosen last time unless the other is closer by the margin.
            double toMin = Math.abs(wrap(requested - min));
            double toMax = Math.abs(wrap(requested - max));
            if (!Double.isNaN(previous)) {
                boolean preferMin = Math.abs(previous - min) <= Math.abs(previous - max);
                double toPreferred = preferMin ? toMin : toMax;
                double toOther = preferMin ? toMax : toMin;
                boolean switchEnds = toOther < toPreferred - hysteresis;
                return preferMin != switchEnds ? min : max;
            }
            return toMin <= toMax ? min : max;
        }
        double nearCurrent = requested + clampTurns((current - requested) / period, minTurns, maxTurns) * period;
        if (Double.isNaN(previous)) {
            return nearCurrent;
        }
        double nearPrevious = requested + clampTurns((previous - requested) / period, minTurns, maxTurns) * period;
        return sticky(nearPrevious, nearCurrent, current);
    }

    /** @return {@code preferred} unless {@code alternative} is closer to {@code current} by more than the margin. */
    private double sticky(double preferred, double alternative, double current) {
        return Math.abs(alternative - current) < Math.abs(preferred - current) - hysteresis ? alternative : preferred;
    }

    private static double clampTurns(double turns, double minTurns, double maxTurns) {
        return Math.max(minTurns, Math.min(maxTurns, Math.round(turns)));
    }

    /** @return {@code value} shifted by whole periods into [-period/2, period/2). */
    private double wrap(double value) {
        return value - period * Math.floor((value + period / 2) / period);
    }

    private static void requirePositive(double period) {
        if (!(period > 0)) {
            throw new IllegalArgumentException("period must be positive");
        }
    }

    private static void requireRange(double min, double max) {
        if (!(max > min)) {
            throw new IllegalArgumentException("max must be greater than min");
        }
    }

    @NonNull
    @Override
    public String toString() {
        switch (kind) {
            case CONTINUOUS:
                return "continuous(" + period + ").hysteresis(" + hysteresis + ")";
            case WRAPPED:
                return "wrapped(" + min + ", " + max + ", " + period + ").hysteresis(" + hysteresis + ")";
            case CLAMPED:
                return "clamped(" + min + ", " + max + ")";
            default:
                return "free";
        }
    }
}
