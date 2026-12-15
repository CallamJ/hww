# Builder for MatchStateConfig

`org.firstinspires.ftc.teamcode.core.MatchStateConfig.Builder`

Configures the values, maximum age and policy of a [MatchStateConfig](match-state-config.md). Register each value with a unique, nonblank name.

## Methods

### pose

`Builder<R> pose()`

Samples `robot.getPose()` under the name `Pose`. A successful restore applies `setPose` before teleop initialization and skips its `startPose()`.

### position

`Builder<R> position(String name, Function<R, PositionControl> control)`

Samples a relative [PositionControl](position-control.md) in mechanism units. Restores with `resetPosition`. A fresh control stays idle until assigned a target or hold. Omit controls configured with an absolute sensor.

### value

`<T> Builder<R> value(String name, Function<R, T> getter, BiConsumer<R, T> setter)`

Samples a custom value on the autonomous robot. The setter receives the new teleop robot and the saved value once at INIT. Supported values are primitive wrappers, strings, enums and finite HWW poses. A duplicate or empty name throws `IllegalArgumentException`.

### maxAgeSeconds

`Builder<R> maxAgeSeconds(double seconds)`

Sets the age limit from sampling to INIT. The default is 30 seconds. A nonfinite or nonpositive value throws `IllegalArgumentException`.

### policy

`Builder<R> policy(MatchStatePolicy policy)`

Assigns a [MatchStatePolicy](match-state-policy.md) to the sending configuration. It can keep a valid snapshot through an intervening opmode.

### build

`MatchStateConfig<R> build()`

Returns the shared handoff configuration. Throws `IllegalStateException` if no values were registered.

## Related pages

[Transfer custom values](../guides/match-values.md) · [Class index](README.md) · [Method index](methods.md)
