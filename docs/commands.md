# Command scheduling

Use `schedule()` to queue a command. The scheduler can start it on its next update. The opmode continues immediately.

## Scheduling

In `onTick()`, schedule a move once per press.

```java
if (gamepad1.aPressed()) schedule(lift.moveTo(28));
```

For a command you need to cancel later, save the exact object you scheduled. [Bind commands to buttons](guides/command-buttons.md) covers hold and toggle behavior.

## Code as a command

Methods that run things take an [Action](reference/action.md): a command, or plain code. Code that takes nothing and returns nothing runs once and finishes in the same loop, so a lambda or a method reference can go wherever a command goes.

```java
schedule(flywheel::stop);
schedule(sequence(lift.moveTo(28), () -> claw.setPosition(1), waitSeconds(0.3)));
```

To run code every loop, wrap it in [repeat](reference/commands.md#repeat), as in `repeat(() -> turret.setTarget(0))`.

The code has to do the work itself. `() -> lift.moveTo(28)` only makes a command and throws it away, so the build stops with `makes a command, but nothing runs it`. Pass `lift.moveTo(28)` itself.

The same check catches `sequence(score::get)` when `score` is a `Supplier<Command>`. Pass `score.get()` to create the command now. To create it when the step starts, use [defer](reference/commands.md#defer) and declare the requirements the command will use, as in `defer(score, lift)` for a command that only requires the lift.

A lambda is an action, not a `Command`, so it has none of a command's methods. Where you need a real command, wrap the code in [run](reference/commands.md#run): to chain onto it, as in `run(() -> claw.setPosition(1)).requires(claw)`, or to keep it in a `Command` variable. `run` runs the code once. For a default command, use `repeat(code).requires(mechanism)`.

## When commands run

| Request | First possible update |
| --- | --- |
| From `onInitialize()` | First scheduler update during INIT or after START |
| From `onInitLoop()` or `onTick()` | Later in the same loop |
| From `onRun()` | First active loop |
| From inside another command | Next scheduler update |

Commands start and receive their first update in the same scheduler pass. Controls run afterward. Explicitly scheduled commands can start during INIT and continue across START. STOP cancels running commands. Only commands that started receive `end(interrupted)`.

## Requirements (who gets the mechanism)

Declare shared resources with `requires(...)`. Commands from a control already require that control. Every drive command requires `robot.drive`. By default, the newest scheduled command interrupts conflicting work.

```java
schedule(lift.moveTo(28));
schedule(lift.moveTo(0));     // both need the lift, so this one interrupts the first
```

[Handle command conflicts](guides/command-conflicts.md) covers waiting, skipping and uninterruptible commands.

## Default commands

```java
Command holdTurretForward = Command.build()
        .onUpdate(() -> turret.setTarget(0))
        .requires(turret);
setDefault(holdTurretForward);        // runs whenever nothing else is using the turret
schedule(turret.moveTo(90));          // The default resumes after this move.
```

Register a default for work that resumes whenever all its requirements become available. Defaults require at least one resource and begin after START. A newly registered default replaces any default with an overlapping requirement.

An explicit command takes precedence. Once the resource is free, the default starts again from the beginning. Canceling it leaves the registration intact. To prevent restarts, remove the registration.

```java
removeDefault(holdTurretForward);     // Unregister the default.
```

## Cancellation

Canceling a command stops its callbacks. A control retains its last target.

```java
Command spinUp = flywheel.spinUpTo(3000);
schedule(spinUp);
// On a later loop while the wheel is accelerating.
cancel(spinUp);                     // The 3000 RPM target remains active.
schedule(flywheel.spinDown());      // Select zero RPM and wait for deceleration.
```

[Build a command](guides/custom-command.md) · [Combine commands](guides/compose-commands.md) · [Override a default](guides/manual-override.md)
