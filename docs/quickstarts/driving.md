# Set up field-centric driving

In field-centric driving, pushing the left stick forward moves the robot away from the drivers, even after the robot turns. HWW uses two headings to calculate that movement. One comes from the robot’s localizer. The other describes which way the drivers face.

For your drivetrain, [Pedro Pathing’s tuning guide](https://pedropathing.com/docs/pathing/tuning) covers the [settings](../tools.md#tuning-the-drive) in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/drive/pedroPathing/Constants.java`. The supplied configuration uses motors `LFront`, `RFront`, `LRear`, `RRear` and a goBILDA Pinpoint named `pinpoint`.

## The Pedro robot class

Extending [PedroRobot](../reference/pedro-robot.md) gives your robot a `drive` field and updates Pedro’s follower each loop. The constructor takes a factory method that builds the follower at INIT.

In this example, `DriveRobot` uses `Constants::create`.

```java
public class DriveRobot extends PedroRobot {
    public DriveRobot(RobotContext context) {
        super(context, Constants::create);
    }
}
```

## Driver heading on each alliance

Your robot’s `redDriverHeading()` defines the direction the red drivers face in degrees. HWW uses [field symmetry](../poses.md#mapping-between-alliances) to calculate the blue heading.

On a field where red faces positive y and blue faces negative y, `MIRROR_Y` maps red’s 90° heading to −90° for blue.

```java
@Override
protected FieldSymmetry fieldSymmetry() {
    return FieldSymmetry.MIRROR_Y;
}

@Override
protected double redDriverHeading() {
    return 90;
}
```

<details markdown="1">
<summary>Full file · DriveRobot.java</summary>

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

</details>

## One teleop for both alliances

To share stick controls across alliances, you can define them in a common `RobotTeleOp` class with your robot type.

For example, the two opmodes below inherit their controls from `FieldCentricTeleOp`. Each selects an alliance with `RedAlliance` or `BlueAlliance`.

```java
public abstract class FieldCentricTeleOp extends RobotTeleOp<DriveRobot> {
    @TeleOp(name = "Red Field Drive")
    public static class Red extends FieldCentricTeleOp implements RedAlliance {}

    @TeleOp(name = "Blue Field Drive")
    public static class Blue extends FieldCentricTeleOp implements BlueAlliance {}
}
```

## Stick inputs and the default drive command

`robot.drive.fieldCentric` takes three inputs in order. Positive values mean forward, left and counterclockwise rotation. Each input is read every loop, so you can use stick values directly or adjust them for a slow mode.

Registering the drive with [setDefault](../commands.md#default-commands) in `onInitialize()` lets the driver take control whenever the drive is free after START. If a path or turn takes over, stick control resumes when it finishes.

Here the left stick controls translation and the right stick controls rotation. The SDK reports up and left as negative, so this mapping reverses the sign of each input.

```java
@Override
protected void onInitialize() {
    setDefault(robot.drive.fieldCentric(
            () -> -gamepad1.leftStickY,     // forward
            () -> -gamepad1.leftStickX,     // left
            () -> -gamepad1.rightStickX));  // counter-clockwise
    display.show("Pose", robot::getPose);
}
```

## Heading alignment before START

The localizer needs a known direction for the robot. When the robot points away from the drivers, [resetHeading()](../reference/pedro-drive.md#resetheading) sets its estimated heading to the driver heading and leaves x and y unchanged.

You can handle a heading reset in `onInitLoop()`, which runs repeatedly between INIT and START. In this example the driver presses Options once the robot is aligned.

```java
@Override
protected void onInitLoop() {
    if (gamepad1.optionPressed()) robot.drive.resetHeading();
}
```

<details markdown="1">
<summary>Full file · FieldCentricTeleOp.java</summary>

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

</details>

## Field-centric movement on the robot

To check your heading, point the robot away from the drivers and keep it still while the localizer initializes. The displayed heading after a reset should match the direction the drivers face.

In this example, pressing Options during INIT sets **Pose** to a heading of 90° in **Red Field Drive** or −90° in **Blue Field Drive**.

In a clear area after **START**, a slight forward push on the left stick should move the robot away from the drivers. After a quarter turn with the right stick, the same forward input should still move it away from the drivers.
