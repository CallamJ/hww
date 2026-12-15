package dev.cjomaa.hww.hardware.rev;

import android.annotation.SuppressLint;
import androidx.annotation.IntDef;
import dev.cjomaa.hww.hardware.Gearing;
import dev.cjomaa.hww.hardware.SmartAnalogInput;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * REV Robotics parts. Methods that take a hardware handle build a device on it; the others are
 * {@link Gearing} starting points:
 * <pre>{@code
 * RevPotentiometer pot = Rev.potentiometer(hub.analog(1));
 * .unitsPerTick(Rev.hdHex(4, 3).stage(15, 45).degreesPerTick())   // HD Hex with "4:1" and "3:1" cartridges
 * .unitsPerTick(Rev.throughBore().degreesPerTick())               // Through Bore on the output shaft
 * }</pre>
 * UltraPlanetary cartridges are named by their nominal ratio but use their actual one: "3:1" is
 * 84:29, "4:1" is 76:21 and "5:1" is 68:13, per REV's cartridge details.
 */
public final class Rev {
    /** Encoder ticks per revolution of an HD Hex motor's own shaft, before any gearbox. */
    public static final double HD_HEX_TICKS_PER_MOTOR_REV = 28;
    /** Encoder ticks per revolution of a Core Hex motor's output shaft. */
    public static final double CORE_HEX_TICKS_PER_REV = 288;
    /** Ticks per revolution of a Through Bore Encoder in quadrature mode. */
    public static final double THROUGH_BORE_TICKS_PER_REV = 8192;

    private Rev() {
    }

    /**
     * The nominal ratios printed on UltraPlanetary cartridges, so Android Studio and lint flag any
     * other number. A constant of your own needs it too.
     */
    @Retention(RetentionPolicy.SOURCE)
    @IntDef({3, 4, 5})
    public @interface UltraPlanetaryCartridge {
    }

    /** The REV Potentiometer on {@code input}'s port. Make one per sensor and keep it, since it holds the zero offset. */
    public static RevPotentiometer potentiometer(SmartAnalogInput input) {
        return new RevPotentiometer(input);
    }

    /** @param offset added to the angle, in degrees: the calibration that makes the mechanism's zero read 0. */
    public static RevPotentiometer potentiometer(SmartAnalogInput input, double offset) {
        return new RevPotentiometer(input, offset);
    }

    /**
     * An HD Hex motor with UltraPlanetary cartridges, listed by the nominal ratio on each
     * (3, 4 or 5), in any order. With none, the bare motor.
     */
    public static Gearing hdHex(@UltraPlanetaryCartridge int... ultraPlanetaryCartridges) {
        Gearing gearing = Gearing.encoder(HD_HEX_TICKS_PER_MOTOR_REV);
        for (int cartridge : ultraPlanetaryCartridges) {
            gearing = gearing.gearbox(ultraPlanetaryRatio(cartridge));
        }
        return gearing;
    }

    /** @return the actual ratio of the UltraPlanetary cartridge labelled {@code nominal}:1. */
    @SuppressLint("SwitchIntDef") // the cases are the ratios themselves; there are no named constants
    public static double ultraPlanetaryRatio(@UltraPlanetaryCartridge int nominal) {
        switch (nominal) {
            case 3:
                return 84.0 / 29;
            case 4:
                return 76.0 / 21;
            case 5:
                return 68.0 / 13;
            default:
                throw new IllegalArgumentException(
                        "UltraPlanetary cartridges are 3:1, 4:1 or 5:1, not " + nominal + ":1");
        }
    }

    /** A Core Hex motor, counted at its output shaft. */
    public static Gearing coreHex() {
        return Gearing.encoder(CORE_HEX_TICKS_PER_REV);
    }

    /** A Through Bore Encoder on the shaft it measures. */
    public static Gearing throughBore() {
        return Gearing.encoder(THROUGH_BORE_TICKS_PER_REV);
    }
}
