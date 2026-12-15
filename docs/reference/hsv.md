# Hsv

`org.firstinspires.ftc.teamcode.hardware.Hsv`

A color expressed as hue, saturation and value. Use [SmartColorSensor](smart-color-sensor.md) or [SmartCameraColorSensor](smart-camera-color-sensor.md) to obtain a measured color.

## Construction and methods

### Constructor

`Hsv(float hue, float saturation, float value)`

Stores the supplied hue in degrees and the two normalized channels.

### getHue

`float getHue()`

Returns hue in degrees on a 360° scale.

### getSaturation

`float getSaturation()`

Returns saturation on a 0–1 scale.

### getValue

`float getValue()`

Returns brightness on a 0–1 scale.

### toString

`String toString()`

Formats hue with one decimal and the other two channels with two decimals.

## Related pages

[Sensors](../hardware.md#sensors) · [Class index](README.md) · [Method index](methods.md)
