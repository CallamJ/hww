# Follow an autonomous path

Use [RobotAuto](../reference/robot-auto.md) to run a path on either alliance. The robot drives to a waypoint, waits half a second and drives to the parking position. This example only requires a drivetrain and a localizer.

## Configure Pedro Pathing

Configure the drivetrain motors, directions and odometry in `drive/pedroPathing/Constants.java`. HWW's supplied configuration uses `LFront`, `RFront`, `LRear`, `RRear` and a goBILDA Pinpoint named `pinpoint`. Follow [Pedro Pathing's tuning guide](https://pedropathing.com/docs/pathing/tuning) and save the results in [HWW's `Constants.java`](../tools.md#tuning-the-drive).

Create both files in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

## PathRobot.java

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

[PedroRobot](../reference/pedro-robot.md) builds and updates the follower. `MIRROR_Y` maps a red pose `(x, y, heading)` to `(x, −y, −heading)` on blue. Choose the [symmetry](../poses.md#mapping-between-alliances) for your field.

## PathAuto.java

Write the path for red. Replace the example positions with measured coordinates in inches from the field center and headings in degrees. Verify that both routes are clear.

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

## Run the routine

1. Select **Red Path** or **Blue Path**. Place the robot at the starting pose for that alliance. With the sample values, red starts at `(−60, 12, 0°)` and blue starts at `(−60, −12, 0°)`.
2. Press **INIT**. HWW constructs `PathRobot` and applies `startPose()` before `onInitialize()`. `robot.fromRed(START)` maps the initial pose.
3. Press **START**. HWW calls `routine()` and schedules its result once. Each `robot.drive.fromRed().lineTo(...)` maps its destination and starts from the live pose. The first drive finishes before the wait begins.

For continuous motion through waypoints, [chain segments into one path](../driving.md#paths). To overlap movement with other actions, [combine commands](../guides/compose-commands.md). A [MatchHandoff](../between-opmodes.md) can transfer the final pose to teleop.
