package org.firstinspires.ftc.teamcode.hardware.gobilda;

import org.firstinspires.ftc.teamcode.hardware.Gearing;

/**
 * goBILDA parts, as {@link Gearing} starting points:
 * <pre>{@code
 * .unitsPerTick(GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick())
 * }</pre>
 * Ratios are computed from goBILDA's published planetary stage formulas, built from stages of
 * (1 + 46/17) and (1 + 46/11), rather than the rounded ratio on the label. For example the 84 RPM
 * motor is 71.165:1, which goBILDA labels 71.2:1.
 */
public final class GoBilda {
    /** Encoder ticks per revolution of a Yellow Jacket motor's own shaft, before the gearbox. */
    public static final double YELLOW_JACKET_TICKS_PER_MOTOR_REV = 28;

    private static final double SMALL_STAGE = 1 + 46.0 / 17; // the "3.7:1" stage
    private static final double LARGE_STAGE = 1 + 46.0 / 11; // the "5.2:1" stage

    private GoBilda() {
    }

    /**
     * A Yellow Jacket motor (5202, 5203 or 5204 series) by its rated speed, measured at the gearbox
     * output: 6000, 1620, 1150, 435, 312, 223, 117, 84, 60, 43 or 30 RPM.
     */
    public static Gearing yellowJacket(int rpm) {
        return Gearing.encoder(YELLOW_JACKET_TICKS_PER_MOTOR_REV).gearbox(yellowJacketRatio(rpm));
    }

    /** @return the exact gearbox ratio of the Yellow Jacket rated at {@code rpm}, e.g. 19.2032 for 312. */
    public static double yellowJacketRatio(int rpm) {
        switch (rpm) {
            case 6000: return 1;
            case 1620: return SMALL_STAGE;
            case 1150: return LARGE_STAGE;
            case 435: return SMALL_STAGE * SMALL_STAGE;
            case 312: return SMALL_STAGE * LARGE_STAGE;
            case 223: return LARGE_STAGE * LARGE_STAGE;
            case 117: return SMALL_STAGE * SMALL_STAGE * SMALL_STAGE;
            case 84: return SMALL_STAGE * SMALL_STAGE * LARGE_STAGE;
            case 60: return SMALL_STAGE * LARGE_STAGE * LARGE_STAGE;
            case 43: return LARGE_STAGE * LARGE_STAGE * LARGE_STAGE;
            case 30: return SMALL_STAGE * SMALL_STAGE * SMALL_STAGE * SMALL_STAGE;
            default:
                throw new IllegalArgumentException("No Yellow Jacket is rated " + rpm
                        + " RPM; use 6000, 1620, 1150, 435, 312, 223, 117, 84, 60, 43 or 30");
        }
    }
}
