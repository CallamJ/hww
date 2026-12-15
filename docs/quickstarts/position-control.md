# Use position control

Build a [PositionControl](../reference/position-control.md) once at INIT. Call `setTarget` on a button press to move to a preset. HWW reads the encoder and adjusts motor power every loop to hold that position.

## Set up the motor

Configure one motor named `lift` and connect its encoder. This example measures a lift in inches using a 312 RPM goBILDA Yellow Jacket and a spool 1.5 inches in diameter. It assumes 30 inches of travel. Adjust the gearing, limits, presets and gain for your mechanism. Positive power must move the mechanism toward increasing positions.

## Create PositionTeleOp.java

Save the file in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.Travel;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda;

@TeleOp(name = "Position Control")
public class PositionTeleOp extends TeleOpCore {
    private PositionControl lift;

    @Override
    protected void onInitialize() {
        lift = hardware.motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .travel(Travel.clamped(0, 30))
                .tolerance(0.25)
                .build();
        lift.resetPosition(0);

        display.show("Position", lift::getPosition, "in");
        display.show("Target", lift::getTarget, "in");
        display.show("Busy", lift::isBusy);
    }

    @Override
    protected void onTick() {
        if (gamepad1.dpadUpPressed()) lift.setTarget(28);
        if (gamepad1.dpadDownPressed()) lift.setTarget(0);
    }
}
```

## Select a target

1. Start with the lift fully lowered. Select **Position Control** and press **INIT**. [resetPosition(0)](../reference/position-control.md#resetposition) defines the current position as zero for this run. The Driver Station shows a dash for **Target** until the first request.
2. Press **START**, then D-pad up on gamepad 1. [setTarget(28)](../reference/position-control.md#settarget) selects 28 inches and returns immediately. Release the button. The target stays at 28.
3. Watch **Busy**. It becomes false when the measured position is within 0.25 inches of the target. The control continues to hold the target.
4. Press D-pad down to return to zero. A new target takes effect even if the previous move is still in progress.

## Adapt the control

- For a rotary mechanism, use [degreesPerTick()](../concepts/units.md) and specify the limits, presets and tolerance in degrees. Retune the gain for the new units.
- `Travel.clamped(0, 30)` limits the target. Leave room for the mechanism to decelerate.
- If the starting position varies, [home with a limit switch](../guides/homing.md) or set up an [absolute sensor](../concepts/absolute-sensors.md) to establish a known position.
- To move with a stick and hold the position on release, use [manual power and holding](../controls.md#manual-power-and-holding).
- To wait for arrival in a [command sequence](../guides/compose-commands.md), use [moveTo](../reference/position-control.md#moveto). Calling `setTarget` directly leaves any scheduled command running.
