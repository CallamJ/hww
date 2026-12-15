# Commands

`org.firstinspires.ftc.teamcode.commands.Commands`

Static factories for [Command](command.md) instances. Groups reserve the union of their children's requirements for the entire run. Parallel, race and deadline groups reject a repeated command instance or a shared requirement with `IllegalArgumentException`.

## Actions and waits

### instant

`static Command instant(Runnable action)`

Executes the action once at start and completes immediately.

### run

`static Command run(Runnable action)`

Executes the action on each update until interrupted. Add a condition with `until` or a duration with `withTimeout`.

### waitSeconds

`static Command waitSeconds(double seconds)`

Waits for elapsed time in seconds while the loop continues. A negative duration or `NaN` throws `IllegalArgumentException`.

### waitUntil

`static Command waitUntil(BooleanSupplier condition)`

Completes when the condition returns `true`. Use a condition that can be evaluated more than once per loop.

## Groups

### sequence

`static Command sequence(Command... commands)`

Runs commands in order. The next step can start in the same loop that the previous step completes.

### parallel

`static Command parallel(Command... commands)`

Starts all children together. Completes after every child has finished.

### race

`static Command race(Command... commands)`

Starts all children together. The first completion ends the group and interrupts unfinished children.

### deadline

`static Command deadline(Command deadline, Command... others)`

Starts all children together. Completion of the first argument ends the group and interrupts the remaining active children.

### repeat

`static Command repeat(Command command, int times)`

Runs a command the specified number of times. Each additional run starts on a later loop. A negative count throws `IllegalArgumentException`.

### forever

`static Command forever(Command command)`

Restarts the command on the next loop after each completion, until interrupted.

## Runtime selection

### either

`static Command either(BooleanSupplier condition, Command ifTrue, Command ifFalse)`

Chooses one branch at start. The group reserves both branches' requirements.

### select

`static <K> Command select(Supplier<K> key, Map<K, Command> choices)`

Reads the key at start. A missing key selects `Command.NONE`. The group reserves requirements from all choices.

### defer

`static Command defer(Supplier<Command> factory, Object... requirements)`

Calls the factory at start. Declare all resources the resulting command can use in the arguments. The scheduler reserves only the declared set.

## Related pages

[Combine commands](../guides/compose-commands.md) · [Class index](README.md) · [Method index](methods.md)
