# Transfer state from autonomous to teleop

Return the same [MatchStateConfig](reference/match-state-config.md) from autonomous and teleop. HWW saves the measured values in memory and restores them at teleop INIT.

## Share the configuration

In the robot class, declare a shared field for the pose.

```java
public static final MatchStateConfig<MyRobot> MATCH =
        MatchStateConfig.builder(MyRobot.class)
                .pose()
                .build();
```

Override `matchStateConfig()` in both [RobotAuto](reference/robot-auto.md#matchstateconfig) and [RobotTeleOp](reference/robot-tele-op.md#matchstateconfig). A practice opmode can omit the override to start fresh.

```java
@Override
protected MatchStateConfig<MyRobot> matchStateConfig() {
    return MyRobot.MATCH;
}
```

> **Build once.** Both opmodes must return `MyRobot.MATCH`. Calling `build()` twice produces incompatible configurations, even with identical settings.

## Verify the restore at INIT

A matching teleop restores the pose before `onInitialize()` and skips `startPose()`. [restoredFromAuto()](reference/robot-tele-op.md#restoredfromauto) tells you whether HWW applied the snapshot.

HWW adds no match-state telemetry. To show the restored pose on the Driver Station until START, you can add this to your teleop.

```java
@Override
protected void onInitialize() {
    if (restoredFromAuto()) {
        display.put("Restored pose", robot.getPose()).whenever(() -> !isStarted());
    }
}
```

For a live reading, [display.show](reference/display.md#show) can track `robot::getPose` throughout the run.

## When it starts fresh

By default, only the next user opmode can restore a snapshot. The robot class, alliance and configuration must match. The snapshot expires **30 seconds after the last sample**.

- STOP during a routine preserves the last completed active loop. STOP before the first completed loop or a crash leaves no usable sample.
- An intervening test, another teleop INIT or an app restart clears the opportunity.
- Moving a mechanism by hand can invalidate a saved position. Recalibrate any mechanism that moved.

## Related tasks

- [Transfer mechanism positions and custom values](guides/match-values.md)
- [Keep or discard snapshots with a policy](guides/match-policy.md)
- [Check which readings persist between runs](concepts/state-lifetime.md)
