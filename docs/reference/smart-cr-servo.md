# SmartCRServo

`org.firstinspires.ftc.teamcode.hardware.SmartCRServo`

Continuous rotation servo with power from −1 to 1. Add an external position or speed sensor for closed-loop operation.

## Methods

### setPower

`void setPower(double power)`

Applies direct power. Zero commands a stop. An assigned control owns this output.

### getPower

`double getPower()`

Returns the last power setting.

### setDirection

`void setDirection(Direction direction)`

Sets the SDK `DcMotorSimple.Direction` for positive power.

### getDirection

`Direction getDirection()`

Returns the configured SDK direction.

### positionControl

`PositionControl.Builder positionControl(DoubleSupplier position)`

Starts a [PositionControl.Builder](position-control-builder.md) using an external position measurement.

### velocityControl

`VelocityControl.Builder velocityControl(DoubleSupplier velocity)`

Starts a [VelocityControl.Builder](velocity-control-builder.md) using an external speed measurement.

### getController

`ServoController getController()`

Returns the SDK servo controller.

### getPortNumber

`int getPortNumber()`

Returns the servo port number.

## SDK access

### getRaw

`CRServo getRaw()`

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
