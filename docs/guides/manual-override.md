# Override a default command

Give both commands the **same requirement**. The manual command interrupts the default while the button is held. The default restarts when its requirements are free.

## Register the default

This example lets the driver interrupt a camera turret that tracks a marker. In `onInitialize()`, register its tracking command.

```java
setDefault(robot.turret.autoAim());
```

## Take control while held

In `onTick()`, schedule once on the press. Read the stick inside the lambda to get the current value each loop.

```java
if (gamepad2.rightBumperPressed()) {
    schedule(robot.turret.manualYaw(() -> gamepad2.rightStickX)
            .until(() -> !gamepad2.rightBumper));
}
```

## Share the requirement

In the mechanism class, `autoAim()` reserves both axes. [manualPower](../reference/position-control.md#manualpower) automatically requires `yaw`. That shared requirement [interrupts](../commands.md#requirements-who-gets-the-mechanism) the whole tracking command. Pitch stays at its last setting.

```java
public Command autoAim() {
    return Commands.repeat(this::aimAtMarker).requires(yaw, pitch);
}

public Command manualYaw(DoubleSupplier power) {
    return yaw.manualPower(power);
}
```

On release, manual power ends and selects a hold. The default can immediately replace that hold with a new tracking target.

[Complete camera turret example](camera-tracking.md) · [Interrupt a preset](manual-power.md#taking-over-a-position-control)
