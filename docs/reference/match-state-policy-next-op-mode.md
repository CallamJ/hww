# NextOpMode for MatchStatePolicy

`org.firstinspires.ftc.teamcode.core.MatchStatePolicy.NextOpMode`

Describes the opmode entering INIT. Use these checks inside a [MatchStatePolicy](match-state-policy.md).

## Methods

### is

`boolean is(Class<? extends OpMode> opMode)`

Returns `true` for the specified opmode class and its subclasses.

### opModeClass

`Class<? extends OpMode> opModeClass()`

Returns the exact class selected for initialization.

### canRestore

`boolean canRestore()`

Returns `true` for a teleop with the matching robot class, alliance and shared [MatchStateConfig](match-state-config.md).

## Related pages

[Keeping or discarding a snapshot](../guides/match-policy.md) · [Class index](README.md) · [Method index](methods.md)
