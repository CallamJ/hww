# Action

`dev.cjomaa.hww.commands.Action`

Something to run: a [Command](command.md), or plain code. Methods that run things take actions, so a lambda or a method reference can go wherever a command goes. `Command` extends this interface.

Code used as an action takes no arguments and returns nothing. It runs once, and the action completes on its first update, as with [run](commands.md#run). [repeat](commands.md#repeat) runs it once per loop.

A lambda is an `Action` and never a `Command`. Where a `Command` is required, such as a `Command` variable or a chained call like [requires](command.md#requires), wrap the code in `run`. [setDefault](op-mode-core.md#setdefault) also requires a `Command`: use `repeat(code).requires(mechanism)` there.

HWW's build check rejects an expression lambda or method reference that discards a command, including `() -> lift.moveTo(28)` and `score::get` for a `Supplier<Command>` named `score`. See [Code as a command](../commands.md#code-as-a-command).

## Methods

### start

`void start()`

Runs once when the action begins. For plain code, this is the code.

## Related pages

[Command scheduling](../commands.md) · [Class index](README.md) · [Method index](methods.md)
