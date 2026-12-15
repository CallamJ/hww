# Find a device by name or port

Use `hardware` in an opmode or `hardware()` in a robot class. Each run has a separate [Hardware](reference/hardware.md) registry.

## Two ways to get a device

```java
SmartMotor intake = hardware.motor("intake");          // by robot configuration name
SmartMotor lift = hardware.expansionHub().motor(0);    // Expansion Hub motor port 0
SmartServo claw = hardware.controlHub().servo(2);      // Control Hub servo port 2
```

- **By name** uses the active robot configuration. An unknown name or a device of the wrong type causes `DeviceNotFoundException`. The message lists the configured names or the actual device type.
- **By port** requires a configured hub. The port itself can be unconfigured.

HWW creates the wrapper on first access. Repeated lookups return the same object. Name and port lookups share the wrapper when HWW can read the active configuration's port mapping.

If HWW cannot read the active configuration's port mapping, it logs a warning. Name and port lookups can then create separate wrappers for the same device. Use one lookup form consistently until the mapping is available.

## Work with a device

- [Motors and encoders](guides/motors.md) · [Servos](guides/servos.md)
- [Sensors and filters](guides/sensors.md) · [Vendor parts](guides/sensors.md#vendor-parts)
- [Cached readings and battery voltage](concepts/readings.md)

## Hubs and ports

```java
Hub control = hardware.controlHub();
Hub expansion = hardware.expansionHub();     // Requires exactly one Expansion Hub.
for (Hub hub : hardware.hubs()) {            // every hub in the robot configuration
    display.log.info(hub.getName());
}
```

| [Hub](reference/hub.md) device | Port numbers |
| --- | --- |
| Motor or independent encoder | 0–3 |
| Servo or continuous rotation servo | 0–5 |
| Analog input | 0–3 |
| Digital channel | 0–7 |
| I2C bus | 0–3 |

A REV touch sensor uses the second digital pin on its connector. The connector labeled 0–1 uses port 1 for the switch.

An unconfigured motor port uses the SDK's unspecified motor type and generic hub gains. The SDK reverses some configured motor types, including goBILDA Yellow Jackets and REV HD Hex and Core Hex motors. Recheck direction after adding or removing a motor in the configuration.

An unconfigured color sensor port defaults to a REV Color Sensor V3. Pass the SDK class to `hub.colorSensor(bus, sensorType)` for another sensor.

<details markdown="1">
<summary>All device types by name and port</summary>

| By name on `hardware` | By port on a hub | Return type |
| --- | --- | --- |
| `motor(name)` | `motor(port)` | [SmartMotor](reference/smart-motor.md) |
| `encoder(name)` | `encoder(port)` | [SmartEncoder](reference/smart-encoder.md) |
| `motors(names...)` | `motors(ports...)` | [MotorGroup](reference/motor-group.md) |
| `servo(name)` | `servo(port)` | [SmartServo](reference/smart-servo.md) |
| `crServo(name)` | `crServo(port)` | [SmartCRServo](reference/smart-cr-servo.md) |
| `crServos(names...)` | `crServos(ports...)` | [CRServoGroup](reference/cr-servo-group.md) |
| `analog(name)` | `analog(port)` | [SmartAnalogInput](reference/smart-analog-input.md) |
| `digital(name)` | `digital(port)` | [SmartDigitalChannel](reference/smart-digital-channel.md) |
| `touchSensor(name)` | `touchSensor(port)` | [SmartTouchSensor](reference/smart-touch-sensor.md) |
| `colorSensor(name)` | `colorSensor(bus)` | [SmartColorSensor](reference/smart-color-sensor.md) |
| `camera(name, pose)` | — | [SmartCamera](reference/smart-camera.md) |
| `limelight(name)`, `limelight()`, `limelightAt(address)` | — | [SmartLimelight3A](reference/smart-limelight3-a.md) |
| `raw(type, name)` | — | Configured SDK type |

</details>

## SDK devices

```java
IMU imu = hardware.raw(IMU.class, "imu");               // any SDK device, by its SDK class
SmartMotor intake = hardware.motor("intake");
intake.getRaw().setTargetPositionTolerance(10);         // the SDK object behind a wrapper
```

[Hardware.raw](reference/hardware.md#raw) returns a configured SDK device. [WrappedDevice.getRaw](reference/wrapped-device.md#getraw) exposes the SDK object behind a wrapper. Direct SDK access bypasses HWW's wrapper cache. The raw motor counts from the hub zero. For SDK libraries, pass `hardware.getHardwareMap()` or `hardwareMap()` in a robot class.
