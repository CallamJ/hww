# Handle command conflicts

A command reserves each object passed to `requires(...)`. When two commands need the same object, the newest request normally wins.

## Choose who gets the mechanism

Commands from a control already require that control. Every drive command requires `robot.drive`.

```java
schedule(lift.moveTo(28));
schedule(lift.moveTo(0));
```

A command that already started receives `end(true)` when interrupted. [IfBusy](../reference/if-busy.md) changes the incoming request's behavior. `uninterruptible()` protects a running command.

```java
schedule(lift.moveTo(0).ifBusy(IfBusy.WAIT));
schedule(lift.moveTo(0).ifBusy(IfBusy.SKIP));
schedule(lift.moveTo(28).uninterruptible());
```

| Existing owner | Default incoming request | `WAIT` | `SKIP` |
| --- | --- | --- | --- |
| Ordinary command | Interrupt owner | Wait for release | Skip request |
| Uninterruptible command | Skip request | Wait for release | Skip request |
| Default command | Take over | Take over | Take over |

A group reserves the union of its children's requirements throughout its run. A conflict with one child can interrupt the whole group. Apply `ifBusy` and `uninterruptible` to the outer command passed to `schedule`. Concurrent children in `parallel`, `race` and `deadline` cannot share a requirement.

## Avoid conflicting targets

- Direct `lift.setTarget(0)` changes the target of a running move. Schedule `lift.moveTo(0)` to interrupt the previous command.
- `ifBusy`, `uninterruptible` and `requires` on a non-builder return new objects. Save the decorated command for cancellation.
- Reuse a command after it ends. Construct separate instances for concurrent uses.

[Default commands](../commands.md#default-commands) · [Override a default](manual-override.md)
