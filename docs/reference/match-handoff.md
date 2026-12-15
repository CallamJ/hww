# MatchHandoff

`org.firstinspires.ftc.teamcode.core.MatchHandoff`

Defines which measured values cross from autonomous to teleop in memory. Both opmodes must return the same instance. The robot class and alliance must also match.

## Methods

### builder

`static <R extends Robot> Builder<R> builder(Class<R> robotType)`

Starts a [MatchHandoff.Builder](match-handoff-builder.md) for the concrete robot class. Build once and store the configuration in a shared `static final` field. The [handoff guide](../between-opmodes.md#what-the-settings-do) covers measurements, expiry and [policy decisions](../between-opmodes.md#keeping-or-discarding-a-snapshot).

## Related pages

[Passing values from autonomous to teleop](../between-opmodes.md#passing-values-from-autonomous-to-teleop) · [Class index](README.md) · [Method index](methods.md)
