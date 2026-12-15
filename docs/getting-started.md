# Write your first teleop

Use a [TeleOpCore](reference/tele-op-core.md) opmode to control a motor with the right trigger and a positional servo with A and B. The Driver Station displays the motor encoder count each loop.

## Set up

1. [Fork and clone HWW](team-repo.md). Open the project in Android Studio Ladybug (2024.2) or later and let Gradle finish syncing.
2. In the Driver Station configuration, name the intake motor `intake`. This example uses a positional servo on Control Hub port 0. Adjust the port, positions and power to suit your robot before running the example.
3. In `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`, create `FirstTeleOp.java`.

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

## Run the opmode

1. Connect to the Control Hub. Select **TeamCode** in Android Studio and press **Run** to install the app.
2. Choose **First TeleOp** on the Driver Station and press **INIT**. HWW calls `onInitialize()` once. The display shows the intake encoder count. If lookup fails, the error lists configured names.
3. Press **START**. HWW calls `onTick()` once per active loop. Squeeze the right trigger to increase power and release it to set power to zero. Press A or B to select a claw position.
4. Press **STOP** to end the run.

## How the inputs work

[TeleOpCore](reference/tele-op-core.md) supplies `hardware`, `display` and both gamepads. The [motor](reference/smart-motor.md) uses a configuration name. The servo uses a [hub port](hardware.md#hubs-and-ports), which also works on unconfigured ports.

`gamepad1.aPressed()` is true for one loop per press. `gamepad1.a` stays true while the button is held. [Display.show](reference/display.md#show) registers a supplier once and reads it each loop.
