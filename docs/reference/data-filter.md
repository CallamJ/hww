# DataFilter

`org.firstinspires.ftc.teamcode.hardware.filters.DataFilter`

A stateful transformation of a stream of numbers. `DataFilter.NONE` passes each input through unchanged. Use a separate filter per signal.

## Methods

### compute

`double compute(double value)`

Accepts one sample and returns the filtered output.

### reset

`void reset()`

Clears accumulated state. The default implementation does nothing.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
