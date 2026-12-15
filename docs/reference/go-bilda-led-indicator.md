# GoBildaLEDIndicator

`org.firstinspires.ftc.teamcode.hardware.gobilda.GoBildaLEDIndicator`

Maps a servo output to an indicator color. Create it with `GoBilda.ledIndicator(servo)`. Readings describe the commanded signal.

## Color selection

### setColor

`void setColor(IndicatorColor color)`

Selects a preset from [GoBildaLEDIndicator.IndicatorColor](go-bilda-led-indicator-indicator-color.md). A null value throws `IllegalArgumentException`.

### off

`void off()`

Selects the off preset.

### white

`void white()`

Selects the white preset.

### setSpectrum

`void setSpectrum(double value)`

Selects a point on the red-to-violet gradient, clipped to 0–1.

### setHue

`void setHue(double hueDegrees)`

Wraps hue in degrees. Values between violet (270°) and red (360°) select the closer endpoint.

### setPulseWidthMicros

`void setPulseWidthMicros(double micros)`

Maps 1100–1900 µs to the spectrum. Lower values select off and higher values select white.

## Output

### getServo

`SmartServo getServo()`

Returns the underlying [SmartServo](smart-servo.md).

### getPosition

`double getPosition()`

Returns the servo position.

### getPulseWidthMicros

`double getPulseWidthMicros()`

Converts the servo position back to a pulse width in microseconds.

### getSpectrum

`double getSpectrum()`

Returns the gradient position, with off mapped to zero and white to one.

### getHue

`double getHue()`

Returns the corresponding hue on the 0–270° scale.

### getColor

`IndicatorColor getColor()`

Returns the nearest preset by servo position.

## Related pages

[Vendor parts](../guides/sensors.md#vendor-parts) · [Class index](README.md) · [Method index](methods.md)
