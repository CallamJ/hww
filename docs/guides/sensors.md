# Read sensor inputs

Look up each sensor at INIT. Read its value in `onTick()` or register it with [Display](../display.md).

## Color and distance

```java
SmartColorSensor color = hardware.colorSensor("color");
Hsv hsv = color.getHsv();
double inches = color.getDistance(DistanceUnit.INCH);
```

[SmartColorSensor](../reference/smart-color-sensor.md) exposes normalized colors and adjustable gain. Check `hasDistanceSensing()` before using `getDistance` with an unfamiliar device.

## Touch and digital inputs

```java
SmartTouchSensor limit = hardware.touchSensor("limit");
boolean pressed = limit.isPressed();

SmartDigitalChannel beam = hardware.digital("beam");
boolean state = beam.getState();
```

[SmartDigitalChannel](../reference/smart-digital-channel.md) supports output through `setMode(...)` and `setState(...)`.

## Analog voltage

```java
SmartAnalogInput input = hardware.analog("sensor");
double volts = input.getVoltage();
```

[SmartAnalogInput.getRawVoltage](../reference/smart-analog-input.md#getrawvoltage) returns the unfiltered reading.

## Filter the readings

Apply filters when configuring the sensor. Under the default caching strategy each update supplies one sample per loop.

```java
input.setFilter(new LowPassFilter(0.05));
color.setHsvRollingAverageWindow(5);
```

## Vendor parts

Vendor factories add calibration and part-specific methods to general wrappers. Share one object per part to preserve offsets.

```java
RevPotentiometer pot = Rev.potentiometer(hardware.analog("armPot"));
double armAngle = pot.getAngle();                                  // degrees

AnalogEncoder absolute = new AnalogEncoder(hardware.analog("turretEncoder"));
double turretAngle = absolute.getAngle();

GoBildaLEDIndicator led = GoBilda.ledIndicator(hardware.servo("led"));
led.setColor(GoBildaLEDIndicator.IndicatorColor.GREEN);
```

| Part | Factory |
| --- | --- |
| goBILDA RGB indicator | [GoBilda.ledIndicator](../reference/go-bilda.md#ledindicator) |
| REV potentiometer | [Rev.potentiometer](../reference/rev.md#potentiometer) |
| Melonbotics analog encoder | [Melonbotics.analogEncoder](../reference/melonbotics.md#analogencoder) |
| AndyMark Hex Bore analog encoder | [AndyMark.hexBoreAnalogEncoder](../reference/andy-mark.md#hexboreanalogencoder) |
| Other analog encoder | [new AnalogEncoder(input)](../reference/analog-encoder.md) and `setVoltageRange(min, max)` for ranges other than 0–3.3 V |

Use the [gearing factories](../concepts/units.md) to convert quadrature ticks to mechanism units.
