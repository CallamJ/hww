# Share a robot between opmodes

When several opmodes use the same mechanisms, you can define their hardware and commands once in a [Robot](../reference/robot.md) class. Each opmode decides when to run those commands.

For example, autonomous and teleop might both need to raise a lift, open a claw and lower the lift.

## Shared hardware

Your robot class extends `Robot`. HWW creates a new instance at INIT for each opmode. In the constructor, passing `RobotContext` to `super(context)` gives you access to the opmode’s hardware through `hardware()`.

Here, `SharedRobot` needs a motor named `lift` with an encoder and a positional servo named `claw`. The lift uses [position control](../controls.md#position-control) so the scoring sequence can specify heights in inches. The example assumes a 312 RPM Yellow Jacket, a 1.5-inch diameter spool and 30 inches of travel.

```java
public class SharedRobot extends Robot {
    public final PositionControl lift;
    private final SmartServo claw;

    public SharedRobot(RobotContext context) {
        super(context);
        lift = hardware().motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .travel(Travel.clamped(0, 30))
                .tolerance(0.25)
                .build();
        claw = hardware().servo("claw");
    }
}
```

## Reusable commands

A method on your robot can return a `Command` for any opmode to schedule. If an action has several steps, [sequence](../guides/compose-commands.md) waits for each command to finish before starting the next.

For example, `score()` in `SharedRobot` opens the claw once the lift is within 0.25 inches of its target. The servo command finishes as soon as it sends the position, so the sequence allows 0.3 seconds for the claw to move before lowering the lift.

```java
public Command score() {
    return sequence(
            lift.moveTo(28),
            instant(() -> claw.setPosition(1)).requires(claw),
            waitSeconds(0.3),
            lift.moveTo(0));
}
```

A sequence reserves all the mechanisms its commands require until it ends. Here `moveTo` requires the lift automatically and `requires(claw)` reserves the claw.

<details markdown="1">
<summary>Full file · SharedRobot.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.SmartServo;
import org.firstinspires.ftc.teamcode.hardware.Travel;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda;

import static org.firstinspires.ftc.teamcode.commands.Commands.instant;
import static org.firstinspires.ftc.teamcode.commands.Commands.sequence;
import static org.firstinspires.ftc.teamcode.commands.Commands.waitSeconds;

public class SharedRobot extends Robot {
    public final PositionControl lift;
    private final SmartServo claw;

    public SharedRobot(RobotContext context) {
        super(context);
        lift = hardware().motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .travel(Travel.clamped(0, 30))
                .tolerance(0.25)
                .build();
        claw = hardware().servo("claw");
    }

    public Command score() {
        return sequence(
                lift.moveTo(28),
                instant(() -> claw.setPosition(1)).requires(claw),
                waitSeconds(0.3),
                lift.moveTo(0));
    }
}
```

</details>

## Using your robot in teleop

A teleop can extend `RobotTeleOp` with your robot class as its type argument. HWW makes the `robot` field available before `onInitialize()` runs.

For example, `RobotTeleOp<SharedRobot>` gives the teleop access to the lift height at INIT.

```java
@TeleOp(name = "Shared TeleOp")
public class SharedTeleOp extends RobotTeleOp<SharedRobot> implements RedAlliance {
    @Override
    protected void onInitialize() {
        display.show("Height", robot.lift::getPosition, "in");
    }
}
```

In `onTick()`, a button press can schedule any command your robot provides. Here Y starts scoring and D-pad down lowers the lift. Both commands require the lift, so D-pad down [interrupts the sequence](../guides/command-conflicts.md) if it’s still running.

```java
@Override
protected void onTick() {
    if (gamepad2.yPressed()) schedule(robot.score());
    if (gamepad2.dpadDownPressed()) schedule(robot.lift.moveTo(0));
}
```

<details markdown="1">
<summary>Full file · SharedTeleOp.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.RobotTeleOp;

@TeleOp(name = "Shared TeleOp")
public class SharedTeleOp extends RobotTeleOp<SharedRobot> implements RedAlliance {
    @Override
    protected void onInitialize() {
        display.show("Height", robot.lift::getPosition, "in");
    }

    @Override
    protected void onTick() {
        if (gamepad2.yPressed()) schedule(robot.score());
        if (gamepad2.dpadDownPressed()) schedule(robot.lift.moveTo(0));
    }
}
```

</details>

## Using your robot in autonomous

For autonomous, you can extend `RobotAuto` with the same robot type. Two methods determine how the opmode starts.

- At **INIT**, `startPose()` supplies an initial position for a drive localizer.
- At **START**, HWW schedules the command returned by [routine()](../reference/robot-auto.md#routine).

In this example the robot has no localizer, so `startPose()` returns `null`. The entire routine is the same `robot.score()` command used in teleop.

```java
@Autonomous(name = "Shared Auto")
public class SharedAuto extends RobotAuto<SharedRobot> implements RedAlliance {
    @Override
    protected Pose startPose() {
        return null;
    }

    @Override
    protected Command routine() {
        return robot.score();
    }
}
```

<details markdown="1">
<summary>Full file · SharedAuto.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.RobotAuto;
import org.firstinspires.ftc.teamcode.utilities.Pose;

@Autonomous(name = "Shared Auto")
public class SharedAuto extends RobotAuto<SharedRobot> implements RedAlliance {
    @Override
    protected Pose startPose() {
        return null;
    }

    @Override
    protected Command routine() {
        return robot.score();
    }
}
```

</details>

## Testing a shared command

A shared command should perform the same movements whether a button or an autonomous routine starts it. The gearing, gain, travel limits, scoring height and claw position in this example depend on the mechanism.

> **This example requires the lift to be fully lowered before power-on.** It assumes the hub encoder count starts at zero and stays valid between runs. If your mechanism starts at different positions, it needs a [known zero](../concepts/encoder-zeros.md).

- **Shared TeleOp** displays **Height** at INIT. With the lift lowered, it should read zero. After START, Y on gamepad 2 raises the lift, opens the claw and lowers the lift.
- **Shared Auto** runs the same sequence automatically at START.
