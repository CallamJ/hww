# SmartEncoder

`org.firstinspires.ftc.teamcode.hardware.SmartEncoder`

An encoder view of a motor port. `motor.getEncoder()` follows the motor. `hardware.encoder(name)` and `hub.encoder(port)` return an independent view. A view's calibration does not change the motor.

## Readings

### getName

`String getName()`

Returns the motor configuration name or a port description.

### getPosition

`int getPosition()`

Returns signed ticks from this view's zero.

### getVelocity

`double getVelocity()`

Returns signed ticks per second using the motor port's corrected velocity.

### followsMotor

`boolean followsMotor()`

Returns `true` for a view from [SmartMotor](smart-motor.md) and `false` for an independent encoder.

## Direction and zero

### reset

`void reset()`

Makes the current position read zero for this opmode.

### resetAs

`void resetAs(int position)`

Makes the current reading equal the supplied position in ticks.

### addOffset

`void addOffset(int offset)`

Moves the zero by the given number of ticks. Adding 20 reduces a reading of 100 to 80.

### setDirection

`void setDirection(Direction direction)`

Sets the sign relative to the motor for a following view, or relative to the hub for an independent view. Reversal preserves the zero. Null throws `IllegalArgumentException`.

### getDirection

`Direction getDirection()`

Returns this view's own [Direction](direction.md) setting.

## Related pages

[Encoder zeros](../concepts/encoder-zeros.md) · [Class index](README.md) · [Method index](methods.md)
