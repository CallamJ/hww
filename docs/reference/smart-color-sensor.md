# SmartColorSensor

`org.firstinspires.ftc.teamcode.hardware.SmartColorSensor`

Provides normalized color, HSV and optional range from a color sensor. Use [Hardware](hardware.md) or [Hub](hub.md) for lookup.

## Color and range

### getNormalizedColors

`NormalizedRGBA getNormalizedColors()`

Returns the cached normalized red, green, blue and alpha components.

### getHsv

`Hsv getHsv()`

Returns cached [Hsv](hsv.md) after per-channel filtering.

### hasDistanceSensing

`boolean hasDistanceSensing()`

Returns whether the sensor implements the SDK distance interface.

### getDistance

`double getDistance(DistanceUnit distanceUnit)`

Returns cached distance converted to the requested unit. Throws `IllegalStateException` on a device without distance sensing.

## Gain and filtering

### setGain

`void setGain(float gain)`

Sets the sensor gain. A nonpositive value throws `IllegalArgumentException`.

### getGain

`float getGain()`

Returns the SDK gain setting.

### setHsvFilters

`void setHsvFilters(DataFilter hueFilter, DataFilter saturationFilter, DataFilter valueFilter)`

Sets the filters for hue, saturation and value separately. Use `null` to disable a channel's filter.

### setHsvRollingAverageWindow

`void setHsvRollingAverageWindow(int window)`

Replaces the filters with rolling averages of the specified sample count. A nonpositive window disables averaging.

## SDK access

### getRaw

`NormalizedColorSensor getRaw()`

Returns the underlying SDK device.

### getManufacturer

`Manufacturer getManufacturer()`

Returns the manufacturer reported by the SDK.

### getDeviceName

`String getDeviceName()`

Returns the SDK device type name.

### getConnectionInfo

`String getConnectionInfo()`

Returns the SDK connection description.

### getVersion

`int getVersion()`

Returns the SDK device version.

### resetDeviceConfigurationForOpMode

`void resetDeviceConfigurationForOpMode()`

Restores the device's SDK opmode configuration. The SDK runs this reset before HWW initialization.

### close

`void close()`

Closes the underlying device. Device lifecycle is managed by the SDK and HWW.

## Related pages

[Sensors](../hardware.md#sensors) · [Class index](README.md) · [Method index](methods.md)
