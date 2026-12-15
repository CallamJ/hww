# AnalogEncoder

`org.firstinspires.ftc.teamcode.hardware.AnalogEncoder`

Converts an analog voltage that repeats once per revolution to degrees. HWW tracks turns when the input belongs to a hardware registry. Motion between samples must be less than half a revolution for unambiguous tracking.

## Calibration

### Constructor

`AnalogEncoder(SmartAnalogInput input)`

Uses zero volts and the input's maximum voltage as the endpoints of one turn.

### setVoltageRange

`void setVoltageRange(double minVoltage, double maxVoltage)`

Sets the low and high voltages for a turn and restarts the turn count. The minimum must be below the maximum or `IllegalArgumentException` is thrown.

### setDirection

`void setDirection(Direction direction)`

Sets positive rotation and restarts the turn count. The default is `FORWARD`. A null direction throws `IllegalArgumentException`.

### getDirection

`Direction getDirection()`

Returns the current [Direction](direction.md).

### setOffset

`void setOffset(double offset)`

Adds the given degrees after applying direction. Restarts the turn count.

### getOffset

`double getOffset()`

Returns the degree offset.

### reset

`void reset()`

Calibrates the current angle and total angle to zero.

### clearOffset

`void clearOffset()`

Removes the calibration offset and restarts the turn count.

## Readings

### getAngle

`double getAngle()`

Returns the calibrated angle in degrees from 0 inclusive to 360 exclusive.

### getAngleNear

`double getAngleNear(double reference)`

Returns the equivalent angle in the interval from `reference - 180` inclusive to `reference + 180` exclusive.

### getTotalAngle

`double getTotalAngle()`

Returns the calibrated angle plus whole turns since tracking began. The value can be negative.

### getRawAngle

`double getRawAngle()`

Returns degrees derived from voltage before direction and offset, wrapped to one turn.

### getVoltage

`double getVoltage()`

Returns unfiltered input volts.

### getInput

`SmartAnalogInput getInput()`

Returns the underlying [SmartAnalogInput](smart-analog-input.md).

## Related pages

[Absolute sensors](../concepts/absolute-sensors.md) · [Class index](README.md) · [Method index](methods.md)
