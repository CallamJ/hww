package org.firstinspires.ftc.teamcode.hardware;

/**
 * Turns an analog input into an absolute angle sensor. Subclasses supply the voltage-to-angle
 * curve for a particular potentiometer.
 * <p>
 * This holds no cache of its own: it reads the analog input's per-loop cached voltage, so build it
 * from a {@link SmartAnalogInput} you got from {@link Hardware} or a {@link Hub}. Build one per
 * physical sensor and share it, since the zero offset lives in this object.
 */
public abstract class SmartPotentiometer extends Device {
	private final SmartAnalogInput input;
	private double offsetToZero;

	/**
	 * @param input The analog input the potentiometer is plugged into.
	 */
	protected SmartPotentiometer(SmartAnalogInput input) {
		this(input, 0);
	}

	/**
	 * @param input  The analog input the potentiometer is plugged into.
	 * @param offset Added to the raw angle, in degrees.
	 */
	protected SmartPotentiometer(SmartAnalogInput input, double offset) {
		super(input.getName());
		this.input = input;
		this.offsetToZero = offset;
	}

	public SmartAnalogInput getInput(){
		return input;
	}

	public void setOffset(double offset){
		offsetToZero = offset;
	}

	/**
	 * Gets the current angle of the potentiometer, adjusted for the stored offset.
	 *
	 * @return The adjusted angular position in degrees.
	 */
	public double getAngle() {
		return getRawAngle() + offsetToZero;
	}

	/**
	 * Gets the raw angle of the potentiometer without applying any offset.
	 * This is calculated based on the sensor's voltage and the conversion factor.
	 *
	 * @return The raw angular position in degrees.
	 */
	public double getRawAngle() {
		return voltageToAngle(input.getVoltage());
	}

	/**
	 * Resets the potentiometer's zero position to the current raw angle.
	 * This effectively sets the current position as the new zero and saves the offset.
	 */
	public void reset() {
		offsetToZero = -getRawAngle();
	}

	/**
	 * Removes any previous offset of the angle.
	 */
	public void clearOffset() {
		offsetToZero = 0;
	}

	public double getOffset(){
		return offsetToZero;
	}

	public double getVoltage(){
		return input.getVoltage();
	}

	protected abstract double voltageToAngle(double v);
}
