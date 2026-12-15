# SmartDigitalChannel

`org.firstinspires.ftc.teamcode.hardware.SmartDigitalChannel`

Reads or drives a digital channel. The electrical high state can indicate either active or inactive depending on the sensor.

## Methods

### getMode

`Mode getMode()`

Returns the configured input or output mode.

### setMode

`void setMode(Mode mode)`

`void setMode(DigitalChannelController.Mode mode)`

Changes the mode and invalidates the state cache. Use `DigitalChannel.Mode`. The controller-mode overload is deprecated.

### getState

`boolean getState()`

Returns the cached electrical state. `true` represents high.

### setState

`void setState(boolean state)`

Sets the output state and invalidates the cached reading. Select output mode first.

## SDK access

### getRaw

`DigitalChannel getRaw()`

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
