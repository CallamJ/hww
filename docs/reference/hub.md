# Hub

`org.firstinspires.ftc.teamcode.hardware.Hub`

Lookup by zero-based port on a configured hub. With an available port mapping, configured ports share wrappers with [Hardware](hardware.md) name lookups. An out-of-range port throws `IllegalArgumentException`.

## Hub identity

### getName

`String getName()`

Returns the hub name used for device descriptions and diagnostics.

### isControlHub

`boolean isControlHub()`

Returns whether this is the Control Hub.

### getModule

`LynxModule getModule()`

Returns the underlying SDK `LynxModule`. HWW manages its bulk cache.

### toString

`String toString()`

Returns the hub description for logging.

## Motor and servo ports

### motor

`SmartMotor motor(int port)`

Returns a [SmartMotor](smart-motor.md) on port 0–3. Unconfigured ports use the SDK's unspecified motor type.

### encoder

`SmartEncoder encoder(int port)`

Returns an independent [SmartEncoder](smart-encoder.md) on motor port 0–3.

### motors

`MotorGroup motors(int firstPort, int... otherPorts)`

Creates a [MotorGroup](motor-group.md) from distinct motor ports on this hub.

### servo

`SmartServo servo(int port)`

Returns a [SmartServo](smart-servo.md) on servo port 0–5.

### crServo

`SmartCRServo crServo(int port)`

Returns a [SmartCRServo](smart-cr-servo.md) on servo port 0–5.

### crServos

`CRServoGroup crServos(int firstPort, int... otherPorts)`

Creates a [CRServoGroup](cr-servo-group.md) from distinct servo ports on this hub.

## Sensor ports

### analog

`SmartAnalogInput analog(int port)`

Returns a [SmartAnalogInput](smart-analog-input.md) on analog port 0–3.

### digital

`SmartDigitalChannel digital(int port)`

Returns a [SmartDigitalChannel](smart-digital-channel.md) on digital port 0–7.

### touchSensor

`SmartTouchSensor touchSensor(int port)`

Returns a [SmartTouchSensor](smart-touch-sensor.md) on digital port 0–7. A REV touch sensor uses the second channel of its connector.

### colorSensor

`SmartColorSensor colorSensor(int bus)`

`SmartColorSensor colorSensor(int bus, Class<? extends NormalizedColorSensor> sensorType)`

Returns a [SmartColorSensor](smart-color-sensor.md) on I2C bus 0–3. The default for an unconfigured bus is REV Color Sensor V3. Supply the SDK sensor class for another model. Multiple configured color sensors on one bus require name lookup.

## Related pages

[Hubs and ports](../hardware.md#hubs-and-ports) · [Class index](README.md) · [Method index](methods.md)
