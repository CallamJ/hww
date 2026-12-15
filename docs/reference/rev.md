# Rev

`org.firstinspires.ftc.teamcode.hardware.rev.Rev`

Factories for REV encoders, motors and potentiometers.

## Methods

### hdHex

`static Gearing hdHex(int... ultraPlanetaryCartridges)`

Returns [Gearing](gearing.md) for the 28-tick HD Hex encoder and the specified UltraPlanetary cartridges. Use `Rev.hdHex(4, 3)` for two cartridges. With no arguments the result has no reduction.

### ultraPlanetaryRatio

`static double ultraPlanetaryRatio(int nominal)`

Returns the exact ratio for a nominal 3, 4 or 5 cartridge. Other labels throw `IllegalArgumentException`. Use `@Rev.UltraPlanetaryCartridge` on label constants.

### coreHex

`static Gearing coreHex()`

Returns gearing for 288 ticks per output revolution.

### throughBore

`static Gearing throughBore()`

Returns gearing for 8192 quadrature ticks per revolution.

### potentiometer

`static RevPotentiometer potentiometer(SmartAnalogInput input)`

`static RevPotentiometer potentiometer(SmartAnalogInput input, double offset)`

Wraps an analog input as a [RevPotentiometer](rev-potentiometer.md) with an optional offset in degrees.

## Related pages

[Gearing and units](../concepts/units.md) · [Class index](README.md) · [Method index](methods.md)
