# MatchStatePolicy

`org.firstinspires.ftc.teamcode.core.MatchStatePolicy`

A policy belongs to the autonomous configuration. HWW evaluates it only for valid, unexpired snapshots. It can run on the SDK event loop outside HWW. Use only the supplied data and return immediately.

## Methods

### decide

`Decision decide(Snapshot snapshot, NextOpMode next)`

Returns a [MatchStatePolicy.Decision](match-state-policy-decision.md) based on the [MatchStatePolicy.Snapshot](match-state-policy-snapshot.md) and [MatchStatePolicy.NextOpMode](match-state-policy-next-op-mode.md). An exception or a null decision discards the snapshot. A policy cannot override compatibility or expiry checks.

## Related pages

[Keeping or discarding a snapshot](../guides/match-policy.md) · [Class index](README.md) · [Method index](methods.md)
