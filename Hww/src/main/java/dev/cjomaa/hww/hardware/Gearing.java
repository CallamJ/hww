package dev.cjomaa.hww.hardware;

import androidx.annotation.NonNull;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

import java.util.Locale;

/**
 * Converts encoder ticks to mechanism units. Start with the motor or encoder, then add the
 * gears, pulleys or spool between its shaft and the mechanism.
 * <pre>{@code
 * // Arm driven by a 312 RPM Yellow Jacket through a 20-tooth to 60-tooth gear pair
 * double armDegreesPerTick = GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick();
 *
 * // Encoder with 1024 ticks per revolution, mounted directly on a flywheel
 * double flywheelRpmPerTick = Gearing.encoder(1024).rpmPerTick();
 * }</pre>
 * Pass the scale to the position or velocity control's {@code unitsPerTick} setter.
 * Vendor helpers such as {@code GoBilda.yellowJacket(312)} and {@code Rev.hdHex(4, 3)} include
 * the exact gearbox ratios. For other encoders, supply the tick count per revolution of the
 * measured shaft. One SDK motor type can represent several gearboxes with different tick counts.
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
     * Adds a reduction between shafts. For example, a reduction of 5 means the input shaft turns
     * five times per output revolution. Use the actual ratio when the gearbox label is rounded.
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
            return String.format(Locale.US, "Gearing.Linear(%.2f ticks/in, %.5f in/tick)", ticksPerInch(),
                    inchesPerTick());
        }
    }
}
