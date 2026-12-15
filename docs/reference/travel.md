# Travel

`org.firstinspires.ftc.teamcode.hardware.Travel`

Defines how [PositionControl](position-control.md) selects a target in mechanism units. Set the travel rule on [PositionControl.Builder](position-control-builder.md) before construction.

## Methods

### free

`static Travel free()`

Accepts every position without wrapping or limits. This is the default.

### clamped

`static Travel clamped(double min, double max)`

Restricts targets to the interval from `min` through `max`. At either end, manual power toward the outside is blocked. Requires `max > min`.

### continuous

`static Travel continuous()`

`static Travel continuous(double period)`

Selects an equivalent target for a freely rotating mechanism. The default period is 360. The initial choice takes the shorter route. During motion, an error past half a turn plus the margin triggers a new choice. The period must be positive.

### wrapped

`static Travel wrapped(double min, double max)`

`static Travel wrapped(double min, double max, double period)`

Selects a reachable equivalent within the limits. If none exists, the control selects a limit by angular distance. Manual power outward at a limit is blocked. Requires `max > min` and a positive period, default 360.

### hysteresis

`Travel hysteresis(double margin)`

Returns a new continuous or wrapped rule with a nonnegative margin. For new targets the previous route remains selected until the alternative is shorter by more than this margin. The default is one thirty-sixth of the period. Other travel types throw `IllegalStateException`.

### toString

`String toString()`

Returns a description of the travel rule.

## Related pages

[Limits and wrapping](../controls.md#limits-and-wrapping) · [Class index](README.md) · [Method index](methods.md)
