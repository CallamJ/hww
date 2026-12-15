# Decision for HandoffPolicy

`org.firstinspires.ftc.teamcode.core.HandoffPolicy.Decision`

The return value of [HandoffPolicy](handoff-policy.md). `DEFAULT` restores an eligible snapshot and discards an incompatible one. `RESTORE` uses the same compatibility checks. `DISCARD` invalidates the snapshot. `KEEP` starts this opmode fresh and preserves the original sample until a later INIT or expiry.

## Methods

### because

`Decision because(String reason)`

Returns a copy of the decision with a reason for telemetry and the hub log. The reason must be non-null.

## Related pages

[Keeping or discarding a snapshot](../between-opmodes.md#keeping-or-discarding-a-snapshot) · [Class index](README.md) · [Method index](methods.md)
