# Commands

`dev.cjomaa.hww.commands.Commands`

Static factories for [Command](command.md) instances. Parameters of type [Action](action.md) accept a command or plain code. Groups reserve the union of their children's requirements for the entire run. Parallel, race and deadline groups reject a repeated command instance or a shared requirement with `IllegalArgumentException`.

## Actions and waits

### run

`static Command run(Runnable action)`

Returns a command that executes the action once at start and completes immediately. Code passed as an [Action](action.md) behaves the same. `run` returns a [Command](command.md), for a chained call such as `requires` or wherever a `Command` is required. It does not repeat: [repeat](#repeat) runs code once per loop.

### waitSeconds

`static Command waitSeconds(double seconds)`

Waits for elapsed time in seconds while the loop continues. A negative duration or `NaN` throws `IllegalArgumentException`.

### waitUntil

`static Command waitUntil(BooleanSupplier condition)`

Completes when the condition returns `true`. Use a condition that can be evaluated more than once per loop.

## Groups

### sequence

`static Command sequence(Action... actions)`

Runs commands in order. The next step can start in the same loop that the previous step completes.

### parallel

`static Command parallel(Action... actions)`

Starts all children together. Completes after every child has finished.

### race

`static Command race(Action... actions)`

Starts all children together. The first completion ends the group and interrupts unfinished children.

### deadline

`static Command deadline(Action deadline, Action... others)`

Starts all children together. Completion of the first argument ends the group and interrupts the remaining active children.

### repeat

`static Command repeat(Action action)`

`static Command repeat(Action action, int times)`

Without a count, restarts the action on the next loop after each completion, until interrupted. Code passed in place of a command runs once per loop, as in `repeat(() -> turret.setTarget(angle))`. Add a condition with `until` or a duration with `withTimeout`.

With a count, runs the action the specified number of times. Each additional run starts on a later loop. A negative count throws `IllegalArgumentException`.

## Runtime selection

### either

`static Command either(BooleanSupplier condition, Action ifTrue, Action ifFalse)`

Chooses one branch at start. The group reserves both branches' requirements.

### select

`static <K> Command select(Supplier<K> key, Map<K, ? extends Action> choices)`

Reads the key at start. A missing key selects `Command.NONE`. The group reserves requirements from all choices.

### defer

`static Command defer(Supplier<? extends Action> factory, Object... requirements)`

Calls the factory at start. Declare all resources the resulting command can use in the arguments. The scheduler reserves only the declared set.

## Related pages

[Combine commands](../guides/compose-commands.md) · [Class index](README.md) · [Method index](methods.md)
