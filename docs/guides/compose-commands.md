# Combine commands

Import the [Commands](../reference/commands.md) factories. Each group returns a single command for `schedule` or `RobotAuto.routine()`.

```java
import static dev.cjomaa.hww.commands.Commands.*;
```

## Choose when a group finishes

```java
schedule(sequence(
        parallel(lift.moveTo(28), arm.moveTo(95)),
        () -> claw.setPosition(1),
        waitSeconds(0.3),
        race(arm.moveTo(0), waitSeconds(2))));
```

The lift and arm move together. Once both moves finish, the claw opens. After 0.3 seconds, the arm returns to zero. The final step waits at most two seconds. If the timer wins, the arm control still holds the zero target.

| Factory | Completion |
| --- | --- |
| `sequence(a, b, c)` | Each step starts in the loop the previous one finishes. The group ends after the last step. |
| `parallel(a, b)` | All children finish. |
| `race(a, b)` | The first child finishes. The group interrupts remaining children. |
| `deadline(a, b, c)` | The first argument finishes. The group interrupts remaining children. |
| `repeat(a, times)` | The requested count completes. Each new run starts on the next loop. |
| `repeat(a)` | Repeats until interrupted, starting each new run on the next loop. Given code, it runs the code every loop. |

The group holds all [requirements](../commands.md#requirements-who-gets-the-mechanism) until it ends. Concurrent children must have distinct requirements. Sequence steps can reuse the same mechanism.

## Add actions and waits

[Code is an action too](../commands.md#code-as-a-command): a lambda or a method reference runs once, and the next step starts in the same loop. `run(code)` does the same and returns a command you can chain onto. `repeat(code)` runs the code every loop until interrupted. `waitSeconds(seconds)` and `waitUntil(condition)` delay the next step while the rest of the robot continues to update.

```java
schedule(lift.moveTo(28)
        .with(arm.moveTo(95))
        .then(() -> claw.setPosition(1))
        .withTimeout(3));
```

This timeout applies to the whole sequence. If it expires while the moves are running, the claw step is skipped. Placing `withTimeout(3)` before `then(...)` would allow the claw to open after the timeout.

| Chain | Equivalent behavior |
| --- | --- |
| `a.then(b)` | Sequence |
| `a.with(b)` | Parallel |
| `a.raceWith(b)` | Race |
| `a.until(condition)` | Interrupt `a` if the condition becomes true first |
| `a.withTimeout(seconds)` | Interrupt `a` if the timeout expires first |
| `a.unless(condition)` | Skip `a` when the condition is true at start |

```java
schedule(Command.build()
        .onStart(() -> intake.setPower(1))
        .onEnd(interrupted -> intake.setPower(0))
        .requires(intake)
        .until(hasSample::isPressed));
```

The intake stops on detection or cancellation because cleanup runs in `onEnd`. A separate final step in a sequence would be skipped on cancellation.

## Choose an action at start

Use `either(condition, a, b)` for two choices or `select(key, choices)` for a lookup. These are alternative ways to choose the lift height. Each reserves the requirements of every possible choice. An unmatched key completes immediately.

```java
schedule(either(() -> scoringHigh, lift.moveTo(28), lift.moveTo(14)));
```

For a team enum `Target` with `LOW` and `HIGH` values, define a map and supply the current selection.

```java
Map<Target, Command> heights = new EnumMap<>(Target.class);
heights.put(Target.LOW, lift.moveTo(14));
heights.put(Target.HIGH, lift.moveTo(28));
schedule(select(() -> target, heights));
```

## Read a value when a step starts

Java evaluates method arguments immediately. This example reads the pose when the routine is constructed.

```java
Command aim = turret.moveTo(robot.getPose().bearingTo(goal));
```

[defer](../reference/commands.md#defer) builds its child when that step starts. Declare the child's requirements up front so the scheduler can reserve them.

```java
Command aimNow = defer(() -> turret.moveTo(robot.getPose().bearingTo(goal)), turret);
```
