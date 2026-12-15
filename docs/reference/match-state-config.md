# MatchStateConfig

`org.firstinspires.ftc.teamcode.core.MatchStateConfig`

Defines the measurements to save and the rules for restoring them. HWW calls `matchStateConfig()` once at INIT in [RobotAuto](robot-auto.md#matchstateconfig) and [RobotTeleOp](robot-tele-op.md#matchstateconfig). Both overrides must return the same instance. The robot class and alliance must also match.

## Methods

### builder

`static <R extends Robot> Builder<R> builder(Class<R> robotType)`

Starts a [MatchStateConfig.Builder](match-state-config-builder.md) for the concrete robot class. Build once and store the configuration in a shared `static final` field. See [measurements](../guides/match-values.md), [expiry](../between-opmodes.md#when-it-starts-fresh) and [policy decisions](../guides/match-policy.md).

## Related pages

[Passing values from autonomous to teleop](../between-opmodes.md#share-the-configuration) · [Class index](README.md) · [Method index](methods.md)
