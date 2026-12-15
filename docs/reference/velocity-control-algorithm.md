# VelocityControlAlgorithm

`org.firstinspires.ftc.teamcode.hardware.controllers.VelocityControlAlgorithm`

Interface for custom speed controllers. Supply an instance to [VelocityControl.Builder](velocity-control-builder.md).

## Methods

### calculate

`double calculate(double targetVelocity, double measuredVelocity)`

Returns power for the current speed setpoint and measured speed. Both use the configured speed units. The control applies any voltage compensation before clipping.

### reset

`void reset()`

Clears controller history when speed control resumes.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
