package org.firstinspires.ftc.teamcode.hardware;

import androidx.annotation.NonNull;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

import java.util.Locale;

/**
 * Works out a mechanism's units per encoder tick from its parts, for
 * {@code PositionControl.Builder.unitsPerTick} and {@code VelocityControl.Builder.unitsPerTick}.
 * Start from the encoder, add every stage between it and the mechanism, then ask for the units:
 * <pre>{@code
 * // goBILDA 312 RPM motor (19.2:1) driving an arm through a 20-tooth to 60-tooth gear pair
 * .unitsPerTick(Gearing.encoder(28).gearbox(19.2).stage(20, 60).degreesPerTick())
 *
 * // REV Through Bore encoder on the arm shaft itself: nothing in between
 * .unitsPerTick(Gearing.encoder(8192).degreesPerTick())
 *
 * // Lift: same motor winding a 1.5 inch spool
 * .unitsPerTick(Gearing.encoder(28).gearbox(19.2).spool(1.5, DistanceUnit.INCH).inchesPerTick())
 *
 * // Flywheel speed in RPM, for a VelocityControl
 * .unitsPerTick(Gearing.encoder(28).rpmPerTick())
 * }</pre>
 * Each step returns a new {@code Gearing}, so a shared start such as
 * {@code Gearing.encoder(28).gearbox(19.2)} can be kept and reused.
 * <p>
 * For common motors and encoders, start from the vendor helpers instead, which use the exact
 * ratios: {@code GoBilda.yellowJacket(312)}, {@code Rev.hdHex(4, 3)}, {@code Rev.coreHex()},
 * {@code Rev.throughBore()}.
 * <p>
 * Don't take tick counts from the motor's configured type: the SDK has one type for the whole
 * goBILDA 5202/3/4 series that assumes the 60 RPM gearbox, and REV's UltraPlanetary type assumes 20:1.
 */
public final class Gearing {
    private final double ticksPerRevolution;

    private Gearing(double ticksPerRevolution) {
        this.ticksPerRevolution = ticksPerRevolution;
    }

    /**
     * Starts from the encoder: how many ticks it counts per revolution of the shaft it measures.
     * Encoders on FTC motors (goBILDA Yellow Jacket, REV HD Hex) count 28 per revolution of the
     * motor itself, before any gearbox; a REV Through Bore counts 8192; a REV Core Hex counts 288
     * at its output. A sensor that reports degrees, such as {@code AnalogEncoder.getTotalAngle()},
     * counts 360.
     */
    public static Gearing encoder(double ticksPerRevolution) {
        requirePositive(ticksPerRevolution, "ticksPerRevolution");
        return new Gearing(ticksPerRevolution);
    }

    /**
     * Adds a gearbox, e.g. {@code 19.2} for a 19.2:1 goBILDA gearbox or {@code 3.61} for a REV
     * UltraPlanetary "4:1" cartridge (use the actual ratio, not the nominal one). The ratio printed on
     * a goBILDA motor is rounded; for the exact count use {@code Gearing.encoder(537.7)} from the
     * product page instead.
     */
    public Gearing gearbox(double reduction) {
        requirePositive(reduction, "reduction");
        return new Gearing(ticksPerRevolution * reduction);
    }

    /**
     * Adds a gear, sprocket or belt pulley pair: {@code driver} is the tooth count on the motor's
     * side, {@code driven} the tooth count on the mechanism's side. {@code stage(20, 60)} slows the
     * mechanism to a third of the speed.
     */
    public Gearing stage(double driver, double driven) {
        requirePositive(driver, "driver");
        requirePositive(driven, "driven");
        return new Gearing(ticksPerRevolution * driven / driver);
    }

    /** @return encoder ticks per revolution of the mechanism. */
    public double ticksPerRevolution() {
        return ticksPerRevolution;
    }

    /** @return degrees the mechanism turns per tick; degrees per second per tick/second for velocity. */
    public double degreesPerTick() {
        return 360 / ticksPerRevolution;
    }

    public double radiansPerTick() {
        return 2 * Math.PI / ticksPerRevolution;
    }

    public double revolutionsPerTick() {
        return 1 / ticksPerRevolution;
    }

    /** @return the {@code unitsPerTick} that makes a {@code VelocityControl} work in revolutions per minute. */
    public double rpmPerTick() {
        return 60 / ticksPerRevolution;
    }

    /** Ends in a spool winding string or a wheel rolling along: each revolution moves its circumference. */
    public Linear spool(double diameter, DistanceUnit unit) {
        requirePositive(diameter, "diameter");
        return new Linear(ticksPerRevolution, unit.toInches(Math.PI * diameter));
    }

    /** Same as {@link #spool}, for a wheel. */
    public Linear wheel(double diameter, DistanceUnit unit) {
        return spool(diameter, unit);
    }

    /**
     * Ends in a belt or chain pulling a carriage: each revolution moves {@code teeth} times the
     * {@code pitch}, e.g. {@code pulley(20, 5, DistanceUnit.MM)} for a 20-tooth pulley on 5 mm pitch belt.
     */
    public Linear pulley(double teeth, double pitch, DistanceUnit unit) {
        requirePositive(teeth, "teeth");
        requirePositive(pitch, "pitch");
        return new Linear(ticksPerRevolution, unit.toInches(teeth * pitch));
    }

    /** Ends in anything else that moves a known distance per revolution, e.g. a leadscrew's lead. */
    public Linear distancePerRevolution(double distance, DistanceUnit unit) {
        requirePositive(distance, "distance");
        return new Linear(ticksPerRevolution, unit.toInches(distance));
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "Gearing(%.2f ticks/rev, %.5f deg/tick)", ticksPerRevolution, degreesPerTick());
    }

    private static void requirePositive(double value, String name) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    /** A {@link Gearing} that ends in straight-line motion. */
    public static final class Linear {
        private final double ticksPerRevolution;
        private final double inchesPerRevolution;

        private Linear(double ticksPerRevolution, double inchesPerRevolution) {
            this.ticksPerRevolution = ticksPerRevolution;
            this.inchesPerRevolution = inchesPerRevolution;
        }

        /** @return distance moved per tick; distance per second per tick/second for velocity. */
        public double distancePerTick(DistanceUnit unit) {
            return unit.fromInches(inchesPerRevolution / ticksPerRevolution);
        }

        public double inchesPerTick() {
            return distancePerTick(DistanceUnit.INCH);
        }

        /** @return encoder ticks per inch of travel, handy for checking against a tape measure. */
        public double ticksPerInch() {
            return ticksPerRevolution / inchesPerRevolution;
        }

        @NonNull
        @Override
        public String toString() {
            return String.format(Locale.US, "Gearing.Linear(%.2f ticks/in, %.5f in/tick)", ticksPerInch(), inchesPerTick());
        }
    }
}
