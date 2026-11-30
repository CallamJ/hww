package org.firstinspires.ftc.teamcode.hardware.rev;

import org.firstinspires.ftc.teamcode.hardware.SmartAnalogInput;
import org.firstinspires.ftc.teamcode.hardware.SmartPotentiometer;

/**
 * The REV Robotics Potentiometer, read through an analog port:
 * {@code new RevPotentiometer(hardware.getControlHub().getAnalogInput(1), offset)}.
 */
public class RevPotentiometer extends SmartPotentiometer {

    /**
     * @param input The analog input the potentiometer is plugged into.
     */
    public RevPotentiometer(SmartAnalogInput input) {
        super(input);
    }

    /**
     * @param input  The analog input the potentiometer is plugged into.
     * @param offset Added to the raw angle, in degrees.
     */
    public RevPotentiometer(SmartAnalogInput input, double offset) {
        super(input, offset);
    }

    @Override
    protected double voltageToAngle(double v){
        return -1.96682 * Math.pow(v, 3) - 7.04864 * Math.pow(v, 2) + 126.39282 * v;
    }
}
