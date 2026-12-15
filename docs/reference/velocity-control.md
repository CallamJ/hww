# VelocityControl

`org.firstinspires.ftc.teamcode.hardware.VelocityControl`

Regulates speed in software once per loop. Start with `motor.velocityControl()` or the equivalent group or CR servo builder. Configure units and tolerance with [VelocityControl.Builder](velocity-control-builder.md). A new control has no target.

The [velocity control quickstart](../quickstarts/velocity-control.md) includes a complete teleop with speed presets and a ramp.

## Targets and commands

### setTarget

`void setTarget(double target)`

Stores the requested speed in configured units. The first request starts any acceleration ramp from the measured speed. Later requests change the destination of the ramp.

### stop

`void stop()`

Sets the target to zero. The controller remains active. Use `disable()` to cut power immediately.

### spinUpTo

`Command spinUpTo(double speed)`

Returns a command that requires this control, sets the target on start and finishes when `isBusy()` returns `false`. The target persists after completion or cancellation.

### spinDown

`Command spinDown()`

Returns `spinUpTo(0)`. The command finishes when speed is within tolerance of zero or the control is disabled.

## Readings

### getTarget

`double getTarget()`

Returns the requested speed, or `NaN` before the first target.

### getCommandedVelocity

`double getCommandedVelocity()`

Returns the speed setpoint from the most recent control update, after acceleration limiting. The value is `NaN` before the first target. A new target changes this reading on the next enabled update.

### getVelocity

`double getVelocity()`

Returns the measured speed multiplied by the configured scale.

### isBusy

`boolean isBusy()`

Returns `true` only while enabled with a target and a measured speed outside the final target's tolerance. An unfinished ramp alone does not keep the control busy.

### getPower

`double getPower()`

Returns the last power output after voltage compensation and clipping.

### getController

`VelocityControlAlgorithm getController()`

Returns the configured [VelocityControlAlgorithm](velocity-control-algorithm.md).

## Operation

### disable

`void disable()`

Immediately sets power to zero and preserves the speed target.

### enable

`void enable()`

Resumes the stored target on the next update. Resets the controller and restarts any ramp from the measured speed when transitioning from disabled.

### isEnabled

`boolean isEnabled()`

Returns whether the control can apply power. The initial value is `true`.

### update

`void update()`

HWW calls this after commands each loop. Computes the next setpoint and writes power limited to ±1.

## Related pages

[Mechanism control](../controls.md) · [Class index](README.md) · [Method index](methods.md)
