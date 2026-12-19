# HubVelocityControl

`dev.cjomaa.hww.hardware.HubVelocityControl`

Runs the hub's `RUN_USING_ENCODER` loop on one motor. Start with `motor.hubVelocityControl()`. Configure units and tolerance with [HubVelocityControl.Builder](hub-velocity-control-builder.md). A new control has no target.

## Targets and commands

### setTarget

`void setTarget(double target)`

Stores the requested speed in configured units. Throws `IllegalArgumentException` if the magnitude exceeds `MAX_TICKS_PER_SECOND` (32,767 ticks/s) after conversion, or the target is nonfinite. Use [VelocityControl](velocity-control.md) for higher speeds.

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

### getVelocity

`double getVelocity()`

Returns the measured speed multiplied by the configured scale.

### getResolution

`double getResolution()`

Returns the smallest change in speed the control can measure, in configured units. A motor's speed reading moves in steps of 20 ticks per second, so the value is 20 times the configured scale. For a 28-tick encoder scaled to RPM it is 42.86.

The builder rejects a [tolerance](hub-velocity-control-builder.md#tolerance) below half of this value.

### isBusy

`boolean isBusy()`

Returns `true` only while enabled with a target and a measured speed outside the final target's tolerance.

## Operation

### disable

`void disable()`

Immediately sets power to zero and preserves the speed target. Switches the motor to `RUN_WITHOUT_ENCODER`.

### enable

`void enable()`

Resumes the stored target on the next update.

### isEnabled

`boolean isEnabled()`

Returns whether the control can apply power. The initial value is `true`.

### update

`void update()`

HWW calls this after commands each loop. Applies changed gains and velocity requests to the hub.

## Related pages

[Use the REV hub control loops](../guides/hub-controls.md) · [Class index](README.md) · [Method index](methods.md)
