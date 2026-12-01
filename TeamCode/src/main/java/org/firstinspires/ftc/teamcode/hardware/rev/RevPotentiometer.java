package org.firstinspires.ftc.teamcode.hardware.rev;

import org.firstinspires.ftc.teamcode.hardware.Device;
import org.firstinspires.ftc.teamcode.hardware.SmartAnalogInput;

/**
 * The REV Robotics Potentiometer, read through an analog port. Get one from {@link Rev#potentiometer}:
 * {@code Rev.potentiometer(hardware.controlHub().analog(1), offset)}.
 * <p>
 * This holds no cache of its own: it reads the analog input's per-loop cached voltage, so build it
 * from a {@link SmartAnalogInput} you got from {@code Hardware} or a {@code Hub}. Build one per
 * physical sensor and share it, since the zero offset lives in this object.
 */
public class RevPotentiometer extends Device {
    private final SmartAnalogInput input;
    private double offsetToZero;

    /**
     * @param input The analog input the potentiometer is plugged into.
     */
    RevPotentiometer(SmartAnalogInput input) {
        this(input, 0);
    }

    /**
     * @param input  The analog input the potentiometer is plugged into.
     * @param offset Added to the raw angle, in degrees.
     */
    RevPotentiometer(SmartAnalogInput input, double offset) {
        super(input.getName());
        this.input = input;
        this.offsetToZero = offset;
    }

    public SmartAnalogInput getInput() {
        return input;
    }

    public void setOffset(double offset) {
        offsetToZero = offset;
    }

    /** @return the angle in degrees, with the offset added. */
    public double getAngle() {
        return getRawAngle() + offsetToZero;
    }

    /** @return the angle in degrees from the voltage alone, without the offset. */
    public double getRawAngle() {
        return voltageToAngle(input.getVoltage());
    }

    /** Makes the current position read 0 degrees. */
    public void reset() {
        offsetToZero = -getRawAngle();
    }

    /** Removes any offset. */
    public void clearOffset() {
        offsetToZero = 0;
    }

    public double getOffset() {
        return offsetToZero;
    }

    public double getVoltage() {
        return input.getVoltage();
    }

    /** REV's potentiometer isn't linear; this curve fits its voltage to its angle. */
    private static double voltageToAngle(double v) {
        return -1.96682 * Math.pow(v, 3) - 7.04864 * Math.pow(v, 2) + 126.39282 * v;
    }
}
