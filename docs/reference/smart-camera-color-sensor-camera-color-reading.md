# CameraColorReading for SmartCameraColorSensor

`org.firstinspires.ftc.teamcode.hardware.SmartCameraColorSensor.CameraColorReading`

Color channels from a single analysis. Array methods return copies.

## Methods

### getRgb

`int[] getRgb()`

Returns red, green and blue in the range 0–255.

### getHsvOpenCv

`int[] getHsvOpenCv()`

Returns unfiltered OpenCV hue (0–180), saturation and value (0–255).

### getYCrCb

`int[] getYCrCb()`

Returns luminance, red chroma and blue chroma, each 0–255.

### getHsv

`Hsv getHsv()`

Returns filtered [Hsv](hsv.md) with hue in degrees and normalized saturation and value.

### toString

`String toString()`

Formats RGB and HSV together.

## Related pages

[Read a color](../guides/webcam.md#read-a-color) · [Class index](README.md) · [Method index](methods.md)
