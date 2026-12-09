# Hardware

`hardware` hands out every device on the robot. It's a field in an opmode, and a method, `hardware()`, in a robot class.

## Two ways to get a device

```java
SmartMotor intake = hardware.motor("intake");          // by robot configuration name
SmartMotor lift = hardware.expansionHub().motor(0);    // by port: Expansion Hub motor port 0
SmartServo claw = hardware.controlHub().servo(2);      // Control Hub servo port 2
```

- **By name** uses the robot configuration on the Driver Station. If the name isn't configured as that kind of device, the opmode stops with a `DeviceNotFoundException`. It says what the name is configured as, or if the name doesn't exist, lists the names that do.
- **By port** needs nothing configured on that port, which is handy for testing and for a robot whose wiring is still changing. The hub itself still has to be in the active configuration.

Asking for the same device twice, by name or by port, gives you the same object. The first request creates it.

## Hubs and ports

```java
Hub control = hardware.controlHub();
Hub expansion = hardware.expansionHub();     // throws if there isn't exactly one
for (Hub hub : hardware.hubs()) {            // every hub in the robot configuration
    display.log.info(hub.getName());
}
```

Port numbers match the robot configuration screen:

| Kind | Ports |
| --- | --- |
| Motors, and their encoders | 0-3 |
| Servos | 0-5 |
| Analog inputs | 0-3 |
| Digital channels | 0-7 |
| I2C buses | 0-3 |

Three things differ on a port that isn't in the configuration:

- A motor starts as the SDK's unspecified motor type, so the hub's own control loops start from generic gains.
- That motor can also turn the opposite way from the same motor on a configured port. The SDK reverses some motor types, including goBILDA Yellow Jackets and REV HD Hex and Core Hex motors, and never the unspecified one. Check the direction again whenever a port moves into or out of the configuration.
- A color sensor is assumed to be a REV Color Sensor V3. If it isn't, pass its SDK class: `hub.colorSensor(bus, sensorType)`.

A REV touch sensor is read on the second pin of its connector, so one plugged into the "0-1" digital connector is port 1.

## What you can get

| From `hardware`, by name | From a hub, by port | You get |
| --- | --- | --- |
| `motor(name)` | `motor(port)` | `SmartMotor` |
| `encoder(name)` | `encoder(port)` | `SmartEncoder`: an encoder that only borrows a motor port |
| `motors(names...)` | `motors(ports...)` | `MotorGroup`: several motors on one mechanism |
| `servo(name)` | `servo(port)` | `SmartServo` |
| `crServo(name)` | `crServo(port)` | `SmartCRServo` |
| `crServos(names...)` | `crServos(ports...)` | `CRServoGroup` |
| `analog(name)` | `analog(port)` | `SmartAnalogInput` |
| `digital(name)` | `digital(port)` | `SmartDigitalChannel` |
| `touchSensor(name)` | `touchSensor(port)` | `SmartTouchSensor` |
| `colorSensor(name)` | `colorSensor(bus)` | `SmartColorSensor` |
| `camera(name, pose)` | | `SmartCamera`: see [Vision](vision.md) |
| `limelight(name)`, `limelight()`, `limelightAt(address)` | | `SmartLimelight3A`: see [Vision](vision.md) |
| `raw(type, name)` | | Any other SDK device |

## Readings are taken once per loop

HWW reads each device at the start of every loop and keeps the values for the whole loop. Reading a sensor twice in one loop gives the same answer both times, and the second read costs nothing, so read wherever it's convenient.

One call is different: `motor.getCurrent(...)` asks the hub every time it's called, which takes extra time. Keep it out of code that runs every loop unless you need it. `motor.isOverCurrent()` comes with the loop's normal readings and is free.

A device is read every loop from the moment you get it, whether or not anything uses the reading. A hub sends its motor, encoder, analog and digital readings together, so those cost nothing extra. An I2C sensor, such as a color sensor, is a separate and slower read. If you only need one now and then, have it read on demand:

```java
SmartColorSensor color = hardware.colorSensor("color");
color.setCachingStrategy(Caching.Strategy.VALID_UNTIL_INVALIDATED);   // read only in the loops that ask for it
```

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

- `setDirection` flips the power and the readings together, so positive power always counts up.
- `getPosition()` counts from the motor's zero. `resetEncoder()` moves that zero in software: the motor keeps running, and the zero lasts until the opmode ends. `resetHubCount()` zeroes the count on the hub itself, which lasts until the hub loses power; the motor stops for the reset. See [Between opmodes](between-opmodes.md).
- `getVelocity()` stays correct above 32,767 ticks per second, where the hub's own number wraps around (a REV Through Bore encoder above about 240 RPM).
- To hold a position or a speed, build a control on the motor: see [Mechanism control](controls.md). A motor with a control gets its power from the control every loop, so don't call `setPower` on it as well.

