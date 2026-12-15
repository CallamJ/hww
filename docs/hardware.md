# Hardware lookup and readings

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

## What you can get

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

## Readings are taken once per loop

By default, HWW refreshes cached readings at the start of each loop. Repeated reads of the same cached value return the same sample. Motor positions, velocities, analog inputs and digital channels are available in the hub's bulk reading.

[SmartMotor.getCurrent](reference/smart-motor.md#getcurrent) sends a separate hub request on every call. For a threshold check, [isOverCurrent](reference/smart-motor.md#isovercurrent) uses the bulk reading and requires no additional request.

Each I2C sensor, including a color sensor, requires separate communication. Use `VALID_UNTIL_INVALIDATED` to read a sensor only on its first access in each loop.

```java
SmartColorSensor color = hardware.colorSensor("color");
color.setCachingStrategy(Caching.Strategy.VALID_UNTIL_INVALIDATED);   // read on first access each loop
```

The [cache strategy](reference/caching-strategy.md) controls when the wrapper reads its input. The hub's bulk cache can still return the same underlying sample throughout a loop.

## Motors

```java
SmartMotor lift = hardware.motor("lift");
lift.setDirection(Direction.REVERSE);    // positive power, and positive counts, now go the other way
lift.setBrake(true);                     // brake at zero power instead of coasting
lift.setPower(0.5);                      // -1 to 1

int ticks = lift.getPosition();          // encoder ticks from this motor's zero
double speed = lift.getVelocity();       // ticks per second
lift.resetEncoder();                     // this position now reads 0, until the opmode ends
```

- [setDirection](reference/smart-motor.md#setdirection) reverses power and encoder direction together.
- [resetEncoder](reference/smart-motor.md#resetencoder) sets a software zero for this opmode. [resetHubCount](reference/smart-motor.md#resethubcount) stops the motor for a hub reset that persists into later opmodes. See [Encoder zeros](concepts/encoder-zeros.md).
- [getVelocity](reference/smart-motor.md#getvelocity) corrects the hub's 16-bit velocity wrap above 32,767 ticks/s.
- For a position or speed target, [build one control](reference/smart-motor.md#control-builders). Once a control owns the motor, use its methods for all output.

The [SmartMotor reference](reference/smart-motor.md) covers current alerts, power, brake behavior, encoder access and the underlying SDK motor.

## Encoders

```java
SmartEncoder liftEncoder = lift.getEncoder();                      // follows the motor it belongs to
SmartEncoder deadWheel = hardware.encoder("leftFront");            // stands alone, on that motor's port
SmartEncoder turretEncoder = hardware.controlHub().encoder(3);     // the same, by port

deadWheel.setDirection(Direction.REVERSE);
deadWheel.reset();                           // reads 0 here
int wheelTicks = deadWheel.getPosition();
```

| Behavior | `motor.getEncoder()` | `hardware.encoder(name)` or `hub.encoder(port)` |
| --- | --- | --- |
| Typical use | Motor encoder or an encoder on its mechanism | Independent measurement such as a dead wheel |
| Base reading | Motor direction and zero | Hub count and direction |
| Motor reversal or reset | Follows the motor | Reading stays independent |

Both [encoder views](reference/smart-encoder.md) support `getPosition()`, `getVelocity()`, `reset()`, `resetAs(position)`, `addOffset(ticks)` and `setDirection(...)`. Changes on the view affect only that encoder. See [Encoder zeros](concepts/encoder-zeros.md).

## Servos

```java
SmartServo claw = hardware.servo("claw");
claw.setPosition(0.7);                         // 0 to 1
claw.scaleRange(0.2, 0.8);                     // from now on, 0 to 1 means 0.2 to 0.8
claw.setDirection(Servo.Direction.REVERSE);

SmartCRServo roller = hardware.crServo("roller");
roller.setPower(1);                            // -1 to 1
```

[SmartServo.getPosition](reference/smart-servo.md#getposition) returns the last commanded position. A standard servo provides no shaft measurement. A [continuous rotation servo](reference/smart-cr-servo.md) requires an [external sensor](concepts/absolute-sensors.md#use-a-sensor-as-the-main-input) for closed-loop control.

## Sensors

```java
SmartColorSensor color = hardware.colorSensor("color");
Hsv hsv = color.getHsv();                                 // hue 0-360, saturation and value 0-1
double inches = color.getDistance(DistanceUnit.INCH);     // on sensors that also measure distance

SmartTouchSensor limit = hardware.touchSensor("limit");
boolean pressed = limit.isPressed();

SmartDigitalChannel beam = hardware.digital("beam");
boolean state = beam.getState();

SmartAnalogInput input = hardware.analog("sensor");
double volts = input.getVoltage();
```

- [SmartColorSensor](reference/smart-color-sensor.md) exposes normalized colors and adjustable gain. Check `hasDistanceSensing()` before using `getDistance` with an unfamiliar device.
- [SmartDigitalChannel](reference/smart-digital-channel.md) supports output through `setMode(...)` and `setState(...)`.
- [SmartAnalogInput.getRawVoltage](reference/smart-analog-input.md#getrawvoltage) returns the unfiltered reading.

Apply filters when configuring the sensor. Under the default caching strategy each update supplies one sample per loop.

```java
input.setFilter(new LowPassFilter(0.05));    // smooth the voltage over about 50 ms
color.setHsvRollingAverageWindow(5);         // average the last 5 color readings
```

## Vendor parts

Vendor factories add calibration and part-specific methods to general wrappers. Share one object per part to preserve offsets.

```java
RevPotentiometer pot = Rev.potentiometer(hardware.analog("armPot"));
double armAngle = pot.getAngle();                                  // degrees

AnalogEncoder absolute = new AnalogEncoder(hardware.analog("turretEncoder"));
double turretAngle = absolute.getAngle();                          // 0 up to 360 degrees

GoBildaLEDIndicator led = GoBilda.ledIndicator(hardware.servo("led"));
led.setColor(GoBildaLEDIndicator.IndicatorColor.GREEN);
```

| Part | Factory |
| --- | --- |
| goBILDA RGB indicator | [GoBilda.ledIndicator](reference/go-bilda.md#ledindicator) |
| REV potentiometer | [Rev.potentiometer](reference/rev.md#potentiometer) |
| Melonbotics analog encoder | [Melonbotics.analogEncoder](reference/melonbotics.md#analogencoder) |
| AndyMark Hex Bore analog encoder | [AndyMark.hexBoreAnalogEncoder](reference/andy-mark.md#hexboreanalogencoder) |
| Other analog encoder | [new AnalogEncoder(input)](reference/analog-encoder.md) and `setVoltageRange(min, max)` for ranges other than 0–3.3 V |

Use the [gearing factories](concepts/units.md) to convert quadrature ticks to mechanism units.

## Battery voltage

```java
double battery = hardware.getBatteryVoltage();
```

The first call starts monitoring. HWW samples and smooths the Control Hub input voltage every 100 ms by default. [getBatteryVoltage](reference/hardware.md#getbatteryvoltage) returns `NaN` until the first valid reading. See [Battery compensation](controls.md#battery-compensation).

## Anything else

```java
IMU imu = hardware.raw(IMU.class, "imu");               // any SDK device, by its SDK class
SmartMotor intake = hardware.motor("intake");
intake.getRaw().setTargetPositionTolerance(10);         // the SDK object behind a wrapper
```

[Hardware.raw](reference/hardware.md#raw) returns a configured SDK device. [WrappedDevice.getRaw](reference/wrapped-device.md#getraw) exposes the SDK object behind a wrapper. Direct SDK access bypasses HWW's wrapper cache. The raw motor counts from the hub zero. For SDK libraries, pass `hardware.getHardwareMap()` or `hardwareMap()` in a robot class.
