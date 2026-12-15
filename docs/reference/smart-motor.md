# SmartMotor

`org.firstinspires.ftc.teamcode.hardware.SmartMotor`

Controls one motor by power and reads its encoder in ticks. For position or velocity targets, [build one control](#control-builders) on the motor.

```java
SmartMotor intake = hardware.motor("intake");
intake.setDirection(Direction.REVERSE);
intake.setBrake(true);
```

Run this setup in `onInitialize()` or in the robot constructor. A [hub port](../hardware.md#hubs-and-ports) also works, for example `hardware.controlHub().motor(2)`.

## Power and direction

### setPower

`void setPower(double power)`

Sets motor power in the range −1 to 1. Zero applies the configured [brake or coast behavior](#setbrake). The command takes effect immediately, including during INIT.

Once a control owns the motor, use that control for all output. For direct power on a position control, use [setManualPower](position-control.md#setmanualpower) or [manualPower](position-control.md#manualpower).

### getPower

`double getPower()`

Returns the last power setting. Use [getVelocity](#getvelocity) to measure speed.

### setDirection

`void setDirection(Direction direction)`

Sets which rotation corresponds to positive power. Reversing direction also reverses the signs of position and velocity about the same zero. The encoder returned by [getEncoder](#getencoder) follows the change.

Use `org.firstinspires.ftc.teamcode.utilities.Direction.FORWARD` or `Direction.REVERSE`. A null direction throws `IllegalArgumentException`.

### getDirection

`Direction getDirection()`

Returns the configured direction, `FORWARD` or `REVERSE`.

### setBrake

`void setBrake(boolean brake)`

Sets the behavior at zero power. `true` applies electrical braking. `false` allows the motor to coast. Braking resists motion without maintaining a position target.

### isBrakeEnabled

`boolean isBrakeEnabled()`

Returns `true` when zero power applies the brake.

## Encoder readings

### getPosition

`int getPosition()`

Returns the signed position in ticks from this motor's zero. A new motor starts with the hub's count. [resetEncoder](#resetencoder) changes the zero for this opmode.

### getVelocity

`double getVelocity()`

Returns the signed encoder speed in ticks per second. HWW corrects the hub's 16-bit velocity wrap above 32,767 ticks/s. If the encoder is already moving faster than about 160,000 ticks/s at initialization, the first reading can be incorrect.

### getEncoder

`SmartEncoder getEncoder()`

Returns the same encoder view on each call. It follows the motor's direction and zero. The view has its own direction and offset, which do not affect `motor.getPosition()` or `motor.getVelocity()`.

For an independent encoder on the same port, use [hardware.encoder(name) or hub.encoder(port)](../guides/motors.md#encoders).

## Encoder resets

### resetEncoder

`void resetEncoder()`

Sets the current motor position to zero in software for this opmode. `getPosition()` returns zero immediately. The hub count and motor output are unchanged. The offset on `getEncoder()` is cleared.

### resetHubCount

`void resetHubCount()`

Stops the motor for a hub encoder reset, then restores the run mode. The motor and its encoder view read zero immediately. Later opmodes inherit the new count until another hub reset or a power cycle.

Both motor resets preserve the reading of an independent `hardware.encoder(...)` on the port. Neither reset changes a control's numeric target. To recalibrate a running control, use [PositionControl.resetPosition](position-control.md#resetposition). See [Encoder zeros](../concepts/encoder-zeros.md) for a comparison.

## Motor current

### getCurrent

`double getCurrent(CurrentUnit unit)`

Returns the motor's current draw in the specified unit. Each call sends a separate request to the hub. HWW does not cache the result.

```java
double amps = intake.getCurrent(CurrentUnit.AMPS);
```

### setCurrentAlert

`void setCurrentAlert(double current, CurrentUnit unit)`

Sets the threshold used by [isOverCurrent](#isovercurrent). Each call sends a hub request. Configure the threshold once during initialization. Crossing it does not automatically stop the motor.

### isOverCurrent

`boolean isOverCurrent()`

Returns `true` when the measured current exceeds the configured threshold. The value comes from the loop's bulk reading. No additional hub request is required.

## Control builders

Each method below returns a builder. Calling `build()` claims the motor for one control. A second control on the same motor throws `IllegalStateException`. Disabling the first control leaves the motor assigned to it.

### positionControl

`PositionControl.Builder positionControl()`

`PositionControl.Builder positionControl(DoubleSupplier position)`

Creates a [software position control builder](position-control-builder.md). The default input is [getPosition](#getposition). The overload reads the supplied position instead. Use `unitsPerTick` to scale either input. Leave the scale at 1 if the supplier already returns mechanism units.

### velocityControl

`VelocityControl.Builder velocityControl()`

`VelocityControl.Builder velocityControl(DoubleSupplier velocity)`

Creates a [software velocity control builder](velocity-control-builder.md). The default input is [getVelocity](#getvelocity) in ticks per second. The overload reads speed from the supplied source.

### hubPositionControl

`HubPositionControl.Builder hubPositionControl()`

Creates a [hub position control builder](hub-position-control-builder.md). The hub uses `RUN_TO_POSITION` with this motor's encoder and targets relative to this motor's zero.

### hubVelocityControl

`HubVelocityControl.Builder hubVelocityControl()`

Creates a [hub velocity control builder](hub-velocity-control-builder.md). The hub uses `RUN_USING_ENCODER`. Target speed must fit within ±32,767 ticks/s after unit conversion.

## Device and SDK access

### getName

`String getName()`

Returns the configuration name or, for an unconfigured port, a description such as `Control Hub motor port 2`. Inherited from `Device`.

### setCachingStrategy

`void setCachingStrategy(Caching.Strategy strategy)`

Changes how HWW refreshes this motor's position and velocity caches. The default is `UPDATE_WHEN_INVALIDATED`, which refreshes them at the start of each loop. The setting has no effect on [getCurrent](#getcurrent). Inherited from `Device`.

### getRaw

`DcMotorEx getRaw()`

Returns the underlying SDK motor. Its position is relative to the hub zero. Calling `STOP_AND_RESET_ENCODER` through this object bypasses HWW's zero tracking. Use [resetHubCount](#resethubcount) for a hub reset.
