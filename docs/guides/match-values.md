# Transfer mechanism positions and custom values

Use `position()` for a relative position control and `value()` for a measurement with a custom getter and setter.

## Declare the measurements

Import `org.firstinspires.ftc.teamcode.core.MatchStateConfig` in the robot class. This configuration selects the field pose, the lift's measured height and a team-defined count. HWW stores the measurements in a separate snapshot. Each lambda receives the robot for the current run.

```java
private int collected;

public static final MatchStateConfig<Chip> MATCH =
        MatchStateConfig.builder(Chip.class)
                .pose()
                .position("Lift (in)", r -> r.lift)
                .value("Collected", r -> r.collected, (r, n) -> r.collected = n)
                .maxAgeSeconds(30)
                .build();
```

Return `Chip.MATCH` from [both opmodes](../between-opmodes.md#share-the-configuration). Each getter runs after commands and controls in every active auto loop. Each setter runs once on the new robot at teleop INIT.

## Nothing is held at first

Restoring a measurement leaves a new control idle. To hold a raised lift, select the hold after restoration in teleop.

```java
@Override
protected void onInitialize() {
    robot.lift.holdCurrentPosition();
}
```

> **Movement at INIT.** Selecting a hold can apply power before START. Keep restore setters free of motor and servo writes.

<details markdown="1">
<summary>Supported values and sensor errors</summary>

Choose unique names. Use supported numeric values, booleans, characters, strings, enum constants or HWW poses. For a hub position control, use `.value("Arm (deg)", r -> r.arm.getPosition(), (r, angle) -> r.arm.resetPosition(angle))`.

A throwing getter, `null`, a nonfinite number or an unsupported value invalidates that whole sample. A later good loop can replace it. If the latest sample is invalid, teleop starts fresh. A failed setter stops INIT with the value's name to prevent driving with a partial restore.

</details>

[All builder settings](../reference/match-state-config-builder.md) · [Encoder zeros](../concepts/encoder-zeros.md)
