# PositionControlAlgorithm

`org.firstinspires.ftc.teamcode.hardware.controllers.PositionControlAlgorithm`

Interface for custom position controllers. Supply an instance to [PositionControl.Builder](position-control-builder.md).

## Methods

### calculate

`double calculate(double target, double measured)`

Returns power for the setpoint and measured position in mechanism units. During a profile, the setpoint is the current profile position. The control adds profile terms and applies any voltage compensation before clipping.

### reset

`void reset()`

Clears controller history before control resumes. Reset any filters owned by the algorithm.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
