# Build a command

Use [Command.build()](../reference/command.md#build) to define what a mechanism does when a command starts, runs and ends. A single action that takes no time needs no builder: [pass the code itself](../commands.md#code-as-a-command).

This command powers the intake until a touch sensor closes. Pass `intakeUntilFull` to `schedule()`.

```java
Command intakeUntilFull = Command.build()
        .onStart(() -> intake.setPower(1))
        .onUpdate(() -> display.put("Intake", "running"))
        .doneWhen(hasSample::isPressed)
        .onEnd(interrupted -> intake.setPower(0))
        .requires(intake);                              // Reserve the intake.
```

Without `doneWhen`, the command runs until interrupted. `onEnd` receives `true` for interruption and `false` for normal completion. Keep each callback short. Use `doneWhen`, `waitUntil` or `waitSeconds` for delays.

## Finish a command

The intake stops when the sensor closes or the scheduler interrupts the command. Canceling a command before it starts skips all callbacks, including `onEnd`. For a separate [Scheduler](../reference/scheduler.md), `onFinished` runs after `end(false)`.

[Command conflicts](command-conflicts.md) · [Combine commands](compose-commands.md)