```java
double amps = lift.getCurrent(CurrentUnit.AMPS);    // asks the hub every time it's called
```

## Encoders

An encoder plugs into a motor port. There are two ways to read it, depending on what it measures:

```java
SmartEncoder liftEncoder = lift.getEncoder();                      // follows the motor it belongs to
SmartEncoder deadWheel = hardware.encoder("leftFront");            // stands alone, on that motor's port
SmartEncoder turretEncoder = hardware.controlHub().encoder(3);     // the same, by port

deadWheel.setDirection(Direction.REVERSE);
deadWheel.reset();                           // reads 0 here
int wheelTicks = deadWheel.getPosition();
```

| | `motor.getEncoder()` | `hardware.encoder(name)` or `hub.encoder(port)` |
| --- | --- | --- |
| Use it for | The motor's own encoder, or an external one on the mechanism that motor drives | An encoder that only borrows the port, such as a dead wheel |
| Counts | The way the motor does, from the motor's zero | The way the hub does, from the hub's count |
| When the motor is reversed or reset | It follows | Nothing changes |

Both have `getPosition()`, `getVelocity()`, `reset()`, `resetAs(position)`, `addOffset(ticks)` and `setDirection(...)`, which affect only that encoder object.

## Servos

```java
SmartServo claw = hardware.servo("claw");
claw.setPosition(0.7);                         // 0 to 1
claw.scaleRange(0.2, 0.8);                     // from now on, 0 to 1 means 0.2 to 0.8
claw.setDirection(Servo.Direction.REVERSE);

SmartCRServo roller = hardware.crServo("roller");
roller.setPower(1);                            // -1 to 1
```

`SmartServo` and `SmartCRServo` have the same methods as the SDK's `Servo` and `CRServo`. A servo's `getPosition()` is the last position it was told to go to, not a measurement. A CR servo with a sensor on its mechanism can have a control, like a motor: see [Mechanism control](controls.md).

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

- A color sensor also has `getNormalizedColors()`, and `setGain(...)` adjusts its sensitivity. `hasDistanceSensing()` says whether `getDistance` will work.
- A digital channel can be an output too: `setMode(...)` and `setState(...)`.
- `getRawVoltage()` on an analog input is the reading before any filter.

A noisy reading can be smoothed. The filter gets one sample per loop:

```java
input.setFilter(new LowPassFilter(0.05));    // smooth the voltage over about 50 ms
color.setHsvRollingAverageWindow(5);         // average the last 5 color readings
```

## Vendor parts

`hardware` and the hubs only hand out general kinds of device. A specific part is built on top of one of them, from its vendor's class:

```java
RevPotentiometer pot = Rev.potentiometer(hardware.analog("armPot"));
double armAngle = pot.getAngle();                                  // degrees

AnalogEncoder absolute = new AnalogEncoder(hardware.analog("turretEncoder"));
double turretAngle = absolute.getAngle();                          // 0 up to 360 degrees

GoBildaLEDIndicator led = GoBilda.ledIndicator(hardware.servo("led"));
led.setColor(GoBildaLEDIndicator.IndicatorColor.GREEN);
```

| Part | Get it with |
| --- | --- |
| goBILDA RGB indicator light | `GoBilda.ledIndicator(servo)` |
| REV potentiometer | `Rev.potentiometer(analog)` or `Rev.potentiometer(analog, offsetDegrees)` |
| Melonbotics encoder, analog output | `Melonbotics.analogEncoder(analog)` |
| AndyMark HexBore encoder, analog output | `AndyMark.hexBoreAnalogEncoder(analog)` |
| Any other absolute encoder with an analog output | `new AnalogEncoder(analog)`, then `setVoltageRange(min, max)` if it doesn't span 0 to 3.3 V |

Make one object per physical part and share it, because the object holds the part's zero offset.

The same vendor classes describe motors and encoders for working out units, such as `GoBilda.yellowJacket(312)`. See [Mechanism control](controls.md).

## Battery voltage

```java
double battery = hardware.getBatteryVoltage();
```

The first call reads the battery. After that it's re-read every 100 ms and smoothed. It's `NaN` until a reading has come in. A control can use it to behave the same on a fresh battery and a tired one: see `referenceVoltage` in [Mechanism control](controls.md).

## Anything else

```java
IMU imu = hardware.raw(IMU.class, "imu");               // any SDK device, by its SDK class
SmartMotor intake = hardware.motor("intake");
intake.getRaw().setTargetPositionTolerance(10);         // the SDK object behind a wrapper
```

`raw(...)` fetches any configured SDK device, and every `Smart...` device except `SmartEncoder` has `getRaw()` for the SDK object behind it. Readings taken through the SDK object skip HWW's once-per-loop values, and a motor's SDK object counts from the hub's zero, not the motor's. A library that wants the SDK's hardware map can have it from `hardware.getHardwareMap()`.
