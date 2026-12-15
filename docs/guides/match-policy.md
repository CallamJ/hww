# Keep or discard a match snapshot

By default, only the next user INIT can restore a snapshot. Add a [MatchStatePolicy](../reference/match-state-policy.md) to let a diagnostic run first or to reject a short test run.

## Set the policy

In the [robot configuration](../between-opmodes.md#share-the-configuration), add `.policy(...)` before `.build()`. Here `SensorCheck` is a team diagnostic opmode.

Use `import static org.firstinspires.ftc.teamcode.core.MatchStatePolicy.Decision.*;` for the decision constants.

```java
public static final MatchStateConfig<Chip> MATCH =
        MatchStateConfig.builder(Chip.class)
                .pose()
                .policy((snapshot, next) -> {
                    if (snapshot.autoRunSeconds() < 5) return DISCARD;
                    if (next.is(SensorCheck.class)) return KEEP;
                    return DEFAULT;
                })
                .build();
```

## Choose a decision

| [Decision](../reference/match-state-policy-decision.md) | Effect at this INIT |
| --- | --- |
| `DEFAULT` | Restore for an eligible teleop. Otherwise discard. |
| `KEEP` | Start this run fresh and offer the original snapshot at the next user INIT. |
| `DISCARD` | Start fresh and remove the snapshot. |
| `RESTORE` | Restore once if eligible. An incompatible opmode still discards the snapshot. |

[next.canRestore()](../reference/match-state-policy-next-op-mode.md#canrestore) requires a teleop with the same robot class, alliance and configuration object. `next.is(...)` includes subclasses. Use `next.opModeClass()` for exact class comparisons.

The [snapshot](../reference/match-state-policy-snapshot.md) supplies the auto class, alliance, age, elapsed auto time and number of intervening opmodes. `routineCompleted()` is true only after normal completion by the sampled loop. `autoRunSeconds()` includes time after completion up to that sample.

Only valid, unexpired snapshots reach the policy. **KEEP preserves the original age.** A new snapshot replaces the previous one. Restoration consumes it.

HWW records the decision and any `because(...)` message in the [hub log](../tools.md#reading-the-log). For a non-HWW opmode the policy runs on the SDK event loop. Use the supplied metadata and return immediately without hardware or gamepad access.
