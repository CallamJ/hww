# HubPositionControl

`dev.cjomaa.hww.hardware.HubPositionControl`

Runs `RUN_TO_POSITION` on a single motor. Create it with `motor.hubPositionControl()` and [HubPositionControl.Builder](hub-position-control-builder.md). The control starts enabled without a target.

## Position targets

### setTarget

`void setTarget(double target)`

Exits manual mode and stores a position relative to the configured zero. A nonfinite target throws `IllegalArgumentException`. The update converts the target to whole ticks.

### getTarget

`double getTarget()`

Returns the requested position, or `NaN` without a target.

### moveTo

`Command moveTo(double target)`

Returns a command that requires this control and sets its target on start. It finishes when both `isManual()` and `isBusy()` are false. Cancellation leaves the target in effect.

## Manual power

### setManualPower

`void setManualPower(double power)`

Clears the target and selects direct power. The magnitude of the output is limited to [maxPower](#setmaxpower). Zero remains manual. While enabled, a nonfinite power throws `IllegalArgumentException`. While disabled, requests are ignored.

### isManual

`boolean isManual()`

Returns whether direct power is selected.

### holdCurrentPosition

`void holdCurrentPosition()`

Sets the current reading as the position target. A nonfinite reading causes `setTarget` to throw `IllegalArgumentException`.

### manualPower

`Command manualPower(DoubleSupplier power)`

Returns a command that requires this control and reads power every update. When the command ends, the control holds the current position if manual mode is still selected.

## Position and limits

### getPosition

`double getPosition()`

Returns motor ticks times the configured scale plus the control's zero offset.

### getResolution

`double getResolution()`

Returns the smallest change in position the control can measure, in mechanism units: one encoder tick multiplied by the configured scale.

The builder rejects a [tolerance](hub-position-control-builder.md#tolerance) below half of this value.

### getError

`double getError()`

Returns target minus position, or `NaN` without a target.

### isBusy

`boolean isBusy()`

Returns `true` only when enabled with a target and the current reading is outside tolerance. HWW uses this loop's encoder reading.

### setMaxPower

`void setMaxPower(double maxPower)`

Sets the power limit for position moves. Throws `IllegalArgumentException` unless the value is greater than zero and at most 1. The same limit applies to manual power.

### getMaxPower

`double getMaxPower()`

Returns the position power limit.

### resetPosition

`void resetPosition(double position)`

Assigns a position to the current reading by changing the control's offset. An active target or manual request becomes a hold at this position. An idle control stays idle. The motor's encoder zero is unchanged.

## Operation

### disable

`void disable()`

Cuts power immediately and drops manual mode. An existing position target is preserved.

### enable

`void enable()`

Resumes a stored target at the next update.

### isEnabled

`boolean isEnabled()`

Returns whether the control can apply power.

### update

`void update()`

HWW calls this after commands each loop. Applies the current mode and changed gains, power and target to the hub.

## Related pages

[Use the REV hub control loops](../guides/hub-controls.md) · [Class index](README.md) · [Method index](methods.md)
