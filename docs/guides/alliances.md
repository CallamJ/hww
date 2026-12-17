# Select the alliance

Use one opmode class for the shared routine and register a separate Driver Station entry for each side.

## Register both entries

Place these two classes inside an abstract `MainTeleOp` that extends `RobotTeleOp<MyRobot>`.

```java
@TeleOp(name = "Red TeleOp")
public static class Red extends MainTeleOp implements RedAlliance {}
@TeleOp(name = "Blue TeleOp")
public static class Blue extends MainTeleOp implements BlueAlliance {}
```

Each entry implements exactly one of [RedAlliance](../reference/red-alliance.md) or [BlueAlliance](../reference/blue-alliance.md). With both markers or neither, the default `alliance()` fails at INIT.

For a fixed-side test opmode, override `alliance()` instead.

```java
@Override protected Alliance alliance() { return Alliance.RED; }
```

## Select values by alliance

Use [Alliance.pick](../reference/alliance.md#pick) to select between values. The first argument is red's value.

```java
static final int RED_GOAL_TAG = 24, BLUE_GOAL_TAG = 20;

int goalTag() {
    return getAlliance().pick(RED_GOAL_TAG, BLUE_GOAL_TAG);
}
```

## Writing poses once

Override `fieldSymmetry()` with the season's [field transformation](../poses.md#mapping-between-alliances). `fromRed(pose)` returns the original pose on red and the transformed pose on blue. `fromBlue(pose)` reverses those roles. `robot.drive.fromRed()` applies the mapping to each path input.

Both conversions throw on either alliance without an explicit symmetry. [Field-centric driving](../guides/driver-control.md) also requires `redDriverHeading()`, the field heading that red drivers face from their station.

[Complete autonomous example](../quickstarts/autonomous.md) · [Field-centric teleop](../quickstarts/driving.md)
