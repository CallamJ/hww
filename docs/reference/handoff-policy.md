# HandoffPolicy

`org.firstinspires.ftc.teamcode.core.HandoffPolicy`

A policy belongs to the autonomous configuration. HWW evaluates it only for valid, unexpired snapshots. It can run on the SDK event loop outside HWW. Use only the supplied data and return immediately.

## Methods

### decide

`Decision decide(Snapshot snapshot, NextOpMode next)`

Returns a [HandoffPolicy.Decision](handoff-policy-decision.md) based on the [HandoffPolicy.Snapshot](handoff-policy-snapshot.md) and [HandoffPolicy.NextOpMode](handoff-policy-next-op-mode.md). An exception or a null decision discards the snapshot. A policy cannot override compatibility or expiry checks.

## Related pages

[Keeping or discarding a snapshot](../between-opmodes.md#keeping-or-discarding-a-snapshot) · [Class index](README.md) · [Method index](methods.md)
