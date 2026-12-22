# Hardware

`dev.cjomaa.hww.hardware.Hardware`

Registry for one opmode. Use `hardware` in an opmode and `hardware()` in a robot. The first lookup creates a wrapper. Subsequent lookups of the same type and name return that object. A missing or incompatible configured device throws [DeviceNotFoundException](device-not-found-exception.md).

## Hubs and configuration

### Constructor

`Hardware(HardwareMap hardwareMap)`

Creates a hardware registry from the SDK map and enables manual bulk caching on the connected hubs. HWW constructs it automatically at INIT.

### getHardwareMap

`HardwareMap getHardwareMap()`

Returns the current SDK map for libraries such as Pedro Pathing.

### controlHub

`Hub controlHub()`

Returns the Control [Hub](hub.md). Throws `DeviceNotFoundException` if unavailable.

### expansionHub

`Hub expansionHub()`

Returns the only Expansion Hub. None causes `DeviceNotFoundException`. Multiple Expansion Hubs cause `IllegalStateException`. Use `hubs()` to select one.

### hubs

`List<Hub> hubs()`

Returns a read-only list of the connected hubs known at construction. Note that the order of this list can vary between runs and hubs are not guaranteed to be in any particular order.

## Motors and servos

### motor

`SmartMotor motor(String name)`

Returns a [SmartMotor](smart-motor.md) by configuration name.

### encoder

`SmartEncoder encoder(String name)`

Returns an independent [SmartEncoder](smart-encoder.md) on the named motor port. Its direction and zero are independent of the motor.

### motors

`MotorGroup motors(String firstName, String... otherNames)`

Returns a [MotorGroup](motor-group.md) with the first motor as its default measurement source. Each name must identify a different motor.

### servo

`SmartServo servo(String name)`

Returns a positional [SmartServo](smart-servo.md).

### crServo

`SmartCRServo crServo(String name)`

Returns a continuous rotation [SmartCRServo](smart-cr-servo.md).

### crServos

`CRServoGroup crServos(String firstName, String... otherNames)`

Returns a [CRServoGroup](cr-servo-group.md) of distinct continuous rotation servos.

## Sensors and cameras

### analog

`SmartAnalogInput analog(String name)`

Returns a [SmartAnalogInput](smart-analog-input.md) with raw and filtered voltage readings.

### digital

`SmartDigitalChannel digital(String name)`

Returns a [SmartDigitalChannel](smart-digital-channel.md) for input or output.

### touchSensor

`SmartTouchSensor touchSensor(String name)`

Returns a [SmartTouchSensor](smart-touch-sensor.md) with a cached pressed state.

### colorSensor

`SmartColorSensor colorSensor(String name)`

Returns a [SmartColorSensor](smart-color-sensor.md). Check distance support before reading range.

### camera

`SmartCamera camera(String name, Pose pose)`

Returns a [SmartCamera](smart-camera.md) with its mounting pose in SDK camera coordinates. The first lookup establishes the mounting pose.

### limelight

`SmartLimelight3A limelight(String name)`

`SmartLimelight3A limelight()`

The named overload uses a configured [SmartLimelight3A](smart-limelight3-a.md). The no-argument overload discovers a USB camera without blocking. More than one connected camera at lookup throws `IllegalStateException`. If several appear during discovery, HWW warns and returns no results until the choice is unambiguous.

### limelightAt

`SmartLimelight3A limelightAt(String address)`

Selects a camera by IPv4 address. Use this overload with multiple cameras. A malformed address throws `IllegalArgumentException`.

### raw

`<T> T raw(Class<T> type, String name)`

Returns the configured SDK object for the specified class and name. Calls on it bypass HWW's wrapper caches.

## Battery

### getBatteryVoltage

`double getBatteryVoltage()`

Returns smoothed volts, or `NaN` until a valid sample. The first call initiates a hub read. Later samples occur at loop start at most once per interval. Samples outside 7–20 V are ignored.

### setBatteryReadIntervalMs

`void setBatteryReadIntervalMs(long intervalMs)`

Sets the minimum interval between samples in milliseconds. The default is 100. A nonpositive interval throws `IllegalArgumentException`.

## Loop management

### setCachingStrategy

`void setCachingStrategy(Caching.Strategy strategy)`

Applies a [Caching.Strategy](caching-strategy.md) to caches already registered with this instance.

### invalidateCaches

`void invalidateCaches()`

Starts a new sample cycle. Clears hub bulk caches and refreshes or invalidates wrapper caches according to their strategies. HWW performs this at loop start.

### updateControls

`void updateControls()`

Runs registered controls in construction order. HWW calls it after scheduled commands during INIT and active loops.

### close

`void close()`

Releases resources created by the registry, including unconfigured I2C drivers and background workers. HWW calls it on exit.

## Related pages

[Hardware lookup and readings](../hardware.md) · [Class index](README.md) · [Method index](methods.md)
