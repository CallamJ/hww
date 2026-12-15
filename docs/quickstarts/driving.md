# Set up field-centric driving

Use [fieldCentric](../reference/pedro-drive.md#fieldcentric) to drive relative to the drivers' view of the field. Pushing the left stick forward moves the robot away from the drivers at any robot heading.

## Configure Pedro Pathing

Configure the drivetrain motors, directions and odometry in `drive/pedroPathing/Constants.java`. HWW's supplied configuration uses `LFront`, `RFront`, `LRear`, `RRear` and a goBILDA Pinpoint named `pinpoint`. Follow [Pedro Pathing's tuning guide](https://pedropathing.com/docs/pathing/tuning) and save the results in [HWW's `Constants.java`](../tools.md#tuning-the-drive).

Create both files in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

## DriveRobot.java

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.teamcode.core.PedroRobot;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.drive.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.utilities.FieldSymmetry;

public class DriveRobot extends PedroRobot {
    public DriveRobot(RobotContext context) {
        super(context, Constants::create);
    }

    @Override
    protected FieldSymmetry fieldSymmetry() {
        return FieldSymmetry.MIRROR_Y;
    }

    @Override
    protected double redDriverHeading() {
        return 90;
    }
}
```

[PedroRobot](../reference/pedro-robot.md) creates `robot.drive` and updates the follower each loop. This example places red drivers facing +y (90°) and blue drivers facing −y (−90°). Set [fieldSymmetry](../poses.md#mapping-between-alliances) and `redDriverHeading()` for the current field.

## FieldCentricTeleOp.java

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.BlueAlliance;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.RobotTeleOp;

public abstract class FieldCentricTeleOp extends RobotTeleOp<DriveRobot> {
    @Override
    protected void onInitialize() {
        setDefault(robot.drive.fieldCentric(
                () -> -gamepad1.leftStickY,     // forward
                () -> -gamepad1.leftStickX,     // left
                () -> -gamepad1.rightStickX));  // counter-clockwise
        display.show("Pose", robot::getPose);
    }

    @Override
    protected void onInitLoop() {
        if (gamepad1.optionPressed()) robot.drive.resetHeading();
    }

    @TeleOp(name = "Red Field Drive")
    public static class Red extends FieldCentricTeleOp implements RedAlliance {}

    @TeleOp(name = "Blue Field Drive")
    public static class Blue extends FieldCentricTeleOp implements BlueAlliance {}
}
```

The two nested classes register separate Driver Station entries. [setDefault](../commands.md#default-commands) runs the drive command after START whenever the drive is free. The lambdas read the current gamepad each loop. The inputs are forward, left and counter-clockwise power in the range −1 to 1.

## Set the heading and drive

1. Select **Red Field Drive** or **Blue Field Drive** and press **INIT**.
2. Point the robot away from the drivers. Press Options on gamepad 1. [resetHeading](../reference/pedro-drive.md#resetheading) sets the heading for the selected alliance and keeps x and y. Verify the heading on the display.
3. Press **START**. Drive with the left stick and turn with the right stick. Turn a quarter turn and push the left stick forward again to check the field orientation.

See [Driver control](../guides/driver-control.md) for robot-centric driving, slow mode and automatic heading control.
