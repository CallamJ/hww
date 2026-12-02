package org.firstinspires.ftc.teamcode.hardware.andymark;

import org.firstinspires.ftc.teamcode.hardware.AnalogEncoder;
import org.firstinspires.ftc.teamcode.hardware.Gearing;
import org.firstinspires.ftc.teamcode.hardware.SmartAnalogInput;

/**
 * AndyMark parts. Methods that take a hardware handle build a device on it; the others are
 * {@link Gearing} starting points. The HexBore Absolute Encoder (am-5200) has a quadrature output
 * (into a motor port's encoder input) and an absolute analog output (into an analog port); use
 * either or both:
 * <pre>{@code
 * AnalogEncoder absolute = AndyMark.hexBoreAnalogEncoder(hub.analog(0));
 * PositionControl turret = hub.motor(1).positionControl()
 *         .unitsPerTick(AndyMark.hexBore().degreesPerTick())
 *         .absolute(absolute, 1)          // its analog side, on the same shaft
 *         .startNear(0)                   // the turret's travel is centred on 0
 *         ...
 * }</pre>
 * Figures are from AndyMark's specifications: 4096 quadrature counts per revolution, and an analog
 * output of "0 -> ~1V" with a "scale factor to 3.3V" of 3.125, so its top is 3.3 / 3.125 = 1.056 V.
 * Zero is factory-aligned to the hex notch. With the signal in only about 1 V, the same electrical
 * noise is about three times as many degrees as on a full 0-3.3 V encoder.
 */
public final class AndyMark {
    /** HexBore quadrature counts per revolution as the hub counts them (1024 pulses, each counted 4 times). */
    public static final double HEX_BORE_TICKS_PER_REV = 4096;
    /** Voltage at the top of a turn on the HexBore's analog output: 3.3 V over AndyMark's scale factor of 3.125. */
    public static final double HEX_BORE_ANALOG_MAX_VOLTAGE = 3.3 / 3.125;

    private AndyMark() {
    }

    /** The HexBore Absolute Encoder's quadrature output, on the shaft it measures. */
    public static Gearing hexBore() {
        return Gearing.encoder(HEX_BORE_TICKS_PER_REV);
    }

    /** The HexBore Absolute Encoder's analog output, with its 0-1.056 V range set. */
    public static AnalogEncoder hexBoreAnalogEncoder(SmartAnalogInput input) {
        AnalogEncoder encoder = new AnalogEncoder(input);
        encoder.setVoltageRange(0, HEX_BORE_ANALOG_MAX_VOLTAGE);
        return encoder;
    }
}
