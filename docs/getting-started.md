# Write your first teleop

Start with a new Java class in the `org.firstinspires.ftc.teamcode.core.implementations` package of your [HWW project](team-repo.md).

Next, extend [TeleOpCore](reference/tele-op-core.md). Here’s an example with a class named `FirstTeleOp`.

```java
@TeleOp(name = "First TeleOp")
public class FirstTeleOp extends TeleOpCore {
}
```

The `@TeleOp` annotation registers the opmode with the FTC SDK.

## Lifecycle hooks

You can override [lifecycle hooks](opmodes.md) in your teleop class to choose when HWW runs your code.

- **`onInitialize()`** runs once at **INIT**. This is where you can set up hardware and register telemetry.
- **`onTick()`** runs every loop after **START**. This is where you can respond to gamepad input.

```java
@TeleOp(name = "First TeleOp")
public class FirstTeleOp extends TeleOpCore {
    @Override
    protected void onInitialize() {
    }

    @Override
    protected void onTick() {
    }
}
```

## Hardware shared between hooks

When you set up a device in `onInitialize()` and control it in `onTick()`, both methods need access to it. You can declare a field for each device inside your class, above the hooks.

For example, an intake motor and a claw servo would use these fields.

```java
private SmartMotor intake;
private SmartServo claw;
```

## Hardware setup at INIT

HWW makes `hardware` available at INIT. Inside `onInitialize()`, you can look up each device by its configuration name or by [hub and port](hardware.md#hubs-and-ports).

You can also register a live reading with [display.show](reference/display.md#show). HWW reads the value each loop.

Here the intake uses the configuration name `intake`, the claw uses Control Hub servo port 0, and the Driver Station displays the intake’s encoder position.

```java
@Override
protected void onInitialize() {
    intake = hardware.motor("intake");       // the name in the robot configuration
    claw = hardware.controlHub().servo(0);   // Control Hub servo port 0

    display.show("Intake position", intake::getPosition, "ticks");
}
```

## Gamepad input after START

In `onTick()`, you can read an input continuously or respond once when a button is pressed.

For example, the right trigger can set motor power every loop. Its value ranges from 0 to 1, so releasing it stops the intake. The claw holds its position between [button presses](guides/gamepads.md), so it only needs a new position when A or B goes down.

```java
@Override
protected void onTick() {
    intake.setPower(gamepad1.rightTrigger);
    if (gamepad1.aPressed()) claw.setPosition(1);
    if (gamepad1.bPressed()) claw.setPosition(0);
}
```

<details markdown="1">
<summary>Full file · FirstTeleOp.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.SmartMotor;
import org.firstinspires.ftc.teamcode.hardware.SmartServo;

@TeleOp(name = "First TeleOp")
public class FirstTeleOp extends TeleOpCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // the name in the robot configuration
        claw = hardware.controlHub().servo(0);   // Control Hub servo port 0

        display.show("Intake position", intake::getPosition, "ticks");
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.rightTrigger);
        if (gamepad1.aPressed()) claw.setPosition(1);
        if (gamepad1.bPressed()) claw.setPosition(0);
    }
}
```

</details>
