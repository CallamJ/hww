package org.firstinspires.ftc.teamcode.hardware.rev;

import org.firstinspires.ftc.teamcode.hardware.Gearing;

/**
 * REV Robotics parts, as {@link Gearing} starting points:
 * <pre>{@code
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
     * An HD Hex motor with UltraPlanetary cartridges, listed by the nominal ratio on each
     * (3, 4 or 5), in any order. With none, the bare motor.
     */
    public static Gearing hdHex(int... ultraPlanetaryCartridges) {
        Gearing gearing = Gearing.encoder(HD_HEX_TICKS_PER_MOTOR_REV);
        for (int cartridge : ultraPlanetaryCartridges) {
            gearing = gearing.gearbox(ultraPlanetaryRatio(cartridge));
        }
        return gearing;
    }

    /** @return the actual ratio of the UltraPlanetary cartridge labelled {@code nominal}:1. */
    public static double ultraPlanetaryRatio(int nominal) {
        switch (nominal) {
            case 3: return 84.0 / 29;
            case 4: return 76.0 / 21;
            case 5: return 68.0 / 13;
            default:
                throw new IllegalArgumentException("UltraPlanetary cartridges are 3:1, 4:1 or 5:1, not " + nominal + ":1");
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
