# Command

`dev.cjomaa.hww.commands.Command`

An action managed by a [Scheduler](scheduler.md). A command can run again after it ends. Each concurrent use needs a separate instance. `Command.NONE` finishes immediately.

A command is an [Action](action.md). Methods that run things take actions, so plain code can go where a command goes. A lambda is never a `Command`: where one is required, wrap the code in [run](commands.md#run).

## Creation and lifecycle

### build

`static CommandBuilder build()`

Returns a [CommandBuilder](command-builder.md) with no callbacks and no completion condition.

### start

`void start()`

Runs once when the scheduler starts the command. Initialize per-run state here. A class that implements `Command` must define this method and `isDone()`.

### update

`void update()`

Runs once per scheduler step while active, including the first step. Return promptly.

### isDone

`boolean isDone()`

Returns whether the command has completed normally. The scheduler checks this after each update.

### end

`void end(boolean interrupted)`

Runs once for a started command. The argument is `true` for interruption and `false` for normal completion.

## Composition

### then

`Command then(Action... next)`

Returns a sequence containing this command followed by the supplied steps.

### with

`Command with(Action... others)`

Returns a parallel group that finishes after all children finish. Concurrent children must have disjoint requirements.

### raceWith

`Command raceWith(Action... others)`

Returns a group that finishes on the first completion and interrupts unfinished children.

### until

`Command until(BooleanSupplier condition)`

Races this command against a condition. When the condition wins, this command receives `end(true)`.

### withTimeout

`Command withTimeout(double seconds)`

Races this command against a timer in seconds. The timeout interrupts any unfinished work.

### unless

`Command unless(BooleanSupplier condition)`

Evaluates the condition at start. A true result skips this command. Its requirements still belong to the enclosing group.

## Requirements and conflicts

### requirements

`Set<Object> requirements()`

Returns the resources reserved for the run. The default set is empty.

### requires

`Command requires(Object... more)`

Returns a command with the additional requirements. A [CommandBuilder](command-builder.md) adds them to itself. Keep the returned object for cancellation.

### isInterruptible

`boolean isInterruptible()`

Returns whether an incoming command may replace this one by conflict. The default is `true`.

### uninterruptible

`Command uninterruptible()`

Returns a command protected against conflict replacement. Explicit cancellation, STOP and the default-command rules still apply.

### busyBehavior

`IfBusy busyBehavior()`

Returns the incoming command's [IfBusy](if-busy.md) setting. The default is `INTERRUPT`.

### ifBusy

`Command ifBusy(IfBusy behavior)`

Returns a command with the specified behavior when scheduled against a busy requirement. Apply this to the outer command submitted to the scheduler.

## Related pages

[Command scheduling](../commands.md) · [Class index](README.md) · [Method index](methods.md)
