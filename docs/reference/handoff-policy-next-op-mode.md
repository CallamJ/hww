# NextOpMode for HandoffPolicy

`org.firstinspires.ftc.teamcode.core.HandoffPolicy.NextOpMode`

Describes the opmode entering INIT. Use these checks inside a [HandoffPolicy](handoff-policy.md).

## Methods

### is

`boolean is(Class<? extends OpMode> opMode)`

Returns `true` for the specified opmode class and its subclasses.

### opModeClass

`Class<? extends OpMode> opModeClass()`

Returns the exact class selected for initialization.

### canRestore

`boolean canRestore()`

Returns `true` for a teleop with the matching robot class, alliance and shared [MatchHandoff](match-handoff.md).

## Related pages

[Keeping or discarding a snapshot](../between-opmodes.md#keeping-or-discarding-a-snapshot) · [Class index](README.md) · [Method index](methods.md)
