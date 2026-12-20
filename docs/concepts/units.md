# Gearing and units

`unitsPerTick` is the change in mechanism position for one encoder tick. A velocity control applies the scale to ticks per second. Start at the measuring shaft and include every reduction between the encoder and the output.

```java
// A 312 RPM Yellow Jacket turning an arm through a 20-tooth to 60-tooth gear pair
double armDegreesPerTick = GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick();

// A 435 RPM Yellow Jacket winding a lift's string on a 1.5 inch spool
double liftInchesPerTick = GoBilda.yellowJacket(435).spool(1.5, DistanceUnit.INCH).inchesPerTick();

// A REV HD Hex motor with 4:1 and 3:1 UltraPlanetary cartridges, then 15-tooth to 45-tooth sprockets
double wristDegreesPerTick = Rev.hdHex(4, 3).stage(15, 45).degreesPerTick();

// A REV Through Bore encoder on the mechanism's own shaft
double turretDegreesPerTick = Rev.throughBore().degreesPerTick();

// A bare motor's 28-count encoder on a flywheel, for speed in RPM
double flywheelRpmPerTick = Gearing.encoder(28).rpmPerTick();

// Anything else: counts per revolution of the encoder's shaft, then each reduction after it
double otherDegreesPerTick = Gearing.encoder(28).gearbox(19.2).stage(20, 60).degreesPerTick();
```

## Choose the encoder

| Input | Factory |
| --- | --- |
| goBILDA Yellow Jacket | [GoBilda.yellowJacket](../reference/go-bilda.md#yellowjacket) with the nominal RPM label |
| REV HD Hex with UltraPlanetary cartridges | [Rev.hdHex](../reference/rev.md#hdhex) with each printed ratio (3, 4 or 5) |
| REV Core Hex or Through Bore | [Rev.coreHex()](../reference/rev.md#corehex) or [Rev.throughBore()](../reference/rev.md#throughbore) |
| External quadrature encoder | [Melonbotics.encoder()](../reference/melonbotics.md#encoder) or [AndyMark.hexBore()](../reference/andy-mark.md#hexbore) |
| Other encoder | [Gearing.encoder](../reference/gearing.md#encoder) with ticks per revolution of the measured shaft |

Vendor helpers use exact stage ratios. A 312 RPM Yellow Jacket labeled 19.2:1 has a reduction of approximately 19.2032:1. If an encoder measures the final shaft directly, omit upstream reductions.

## Add the reduction

`gearbox(reduction)` multiplies the tick count by the reduction. `stage(driver, driven)` multiplies it by driven teeth divided by driver teeth. A 20-tooth driver turning a 60-tooth gear triples the ticks per output turn.

## Select the output unit

| Output | Final calculation |
| --- | --- |
| Rotation | `degreesPerTick()`, `radiansPerTick()` or `revolutionsPerTick()` |
| RPM | `rpmPerTick()` multiplies revolutions per tick by 60 |
| Spool or wheel | `spool(diameter, unit)` or `wheel(diameter, unit)` |
| Belt or chain | `pulley(teeth, pitch, unit)` |
| Known advance, such as a leadscrew | `distancePerRevolution(distance, unit)` |

Finish each [linear conversion](../reference/gearing-linear.md) with `inchesPerTick()` or `distancePerTick(unit)`. Check the scale by comparing measured travel with encoder movement divided by `ticksPerInch()`.

## Resolution

A motor encoder reports movement in whole steps. Each control reports the size of a step in your units with `getResolution()`.

```java
display.put("Flywheel step", flywheel.getResolution(), "RPM");
display.put("Arm step", arm.getResolution(), "°");
```

- A motor's position changes one encoder tick at a time, so its step is the absolute value of `unitsPerTick`.
- A motor's speed reading changes by 20 ticks per second at a time, so its step is 20 times the absolute value of `unitsPerTick`.
- An [averaged motor group](../reference/motor-group.md#averaged) divides the step by the number of motors.

| Encoder, measured at its own shaft | Position step | Speed step |
| --- | --- | --- |
| Bare 28-tick motor, such as a 6000 RPM Yellow Jacket | 12.86° | 42.86 RPM |
| 312 RPM Yellow Jacket | 0.67° | 2.23 RPM |
| REV Core Hex | 1.25° | 4.17 RPM |
| REV Through Bore | 0.04° | 0.15 RPM |

A target can be half a step from the nearest reading. `build()` rejects a tolerance below half a step. At exactly half a step, either reading counts as reached for a target halfway between them. A tolerance of one step covers both neighboring readings wherever the target falls between them.

For a smaller step, count more ticks per turn of the mechanism: put a reduction after the encoder, or measure with a higher-count encoder such as a Through Bore.

`getResolution()` returns `NaN` for a reading you supply yourself, including a CR servo's sensor, and for [ongoing absolute correction](absolute-sensors.md#correct-drift). In those cases HWW skips the half-step check. Using an absolute sensor only to set the starting position keeps the encoder step.
