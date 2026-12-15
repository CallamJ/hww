# Decision for MatchStatePolicy

`org.firstinspires.ftc.teamcode.core.MatchStatePolicy.Decision`

The return value of [MatchStatePolicy](match-state-policy.md). `DEFAULT` restores an eligible snapshot and discards an incompatible one. `RESTORE` uses the same compatibility checks. `DISCARD` invalidates the snapshot. `KEEP` starts this opmode fresh and preserves the original sample until a later INIT or expiry.

## Methods

### because

`Decision because(String reason)`

Returns a copy of the decision with a reason for the hub log. The reason must be non-null.

## Related pages

[Keeping or discarding a snapshot](../guides/match-policy.md) · [Class index](README.md) · [Method index](methods.md)
