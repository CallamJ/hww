# SmartTouchSensor

`org.firstinspires.ftc.teamcode.hardware.SmartTouchSensor`

Reads a configured touch sensor or a digital input through [Hub](hub.md). Both measurements use the device cache.

## Methods

### isPressed

`boolean isPressed()`

Returns `true` when the sensor is pressed.

### getValue

`double getValue()`

Returns the SDK pressure value from 0 to 1. A digital sensor reports only the endpoints.

## SDK access

### getRaw

`TouchSensor getRaw()`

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
