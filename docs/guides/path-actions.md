# Trigger an action along a path

Run the path and a [second command](compose-commands.md) in parallel. Wait for a measured condition before starting the action.

## Start an intake near a waypoint

In `routine()`, use the same alliance mapping for the path and for the distance check. Here `PICKUP` and `SCORE` are [field poses](../driving.md#chain-segments). The robot class exposes an intake motor as `robot.intake`.

```java
return parallel(
        robot.drive.fromRed().lineTo(PICKUP).lineTo(SCORE),
        sequence(
                waitUntil(() -> robot.getPose()
                        .distanceTo2D(robot.fromRed(PICKUP)) < 12),
                instant(() -> robot.intake.setPower(1))));
```

The intake starts within 12 inches of the pickup point. The motor keeps running until another command changes its power or the opmode stops.

> **Allow for corner rounding.** If the path never enters the radius, the wait keeps the group running. Use a [deadline](../reference/commands.md#deadline) to end the wait with the drive command.

Use the [Commands factories](compose-commands.md) for `parallel`, `sequence`, `waitUntil` and `instant`.
