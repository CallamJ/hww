# PositionControl

`dev.cjomaa.hww.hardware.PositionControl`

A `PositionControl` moves a mechanism to a target and holds it there. Position, target, error and tolerance use the same units, such as inches for a lift or degrees for an arm.

Create the control once at INIT with [PositionControl.Builder](position-control-builder.md). HWW updates it after commands in each INIT and active loop.

The [position control quickstart](../quickstarts/position-control.md) includes a complete teleop that selects presets with the D-pad.

## Control states

A new control is enabled and idle. Setting a target, applying manual power or selecting a hold during INIT can move the mechanism before START.

| State | `getTarget()` | `isBusy()` | Output |
| --- | --- | --- | --- |
| Idle | `NaN` | `false` | No output command |
| Moving or holding | Selected target | Depends on error and profile | Closed-loop power |
| Manual | `NaN` | `false` | Direct power within travel limits |
| Disabled | Retained target or `NaN` | `false` | Zero |

## Targets and commands

### setTarget

`void setTarget(double target)`

Selects a target in mechanism units and returns immediately. [Travel](../concepts/travel.md) resolves limits and equivalent angles. The next control update applies power. The control continues to hold the target after arrival.

Repeating the same request leaves an active move unchanged. A new target ends manual control, even if it matches the preset used before manual control. While disabled, the control stores the target for [enable](#enable).

### moveTo

`Command moveTo(double target)`

Returns a command that requires this control. The command calls [setTarget](#settarget) when it starts and finishes when both [isManual](#ismanual) and [isBusy](#isbusy) are false.

- Canceling the command leaves the target in place.
- Direct manual power suspends the wait. Scheduling [manualPower](#manualpower) interrupts a normal move and its enclosing sequence.
- A disabled control completes the command immediately. Completion alone does not prove arrival.

### isBusy

`boolean isBusy()`

Returns `true` while an enabled control with a target has an unfinished motion profile or an absolute position error greater than the configured [tolerance](position-control-builder.md#tolerance). Returns `false` when idle, manual or disabled.

## Manual control

### setManualPower

`void setManualPower(double power)`

Replaces the target and motion profile with persistent direct power. Each control update limits power to ±1 and bypasses PID, feedforward and voltage compensation. Zero power selects manual mode. Use [holdCurrentPosition](#holdcurrentposition) once on release to hold.

For clamped or wrapped travel, outward power is blocked at either limit. Inward power remains available. A nonfinite position blocks both directions for these travel modes. Momentum can carry the mechanism beyond a limit.

Disabled controls ignore the request. An enabled control throws `IllegalArgumentException` for an infinite or `NaN` power.

### manualPower

`Command manualPower(DoubleSupplier power)`

Returns a command that requires this control and reads the supplier on every command update. It runs until interrupted. If the control is still in manual mode when the command ends, it holds the measured position.

See [Interrupt a move with the gamepad](../guides/manual-power.md#taking-over-a-position-control) and [Override a default command](../guides/manual-override.md).

### isManual

`boolean isManual()`

Returns `true` while direct power is selected, including zero power or power blocked by a travel limit.

### holdCurrentPosition

`void holdCurrentPosition()`

Sets this loop's measured position as the target, limited to the configured travel range. Clears manual power and the motion profile, resets the controller and preserves zero. Repeated calls move the target with the mechanism.

If the position is infinite or `NaN`, the control disables output and throws `IllegalStateException`.

## Position and calibration

### getPosition

`double getPosition()`

Returns the position in mechanism units. A relative control scales the input by [unitsPerTick](position-control-builder.md#unitspertick) and adds the calibration offset. A control with an [absolute sensor](position-control-builder.md#absolute) returns the combined estimate.

### getResolution

`double getResolution()`

Returns the smallest change in position the control can measure, in mechanism units. For a motor's encoder this is the absolute value of `unitsPerTick`. An [averaged group](motor-group.md#averaged) divides the step by the number of motors. Initial alignment with an absolute sensor preserves that step.

The builder rejects a [tolerance](position-control-builder.md#tolerance) below half a step. For a supplied position source, a CR servo's sensor or [ongoing absolute correction](../concepts/absolute-sensors.md#correct-drift), `getResolution()` returns `NaN` and the builder skips this check.

### resetPosition

`void resetPosition(double position)`

Assigns the specified position to the current reading for this opmode. The motor and hub encoder counts are unchanged.

- An idle control stays idle.
- If a target or manual power was set, the current position becomes the hold target. The previous move or manual input ends.
- A disabled control remains disabled.

Throws `IllegalStateException` if the builder configured an absolute sensor. Calibrate that sensor's offset instead.

See [Home a mechanism with a limit switch](../guides/homing.md) and [Encoder zeros](../concepts/encoder-zeros.md).

### getAbsoluteDisagreement

`double getAbsoluteDisagreement()`

Returns the absolute sensor reading minus the estimated position before the last correction, in mechanism units. The value is zero at initialization and `NaN` without an absolute sensor. A difference that grows with travel can indicate a scale error.

## Target and output readings

### getTarget

`double getTarget()`

Returns the destination selected by `Travel` in mechanism units. For example, `Travel.wrapped(-270, 270)` can resolve 350° to −10°. Returns `NaN` without a target.

### getError

`double getError()`

Returns the signed error from the measured position to the final target in mechanism units. Continuous travel accounts for equivalent angles and hysteresis. Returns zero without a target.

### getSetpoint

`TrapezoidProfile.State getSetpoint()`

Returns the current planned position, velocity and acceleration. Without a motion profile, the position equals [getTarget](#gettarget) and the velocity and acceleration are zero.

### getPower

`double getPower()`

Returns the last output power sent by the control. [disable](#disable) sets this value to zero immediately.

### getController

`PositionControlAlgorithm getController()`

Returns the algorithm instance supplied to the builder.

## Enabling and updating

### disable

`void disable()`

Sends zero power immediately. Discards manual power and the motion profile, preserves any target and retains ownership of the device.

### enable

`void enable()`

Resets the controller and resumes the retained target on the next update. A profiled move restarts from the measured position with zero planned velocity. Without a target the control stays idle. Calling this on an enabled control has no effect.

### isEnabled

`boolean isEnabled()`

Returns whether the control can apply power. An enabled control can be idle.

### update

`void update()`

Runs one control step. HWW calls this automatically for devices obtained through `Hardware`. Do not call it again from an opmode hook. See [Opmode loop order](../concepts/loop-order.md).
