# Gearing

`org.firstinspires.ftc.teamcode.hardware.Gearing`

Converts encoder ticks to mechanism units. Start with `encoder` or a vendor factory in [GoBilda](go-bilda.md), [Rev](rev.md), [AndyMark](andy-mark.md) or [Melonbotics](melonbotics.md). Each stage returns a new conversion. Use positive dimensions, ratios and counts.

## Reduction

### encoder

`static Gearing encoder(double ticksPerRevolution)`

Starts with ticks per revolution at the encoder shaft.

### gearbox

`Gearing gearbox(double reduction)`

Multiplies ticks per revolution by the reduction. A value of 5 means five input turns per output turn.

### stage

`Gearing stage(double driver, double driven)`

Multiplies ticks per revolution by driven teeth divided by driver teeth. Specify the gear supplying motion first.

## Rotary units

### ticksPerRevolution

`double ticksPerRevolution()`

Returns encoder ticks per output revolution.

### degreesPerTick

`double degreesPerTick()`

Returns 360 divided by ticks per output revolution.

### radiansPerTick

`double radiansPerTick()`

Returns 2π divided by ticks per output revolution.

### revolutionsPerTick

`double revolutionsPerTick()`

Returns output revolutions per tick.

### rpmPerTick

`double rpmPerTick()`

Returns 60 divided by ticks per output revolution. Use this scale for velocity in RPM.

## Linear units

### spool

`Linear spool(double diameter, DistanceUnit unit)`

Converts each output turn to π times the spool diameter. Include the line in the effective diameter.

### wheel

`Linear wheel(double diameter, DistanceUnit unit)`

Uses the wheel circumference as the distance per revolution.

### pulley

`Linear pulley(double teeth, double pitch, DistanceUnit unit)`

Multiplies the tooth count by pitch in the supplied distance unit.

### distancePerRevolution

`Linear distancePerRevolution(double distance, DistanceUnit unit)`

Sets a measured or calculated advance per turn. All four linear conversions return [Gearing.Linear](gearing-linear.md).

### toString

`String toString()`

Reports ticks per revolution and degrees per tick.

## Related pages

[Gearing and units](../concepts/units.md) · [Class index](README.md) · [Method index](methods.md)
