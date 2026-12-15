# Builder for MatchHandoff

`org.firstinspires.ftc.teamcode.core.MatchHandoff.Builder`

Configures the values, maximum age and policy of a [MatchHandoff](match-handoff.md). Register each value with a unique, nonblank name.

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

`Builder<R> policy(HandoffPolicy policy)`

Assigns a [HandoffPolicy](handoff-policy.md) to the sending configuration. It can keep a valid snapshot through an intervening opmode.

### build

`MatchHandoff<R> build()`

Returns the shared handoff configuration. Throws `IllegalStateException` if no values were registered.

## Related pages

[What the settings do](../between-opmodes.md#what-the-settings-do) · [Class index](README.md) · [Method index](methods.md)
