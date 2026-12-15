# Command scheduling

A [Command](reference/command.md) runs over one or more loops. [OpModeCore](reference/op-mode-core.md#commands) provides scheduling methods in every opmode. Import the [factories](reference/commands.md) in files that use `sequence`, `instant` and other static methods.

```java
import static org.firstinspires.ftc.teamcode.commands.Commands.*;
```

## Scheduling

```java
Command raise = lift.moveTo(28);
schedule(raise);                      // Queues the command.
if (isScheduled(raise)) { }           // True while queued, waiting or running.
cancel(raise);                        // Removes this pending request before it starts.
cancelAll();                          // Cancels other requests and running commands.
```

`schedule` queues a command and returns immediately. `isScheduled` includes queued, waiting and running commands. Use the exact object that was scheduled for `cancel` or `isScheduled`. Scheduling an already running command again restarts it.

## When commands run

| Request | First possible update |
| --- | --- |
| From `onInitialize()` | First scheduler update during INIT or after START |
| From `onInitLoop()` or `onTick()` | Later in the same loop |
| From `onRun()` | First active loop |
| From inside another command | Next scheduler update |

Commands start and receive their first update in the same scheduler pass. Controls run afterward. Explicitly scheduled commands can start during INIT and continue across START. STOP cancels running commands. Only commands that started receive `end(interrupted)`.

A [handoff policy](between-opmodes.md#keeping-or-discarding-a-snapshot) can check whether the auto routine completed normally. For a separate [Scheduler](reference/scheduler.md), the `onFinished` consumer runs after a scheduled command's `end(false)`.

## From buttons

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

Schedule and cancel from `onTick()`. A press event prevents repeated scheduling while held.

```java
if (gamepad1.aPressed()) schedule(lift.moveTo(28));          // on a press

if (gamepad1.rightBumperPressed()) schedule(intaking);       // Start on press.
if (gamepad1.rightBumperReleased()) cancel(intaking);        // Stop on release.

if (gamepad1.xPressed()) {                                   // toggle
    if (isScheduled(intaking)) cancel(intaking);
    else schedule(intaking);
}
```

## Requirements (who gets the mechanism)

Declare shared resources with `requires(...)`. Commands from a control already require that control. Every drive command requires `robot.drive`. By default, the newest scheduled command interrupts conflicting work.

```java
schedule(lift.moveTo(28));
schedule(lift.moveTo(0));     // both need the lift, so this one interrupts the first
```

The interrupted command receives `end(true)`. [IfBusy](reference/if-busy.md) changes the incoming request's behavior. `uninterruptible()` protects a running command.

```java
schedule(lift.moveTo(0).ifBusy(IfBusy.WAIT));     // waits for the lift to be free, then runs
schedule(lift.moveTo(0).ifBusy(IfBusy.SKIP));     // doesn't run at all if the lift is in use
schedule(lift.moveTo(28).uninterruptible());      // newer lift commands are skipped (or wait) until this ends
```

| Existing owner | Default incoming request | `WAIT` | `SKIP` |
| --- | --- | --- | --- |
| Ordinary command | Interrupt owner | Wait for release | Skip request |
| Uninterruptible command | Skip request | Wait for release | Skip request |
| Default command | Take over | Take over | Take over |

A group reserves the union of its children's requirements throughout its run. A conflict with one child can interrupt the whole group. Apply `ifBusy` and `uninterruptible` to the outer command passed to `schedule`. Concurrent children in `parallel`, `race` and `deadline` cannot share a requirement.

## Taking over a position control

Schedule a manual command to interrupt a preset or sequence. This example runs in `onTick()`.

```java
if (gamepad2.aPressed()) schedule(lift.moveTo(28));
if (gamepad2.rightBumperPressed()) {
    schedule(lift.manualPower(() -> -gamepad2.leftStickY)
            .until(() -> !gamepad2.rightBumper));
}
```

Both commands require `lift`. [manualPower](reference/position-control.md#manualpower) reads the stick each loop and selects a hold on release. A default can then replace that hold. The [manual override example](guides/manual-override.md) applies this pattern to two axes.

If a default requires the whole mechanism, add that requirement to its manual command with `joint.manualPower(power).requires(this)`.

Direct [setManualPower](controls.md#manual-power-and-holding) leaves the scheduled move running. A `moveTo` waits in manual mode and can finish as soon as the control holds. Use a competing command when the rest of a sequence should be cancelled.

## Default commands

```java
Command holdTurretForward = Command.build()
        .onUpdate(() -> turret.setTarget(0))
        .requires(turret);
setDefault(holdTurretForward);        // runs whenever nothing else is using the turret
schedule(turret.moveTo(90));          // The default resumes after this move.
```

Register a default for work that resumes whenever all its requirements become available. Defaults require at least one resource and begin after START. A newly registered default replaces any default with an overlapping requirement.

An explicit command takes precedence. Once the resource is free, the default starts again from the beginning. Cancelling it leaves the registration intact. To prevent restarts, remove the registration.

```java
removeDefault(holdTurretForward);     // Unregister the default.
```

## Combining commands

[Combine commands](guides/compose-commands.md) covers sequences, parallel actions, timeouts and delayed construction. Mechanism commands such as `moveTo` and `spinUpTo` can be combined directly with [paths](driving.md).

## Writing your own

[Command.build()](reference/command.md#build) returns a [CommandBuilder](reference/command-builder.md) that implements `Command`. Register callbacks and schedule the builder directly.

```java
Command intakeUntilFull = Command.build()
        .onStart(() -> intake.setPower(1))              // once, when it begins
        .onUpdate(() -> display.put("Intake", "running"))   // every loop while it runs
        .doneWhen(hasSample::isPressed)                 // Finish when the sensor detects a sample.
        .onEnd(interrupted -> intake.setPower(0))       // once, however it stops
        .requires(intake);                              // Reserve the intake.
```

Without `doneWhen`, the command runs until interrupted. `onEnd` receives `true` for interruption and `false` for normal completion. Keep each callback short. Use `doneWhen`, `waitUntil` or `waitSeconds` for delays.

## Common mistakes

Cancelling a command stops its callbacks. A control retains its last target.

```java
Command spinUp = flywheel.spinUpTo(3000);
schedule(spinUp);
// On a later loop while the wheel is accelerating.
cancel(spinUp);                     // The 3000 RPM target remains active.
schedule(flywheel.spinDown());      // Select zero RPM and wait for deceleration.
```

- Direct `lift.setTarget(0)` changes the target of a running move. Schedule `lift.moveTo(0)` to interrupt the previous command.
- `ifBusy`, `uninterruptible` and `requires` on a non-builder return new objects. Save the decorated command for cancellation.
- Reuse a command after it ends. Construct separate instances for concurrent uses.
- Arguments are evaluated at construction. Use [defer](guides/compose-commands.md#read-a-value-when-a-step-starts) for measurements that must be taken later.
