# Manual power and holding

Use `setManualPower()` for direct stick control. If a command is already moving the mechanism, [schedule a manual command](#taking-over-a-position-control) to interrupt it.

## Hold on release

`PositionControl` and `HubPositionControl` support manual power. This `onTick()` example uses stick input above a 0.1 deadband, selects a 90° preset on A and holds the measured position on stick release.

```java
double power = -gamepad2.leftStickY;
if (Math.abs(power) > 0.1) {
    arm.setManualPower(power);
} else if (gamepad2.aPressed()) {
    arm.setTarget(90);
} else if (arm.isManual()) {
    arm.holdCurrentPosition();
}
```

- [setManualPower](../reference/position-control.md#setmanualpower) clears the target. Manual output persists even at zero power. PID, feedforward, motion profiling and voltage compensation are bypassed. Power is limited to ±1 or the hub control's `maxPower`.
- Call [holdCurrentPosition](../reference/position-control.md#holdcurrentposition) once on release. Repeated calls move the hold target with the mechanism. A preset ends manual mode.
- With `Travel.clamped` or `Travel.wrapped`, manual output toward a limit is blocked at that limit. Momentum can carry the mechanism past the limit. A hold then targets the nearest endpoint.
- In manual mode, `getTarget()` returns `NaN`. Disabling immediately clears manual power. Disabled controls ignore manual requests.

## Taking over a position control

Schedule a manual command to interrupt a preset or sequence. This example runs in `onTick()`.

```java
if (gamepad2.aPressed()) schedule(lift.moveTo(28));
if (gamepad2.rightBumperPressed()) {
    schedule(lift.manualPower(() -> -gamepad2.leftStickY)
            .until(() -> !gamepad2.rightBumper));
}
```

Both commands require `lift`. [manualPower](../reference/position-control.md#manualpower) reads the stick each loop and selects a hold on release. A default can then replace that hold. The [manual override example](manual-override.md) applies this pattern to two axes.

If a default requires the whole mechanism, add that requirement to its manual command with `joint.manualPower(power).requires(this)`.

Direct [setManualPower](../reference/position-control.md#setmanualpower) leaves the scheduled move running. A `moveTo` waits in manual mode and can finish as soon as the control holds. Use a competing command when the rest of a sequence should be cancelled.
