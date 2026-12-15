# Share a robot between opmodes

Define the hardware and a command in a [Robot](../reference/robot.md) subclass. Teleop can schedule the command on a button press. Autonomous can return the same command from `routine()`.

Create the following three files in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`. Both opmodes use the red alliance and run without a drivetrain.

## Configure the hardware

- Name the motor `lift` and the positional servo `claw`. Connect the motor encoder. The example assumes a 312 RPM Yellow Jacket, a 1.5-inch spool and 30 inches of travel. Adjust the gearing, limits, gain, scoring height and servo position for your robot.
- Power on the hub with the lift fully lowered. This example uses the hub encoder count as its reference. It assumes the count stays valid across both runs. If that assumption fails, [establish a known zero](../concepts/encoder-zeros.md) before moving.

## SharedRobot.java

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

HWW constructs a new `SharedRobot` at every INIT. The two opmodes share the class definition. Each run gets its own hardware wrappers and controls. Each call to `score()` creates a fresh [sequence](../guides/compose-commands.md) that raises the lift to 28 inches, opens the claw, waits 0.3 seconds and lowers the lift to zero.

## SharedTeleOp.java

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

Select **Shared TeleOp** and check the height at INIT. After START, press Y on gamepad 2 to score. D-pad down schedules a move that requires the same lift. The scheduler [interrupts the sequence](../commands.md#requirements-who-gets-the-mechanism) and returns the lift to zero.

## SharedAuto.java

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

Select **Shared Auto** and press **INIT**. This robot has no localizer, so `startPose()` returns `null`. At START, [RobotAuto](../reference/robot-auto.md) calls `routine()` and schedules the returned command once.

To transfer measured values between runs, configure a [MatchHandoff](../between-opmodes.md).
