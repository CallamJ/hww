# Bind commands to buttons

Use press and release events in `onTick()`. Scheduling the same command on every loop restarts it while the button stays down.

## Create the command

Declare a field for a command that needs cancellation.

```java
private Command intaking;
```

Construct it in `onInitialize()`.

```java
intaking = Command.build()                     // made once, in onInitialize()
        .onStart(() -> intake.setPower(1))
        .onEnd(interrupted -> intake.setPower(0))
        .requires(intake);
```

## Hold to run

In `onTick()`, start on press and cancel on release.

```java
if (gamepad1.rightBumperPressed()) schedule(intaking);       // Start on press.
if (gamepad1.rightBumperReleased()) cancel(intaking);        // Stop on release.
```

## Toggle on each press

For a toggle, replace the bumper checks with this block. `isScheduled` includes queued, waiting and running commands.

```java
if (gamepad1.xPressed()) {
    if (isScheduled(intaking)) cancel(intaking);
    else schedule(intaking);
}
```

[Read gamepad input](gamepads.md) · [Command scheduling](../commands.md)
