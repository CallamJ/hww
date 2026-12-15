# CommandBuilder

`org.firstinspires.ftc.teamcode.commands.CommandBuilder`

Implements [Command](command.md). Each callback setter replaces that callback and returns the builder. Schedule the resulting builder directly.

## Callbacks

### onStart

`CommandBuilder onStart(Runnable start)`

Sets the one-time action at the start of each run.

### onUpdate

`CommandBuilder onUpdate(Runnable update)`

Sets the action executed on each command update.

### doneWhen

`CommandBuilder doneWhen(BooleanSupplier done)`

Sets the completion condition. Without a condition, the command runs until interrupted.

### onEnd

`CommandBuilder onEnd(Consumer<Boolean> end)`

Sets the final action. The argument is `true` for interruption.

### requires

`CommandBuilder requires(Object... more)`

Adds resources to this builder's requirements. Repeated calls accumulate requirements.

## Scheduler callbacks

### start

`void start()`

Invokes the configured start action.

### update

`void update()`

Invokes the configured update action.

### isDone

`boolean isDone()`

Evaluates the completion condition.

### end

`void end(boolean interrupted)`

Passes the interruption flag to the end action.

### requirements

`Set<Object> requirements()`

Returns a read-only view of the accumulated requirements.

## Related pages

[Writing your own](../commands.md#writing-your-own) · [Class index](README.md) · [Method index](methods.md)
