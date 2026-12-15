# Snapshot for HandoffPolicy

`org.firstinspires.ftc.teamcode.core.HandoffPolicy.Snapshot`

Describes the last completed autonomous sample at the time of this INIT. The policy has no access to the previous robot's devices.

## Methods

### autoClass

`Class<? extends OpMode> autoClass()`

Returns the concrete autonomous opmode class.

### alliance

`Alliance alliance()`

Returns the autonomous alliance.

### ageSeconds

`double ageSeconds()`

Returns seconds since sampling. Keeping the snapshot preserves its timestamp.

### autoRunSeconds

`double autoRunSeconds()`

Returns elapsed seconds from scheduling the routine to the sampled loop. Time after the routine completed is included.

### routineCompleted

`boolean routineCompleted()`

Returns `true` only for normal routine completion by the sampled loop. Cancellation and interruption do not count.

### interveningOpModes

`int interveningOpModes()`

Returns how many previous user INITs kept this sample. The first decision sees zero.

## Related pages

[Keeping or discarding a snapshot](../between-opmodes.md#keeping-or-discarding-a-snapshot) · [Class index](README.md) · [Method index](methods.md)
