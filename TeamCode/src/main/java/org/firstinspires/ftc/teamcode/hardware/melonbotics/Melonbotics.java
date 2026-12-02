package org.firstinspires.ftc.teamcode.hardware.melonbotics;

import org.firstinspires.ftc.teamcode.hardware.AnalogEncoder;
import org.firstinspires.ftc.teamcode.hardware.Gearing;
import org.firstinspires.ftc.teamcode.hardware.SmartAnalogInput;

/**
 * Melonbotics parts. Methods that take a hardware handle build a device on it; the others are
 * {@link Gearing} starting points. The Encoder has a quadrature output (4-pin JST, into a motor
 * port's encoder input) and an absolute analog output (3-pin JST, into an analog port); use either
 * or both:
 * <pre>{@code
 * AnalogEncoder absolute = Melonbotics.analogEncoder(hub.analog(0));
 * PositionControl arm = hub.motor(1).positionControl()              // quadrature in motor port 1's encoder input
 *         .unitsPerTick(Melonbotics.encoder().degreesPerTick())       // encoder on the arm's shaft
 *         .absolute(absolute, 1)                                      // its analog side, one arm degree per degree
 *         .startNear(45)                                              // arm travels -30 to 120, so 45 is its middle
 *         ...
 * }</pre>
 * Figures are from Melonbotics' docs: 1024 quadrature cycles per revolution, and an analog output
 * from 0 V to 3.2 V when powered at 3.3 V. They don't state the analog direction or zero, so check
 * both and use {@code setDirection} and {@code reset()} as needed.
 */
public final class Melonbotics {
    /** Quadrature counts per revolution as the hub counts them: 1024 cycles, each counted 4 times. */
    public static final double ENCODER_TICKS_PER_REV = 4096;
    /** Voltage at the top of a turn on the Encoder's analog output, powered from the hub's 3.3 V. */
    public static final double ENCODER_ANALOG_MAX_VOLTAGE = 3.2;

    private Melonbotics() {
    }

    /** The Encoder's quadrature output, on the shaft it measures. */
    public static Gearing encoder() {
        return Gearing.encoder(ENCODER_TICKS_PER_REV);
    }

    /** The Encoder's analog output, with its 0-3.2 V range set. */
    public static AnalogEncoder analogEncoder(SmartAnalogInput input) {
        AnalogEncoder encoder = new AnalogEncoder(input);
        encoder.setVoltageRange(0, ENCODER_ANALOG_MAX_VOLTAGE);
        return encoder;
    }
}
