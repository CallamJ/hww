# SmartServo

`org.firstinspires.ftc.teamcode.hardware.SmartServo`

Positional servo obtained from [Hardware](hardware.md) or [Hub](hub.md). The commanded position is a fraction of the configured range. A standard servo supplies no measured shaft position.

## Methods

### setPosition

`void setPosition(double position)`

Commands a logical position from 0 to 1 within the scaled range.

### getPosition

`double getPosition()`

Returns the last commanded logical position.

### scaleRange

`void scaleRange(double min, double max)`

Maps logical 0 and 1 to the supplied minimum and maximum within the servo's full range.

### setDirection

`void setDirection(Direction direction)`

Selects `Servo.Direction.FORWARD` or `Servo.Direction.REVERSE` for position mapping.

### getDirection

`Direction getDirection()`

Returns the SDK servo direction.

### getController

`ServoController getController()`

Returns the SDK servo controller.

### getPortNumber

`int getPortNumber()`

Returns the servo port number.

## SDK access

### getRaw

`Servo getRaw()`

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

[Servos](../hardware.md#servos) · [Class index](README.md) · [Method index](methods.md)
