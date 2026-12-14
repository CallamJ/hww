# Commands

A command is something the robot does over one or more loops: move the lift, follow a path, wait half a second. You schedule it and return, and HWW steps it once per loop until it's done. That's how a list of actions can read like a script without ever blocking the loop.

Import the factories once per file:

```java
import static org.firstinspires.ftc.teamcode.commands.Commands.*;
```

## Scheduling

```java
Command raise = lift.moveTo(28);
schedule(raise);                      // starts later in this same loop
if (isScheduled(raise)) { }           // running, or waiting to
cancel(raise);                        // stop it early: if it had started, its end(true) runs
cancelAll();                          // stop everything; default commands then start again
```

`schedule`, `cancel`, `cancelAll`, `isScheduled`, `setDefault` and `removeDefault` are methods of every opmode.

A [handoff policy](between-opmodes.md#keeping-or-discarding-a-snapshot) can check whether the auto routine finished normally. A cancelled, skipped or interrupted command doesn't count. If you run a separate scheduler, `new Scheduler(onFinished)` calls your `Consumer<Command>` after each scheduled command's `end(false)`.

Scheduling a command that's already running restarts it. So schedule on a press, `gamepad1.aPressed()`, not while a button is held, or the command restarts every loop.

## From buttons

To cancel a command later, you need the same object you scheduled. So make it once and keep it in a field:

```java
private Command intaking;
```

```java
intaking = Command.build()                     // made once, in onInitialize()
        .onStart(() -> intake.setPower(1))
        .onEnd(interrupted -> intake.setPower(0))
        .requires(intake);
```

Then, in `onTick()`:

```java
if (gamepad1.aPressed()) schedule(lift.moveTo(28));          // on a press

if (gamepad1.rightBumperPressed()) schedule(intaking);       // while held: start on the press...
if (gamepad1.rightBumperReleased()) cancel(intaking);        // ...and stop on the release

if (gamepad1.xPressed()) {                                   // toggle
    if (isScheduled(intaking)) cancel(intaking);
    else schedule(intaking);
}
```

## Where commands come from

- **Mechanism controls**: `lift.moveTo(28)`, `flywheel.spinUpTo(3000)`, `flywheel.spinDown()`. See [Mechanism control](controls.md).
- **The drive**: `robot.drive.lineTo(pose)`, `robot.drive.turnTo(90)`. See [Driving](driving.md).
- **The factories** below, for combining and waiting.
- **Your own**, built from lambdas.

Each call makes a new command, so you can call `lift.moveTo(28)` in as many places as you like.

## Combining commands

```java
schedule(sequence(                                      // one after another
        parallel(lift.moveTo(28), arm.moveTo(95)),      // both at once, done when both are
        instant(() -> claw.setPosition(1)),             // one line of code, done at once
        waitSeconds(0.3),
        race(arm.moveTo(0), waitSeconds(2))));          // done when the first is; the other is interrupted
```

| Factory | What it does |
| --- | --- |
| `sequence(a, b, c)` | One after another. When one finishes, the next starts in the same loop |
| `parallel(a, b)` | All at once. Done when all of them are |
| `race(a, b)` | All at once. Done when the first is, and the rest are interrupted |
| `deadline(a, b, c)` | All at once. Done when `a` is, and the rest are interrupted |
| `repeat(a, times)` | `a` several times in a row |
| `forever(a)` | `a` again each time it finishes, until interrupted |
| `instant(code)` | Runs the code once and is done |
| `run(code)` | Runs the code every loop, and never finishes by itself |
| `waitSeconds(seconds)` | Waits |
| `waitUntil(condition)` | Waits until the condition is true |
| `either(condition, a, b)` | `a` or `b`, chosen when it starts. It requires what both require |
| `select(key, choices)` | The command for the current value of `key`, chosen when it starts. It requires what every choice requires, and a value with no command does nothing |
| `defer(factory, requirements...)` | A command that's built only when it starts |

Commands also chain:

```java
schedule(lift.moveTo(28)
        .with(arm.moveTo(95))                           // at the same time
        .withTimeout(3)                                 // give up after 3 seconds
        .then(instant(() -> claw.setPosition(1))));     // then open the claw
```

| Method | What it does |
| --- | --- |
| `a.then(b)` | `a`, then `b` |
| `a.with(b)` | Both at once. Done when both are |
| `a.raceWith(b)` | Both at once. Done when the first is |
| `a.until(condition)` | `a`, stopped early once the condition is true |
| `a.withTimeout(seconds)` | `a`, stopped after that long if it hasn't finished |
| `a.unless(condition)` | `a`, skipped if the condition is true when it would start |

```java
schedule(run(() -> intake.setPower(1))                  // every loop...
        .until(hasSample::isPressed)                    // ...until this is true
        .then(instant(() -> intake.setPower(0))));

schedule(either(() -> scoringHigh, lift.moveTo(28), lift.moveTo(14)));   // chosen when it starts

Map<Target, Command> heights = new EnumMap<>(Target.class);
heights.put(Target.LOW, lift.moveTo(14));
heights.put(Target.HIGH, lift.moveTo(28));
schedule(select(() -> target, heights));                // one command per value, chosen when it starts
```

## Writing your own

```java
Command intakeUntilFull = Command.build()
        .onStart(() -> intake.setPower(1))              // once, when it begins
        .onUpdate(() -> display.put("Intake", "running"))   // every loop while it runs
        .doneWhen(hasSample::isPressed)                 // checked every loop; without it, runs until interrupted
        .onEnd(interrupted -> intake.setPower(0))       // once, however it stops
        .requires(intake);                              // what it uses
```

Every part is optional. Without `doneWhen`, the command runs until something interrupts it. `onEnd` is given `true` if the command was interrupted and `false` if it finished by itself.

## Requirements: who gets the mechanism

A command lists what it uses with `requires(...)`. Commands from controls and from the drive already require their control or the drive. Two commands that require the same thing can't run at the same time, and by default **the newest one wins**:

```java
schedule(lift.moveTo(28));
schedule(lift.moveTo(0));     // both need the lift, so this one interrupts the first
```

The interrupted command's `onEnd` runs with `true`. You can change who wins:

```java
schedule(lift.moveTo(0).ifBusy(IfBusy.WAIT));     // waits for the lift to be free, then runs
schedule(lift.moveTo(0).ifBusy(IfBusy.SKIP));     // doesn't run at all if the lift is in use
schedule(lift.moveTo(28).uninterruptible());      // newer lift commands are skipped (or wait) until this ends
```

A group (`sequence`, `parallel` and the rest) requires everything its parts require, for as long as it runs. So a newer command that needs any one of those things interrupts the whole group.

`ifBusy` and `uninterruptible` only count on the command you pass to `schedule`. On a command inside a group they do nothing. In the same way, `cancel` and `isScheduled` only know the object you scheduled, not the parts inside it.

Commands that run at the same time, inside `parallel`, `race` or `deadline`, must not require the same thing. Building such a group throws, with a message naming what they share.

## Default commands

A default command runs whenever nothing else is using what it requires:

```java
Command holdTurretForward = Command.build()
        .onUpdate(() -> turret.setTarget(0))
        .requires(turret);
setDefault(holdTurretForward);        // runs whenever nothing else is using the turret
schedule(turret.moveTo(90));          // takes over; when it finishes, the default starts again
```

- A default needs at least one requirement, so HWW knows when it's free to run.
- Any other command takes over from it, whatever its options. When that command ends, the default starts again from the beginning.
- Defaults begin at START. They don't run during INIT.
- Setting a new default that shares a requirement with an old one replaces the old one.
- Cancelling a default doesn't switch it off, because it starts again in the next loop. Remove it instead:

```java
removeDefault(holdTurretForward);     // the way to switch a default off
```

## When commands run

- `schedule(...)` only adds the command to a queue. Commands are started and stepped once per loop, after `onTick()` (or `onInitLoop()`) and before the mechanism controls.
- Scheduled from a hook, a command starts in that same loop. Scheduled from inside another command, it starts in the next loop.
- A command's first `update` happens in the loop it starts in.
- Commands you schedule during INIT run during INIT, and carry on through START.
- When the opmode stops, every running command is cancelled.

## Common mistakes

**Working out a value when the command is made instead of when it runs.** Arguments are evaluated when you call the method, which may be long before the command starts. An autonomous builds its whole routine when START is pressed.

```java
// Wrong: getPose() is read now, when the command is made, not when it runs
Command aim = turret.moveTo(robot.getPose().bearingTo(goal));
```

```java
// Right: the command is made when it starts, from the pose at that moment
Command aimNow = defer(() -> turret.moveTo(robot.getPose().bearingTo(goal)), turret);
```

`defer` builds the command at the moment it starts. List what it will require, because the command doesn't exist yet when it's scheduled. Code in `onStart` and `onUpdate` of `Command.build()` also runs when the command does.

**Expecting `cancel` to stop a mechanism.** Cancelling a command stops the command. A control keeps the last target it was given:

```java
Command spinUp = flywheel.spinUpTo(3000);
schedule(spinUp);
// later, while it's still spinning up:
cancel(spinUp);                     // the command stops waiting, but the flywheel keeps its 3000 RPM target
schedule(flywheel.spinDown());      // this is what slows it down
```

**Setting a target directly while a command is using the control.** `lift.setTarget(0)` doesn't interrupt a running `lift.moveTo(28)`. It only changes the target underneath it. Schedule `lift.moveTo(0)` instead, so the newest wins.

**Cancelling a copy.** `ifBusy`, `uninterruptible` and (except on a command made with `Command.build()`) `requires` return a new command. Keep and cancel the one you scheduled.

**Using one command object in two places at once.** A command can run again after it ends, but one object can't run twice at the same time. Call the method again to get another.

**Waiting inside a command.** A command's code must return quickly, like a hook. Use `doneWhen`, `waitUntil` or `waitSeconds` to wait.
