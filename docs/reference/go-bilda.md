# GoBilda

`org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda`

Factories for goBILDA components. The Yellow Jacket encoder produces 28 ticks per motor revolution before reduction.

## Methods

### yellowJacket

`static Gearing yellowJacket(int rpm)`

Returns [Gearing](gearing.md) for a nominal RPM label. Supported labels are 6000, 1620, 1150, 435, 312, 223, 117, 84, 60, 43 and 30. Annotate your own label constants with `@GoBilda.YellowJacketRpm`.

### yellowJacketRatio

`static double yellowJacketRatio(int rpm)`

Returns the product of the exact stage ratios. An unsupported label throws `IllegalArgumentException`.

### ledIndicator

`static GoBildaLEDIndicator ledIndicator(SmartServo servo)`

Wraps a [SmartServo](smart-servo.md) as a [GoBildaLEDIndicator](go-bilda-led-indicator.md).

## Related pages

[Gearing and units](../concepts/units.md) · [Class index](README.md) · [Method index](methods.md)
