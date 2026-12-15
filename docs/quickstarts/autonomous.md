# Follow an autonomous path

An autonomous routine can use the same route on both alliances. This example defines three poses on red and uses field symmetry to calculate the blue route. The robot drives to a waypoint, pauses for half a second and continues to a parking position.

For your drivetrain, [Pedro Pathing’s tuning guide](https://pedropathing.com/docs/pathing/tuning) covers the [settings](../tools.md#tuning-the-drive) in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/drive/pedroPathing/Constants.java`. The supplied configuration uses motors `LFront`, `RFront`, `LRear`, `RRear` and a goBILDA Pinpoint named `pinpoint`.

## The Pedro robot class

Extending [PedroRobot](../reference/pedro-robot.md) gives your robot a `drive` field and updates Pedro’s follower each loop. The constructor takes a factory method that builds the follower at INIT.

In this example, `PathRobot` uses `Constants::create`.

```java
public class PathRobot extends PedroRobot {
    public PathRobot(RobotContext context) {
        super(context, Constants::create);
    }
}
```

## Field symmetry

Your robot’s `fieldSymmetry()` defines how a pose on one alliance maps to the other. The choice depends on the field layout.

For example, [MIRROR_Y](../poses.md#mapping-between-alliances) keeps x and reverses the signs of y and heading. A red pose of `(−24, 24, 45°)` becomes `(−24, −24, −45°)` on blue.

```java
@Override
protected FieldSymmetry fieldSymmetry() {
    return FieldSymmetry.MIRROR_Y;
}
```

<details markdown="1">
<summary>Full file · PathRobot.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.teamcode.core.PedroRobot;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.drive.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.utilities.FieldSymmetry;

public class PathRobot extends PedroRobot {
    public PathRobot(RobotContext context) {
        super(context, Constants::create);
    }

    @Override
    protected FieldSymmetry fieldSymmetry() {
        return FieldSymmetry.MIRROR_Y;
    }
}
```

</details>

## One routine for both alliances

You can share a routine across alliances by defining `startPose()` and `routine()` in a common `RobotAuto` class with your robot type.

For example, both opmodes below inherit the route from `PathAuto`. Each selects an alliance with `RedAlliance` or `BlueAlliance`.

```java
public abstract class PathAuto extends RobotAuto<PathRobot> {
    @Autonomous(name = "Red Path")
    public static class Red extends PathAuto implements RedAlliance {}

    @Autonomous(name = "Blue Path")
    public static class Blue extends PathAuto implements BlueAlliance {}
}
```

## Starting pose and destinations

A [Pose](../reference/pose.md) specifies x and y in inches from field center and a heading in degrees. You can write all your poses for one alliance and let HWW map them to the other.

Here the constants in `PathAuto` describe the red route. The coordinates depend on your field layout, and the route must be clear on both sides.

```java
private static final Pose START = new Pose(-60, 12, 0);
private static final Pose WAYPOINT = new Pose(-24, 24, 45);
private static final Pose PARK = new Pose(-12, 48, 90);
```

At INIT, HWW sets the localizer’s estimate to the pose you return from `startPose()`. The robot must already be there. For a route written on red, `robot.fromRed(START)` returns `START` unchanged for red and applies the field symmetry for blue.

```java
@Override
protected Pose startPose() {
    return robot.fromRed(START);
}
```

## Drive commands and pauses

[RobotAuto](../reference/robot-auto.md#routine) schedules one command at START. A [sequence](../guides/compose-commands.md) combines several commands into one and runs them in order.

`robot.drive.fromRed().lineTo(…)` maps the destination for the selected alliance and drives there in a straight line. Each drive starts from the robot’s measured pose when the command begins.

To pause at a waypoint, you can put a wait between two drive commands in `routine()`. Here the half-second wait begins when the first drive finishes.

```java
@Override
protected Command routine() {
    return sequence(
            robot.drive.fromRed().lineTo(WAYPOINT),
            waitSeconds(0.5),
            robot.drive.fromRed().lineTo(PARK));
}
```

For a route without a pause, you can [chain the segments](../driving.md#chain-segments) in one drive command.

<details markdown="1">
<summary>Full file · PathAuto.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.BlueAlliance;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.RobotAuto;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import static org.firstinspires.ftc.teamcode.commands.Commands.sequence;
import static org.firstinspires.ftc.teamcode.commands.Commands.waitSeconds;

public abstract class PathAuto extends RobotAuto<PathRobot> {
    private static final Pose START = new Pose(-60, 12, 0);
    private static final Pose WAYPOINT = new Pose(-24, 24, 45);
    private static final Pose PARK = new Pose(-12, 48, 90);

    @Override
    protected Pose startPose() {
        return robot.fromRed(START);
    }

    @Override
    protected Command routine() {
        return sequence(
                robot.drive.fromRed().lineTo(WAYPOINT),
                waitSeconds(0.5),
                robot.drive.fromRed().lineTo(PARK));
    }

    @Autonomous(name = "Red Path")
    public static class Red extends PathAuto implements RedAlliance {}

    @Autonomous(name = "Blue Path")
    public static class Blue extends PathAuto implements BlueAlliance {}
}
```

</details>

## The route on the field

Before **INIT**, the robot must be at the starting pose for the selected alliance. It should remain still while the localizer initializes.

In this example, **Red Path** starts at `(−60, 12, 0°)` and **Blue Path** starts at `(−60, −12, 0°)`.

At **START**, the robot drives to the waypoint, pauses for half a second and continues to the parking position.
