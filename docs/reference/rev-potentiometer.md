# RevPotentiometer

`org.firstinspires.ftc.teamcode.hardware.rev.RevPotentiometer`

Non-wrapping angle sensor created by [Rev](rev.md). Supply `pot::getAngle` to the position control's absolute input.

## Methods

### getInput

`SmartAnalogInput getInput()`

Returns the underlying [SmartAnalogInput](smart-analog-input.md).

### getAngle

`double getAngle()`

Returns the calibrated angle in degrees plus the offset.

### getRawAngle

`double getRawAngle()`

Converts the measured voltage to degrees using the sensor calibration curve, before the offset.

### setOffset

`void setOffset(double offset)`

Replaces the additive offset in degrees.

### reset

`void reset()`

Sets the offset so that the current angle reads zero.

### clearOffset

`void clearOffset()`

Restores an offset of zero.

### getOffset

`double getOffset()`

Returns the current additive offset.

### getVoltage

`double getVoltage()`

Returns the input reading in volts.

## Related pages

[Absolute sensors](../concepts/absolute-sensors.md) · [Class index](README.md) · [Method index](methods.md)
