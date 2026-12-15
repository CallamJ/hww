# SmartCameraColorSensor

`org.firstinspires.ftc.teamcode.hardware.SmartCameraColorSensor`

Computes the predominant color in a camera region. Create one through [SmartCamera](smart-camera.md). A reading corresponds to a processor result and can span multiple opmode loops.

## Methods

### getReading

`CameraColorReading getReading()`

Returns a [SmartCameraColorSensor.CameraColorReading](smart-camera-color-sensor-camera-color-reading.md) for the latest analysis. Repeated calls reuse the same reading until the analysis changes.

### getHsv

`Hsv getHsv()`

Returns the filtered [Hsv](hsv.md) from that reading.

### setHsvFilters

`void setHsvFilters(DataFilter hueFilter, DataFilter saturationFilter, DataFilter valueFilter)`

Sets the filters for hue, saturation and value separately. Use `null` to disable a channel's filter.

### setHsvRollingAverageWindow

`void setHsvRollingAverageWindow(int window)`

Replaces the filters with rolling averages of the specified sample count. A nonpositive window disables averaging.

## Camera access

### getProcessor

`PredominantColorProcessor getProcessor()`

Returns the SDK predominant color processor.

### getVisionPortal

`VisionPortal getVisionPortal()`

Returns the vision portal that runs the processor.

### getCamera

`SmartCamera getCamera()`

Returns the source camera.

### close

`void close()`

Closes the vision portal. HWW registers cleanup when the sensor is created.

## Related pages

[Read a color](../guides/webcam.md#read-a-color) · [Class index](README.md) · [Method index](methods.md)
