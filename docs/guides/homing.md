# Home a mechanism with a limit switch

Use a switch at a known position to set the zero of a relative [PositionControl](../reference/position-control.md). This teleop disables presets until the switch closes. The driver controls motion during homing.

At the start of `onTick()`, check the switch before applying manual power. Keep `homed` as a boolean field. The early return prevents preset moves until calibration finishes.

```java
if (!homed) {
    if (bottom.isPressed()) {
        lift.resetPosition(0);
        homed = true;
    } else {
        lift.setManualPower(gamepad2.leftBumper ? -0.12 : 0);
    }
    return;
}
```

> **If the switch stays open,** release the bumper and check the sensor. This example has no timeout. Zero power does not hold a lift against gravity.

The initial encoder count has no known relationship to the lower stop. A lower travel limit of zero could block downward manual power before homing. This example uses the default free travel and restricts the available presets in code.

## Configure the hardware

Configure a motor named `lift` and a touch sensor named `bottom`. This example uses a 312 RPM Yellow Jacket and a 1.5-inch spool. Positive power must raise the lift and increase its measured position. Check the switch reading and motor direction. Choose power, gains and heights for your mechanism.

Save the file in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

<details markdown="1">
<summary>Full file · HomeExample.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.SmartTouchSensor;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda;

@TeleOp(name = "Limit Switch Homing")
public class HomeExample extends TeleOpCore {
    private PositionControl lift;
    private SmartTouchSensor bottom;
    private boolean homed;

    @Override
    protected void onInitialize() {
        bottom = hardware.touchSensor("bottom");
        lift = hardware.motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .tolerance(0.25)
                .build();

        display.show("Lower switch", bottom::isPressed);
        display.show("Homed", () -> homed);
        display.show("Height", lift::getPosition, "in").whenever(() -> homed);
    }

    @Override
    protected void onTick() {
        if (!homed) {
            if (bottom.isPressed()) {
                lift.resetPosition(0);
                homed = true;
            } else {
                lift.setManualPower(gamepad2.leftBumper ? -0.12 : 0);
            }
            return;
        }

        if (gamepad2.dpadUpPressed()) lift.setTarget(12);
        if (gamepad2.dpadDownPressed()) lift.setTarget(0);
    }
}
```

</details>

## Establish zero

1. Select **Limit Switch Homing**. At INIT, confirm the switch state on the Driver Station. The lift receives no target or manual power during INIT.
2. After START, hold the left bumper on gamepad 2 to lower the lift. Release it to apply zero power. Zero power does not hold the lift against gravity.
3. On the first pressed reading, [resetPosition(0)](../reference/position-control.md#resetposition) assigns zero once. If manual power was active, the control switches to a hold. If the switch was already pressed at START, the idle control remains idle.
4. After homing, D-pad up selects 12 inches and D-pad down selects zero. The switch is only a calibration input in this example. It does not cut power on subsequent moves.
