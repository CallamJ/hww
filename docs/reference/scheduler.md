# Scheduler

`dev.cjomaa.hww.commands.Scheduler`

Coordinates commands and resource ownership for one opmode. HWW creates an instance automatically. Use the scheduling methods inherited from [OpModeCore](op-mode-core.md) in opmode code.

## Construction and methods

### Constructor

`Scheduler()`

`Scheduler(Consumer<Command> onFinished)`

Constructs a separate scheduler. The optional completion listener receives each normally finished scheduled command after `end(false)`. It receives the scheduled object itself.

## Scheduling

### schedule

`void schedule(Action action)`

Queues a command or plain code for the next scheduler update. A command is scheduled as the same object, so it can be canceled. Plain code runs once. Scheduling an already running instance restarts it under the usual conflict rules.

### cancel

`void cancel(Command command)`

Removes the exact instance from the queue or wait list, or interrupts it if running. A canceled default remains registered.

### cancelAll

`void cancelAll()`

Clears pending and waiting commands and interrupts running commands. Leaves defaults registered.

### isScheduled

`boolean isScheduled(Command command)`

Returns `true` for pending, waiting or running commands.

### isRunning

`boolean isRunning(Command command)`

Returns `true` only between start and termination of the scheduled instance.

## Defaults

### setDefault

`void setDefault(Command command)`

Registers a command to run when its resources are free. Replaces any default sharing a requirement. Throws `IllegalArgumentException` for an empty requirement set.

### removeDefault

`void removeDefault(Command command)`

Removes the registration and interrupts the default if it is running.

## Loop updates

### update

`void update()`

Resolves pending commands, then waiting commands, then starts available defaults and steps running commands. Commands queued during this step start on the next update.

### updateDuringInit

`void updateDuringInit()`

Processes scheduled and waiting commands without starting defaults. Running commands continue across START.

## Related pages

[Scheduling](../commands.md#scheduling) · [Class index](README.md) · [Method index](methods.md)
