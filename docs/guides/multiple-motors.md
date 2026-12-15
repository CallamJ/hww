# Drive one mechanism with several motors

Use [MotorGroup](../reference/motor-group.md) for mechanically linked motors. Every member receives the same power. Independent lift towers can drift apart under a shared power command and require separate feedback.

In `onInitialize()`, create the group and reverse the opposing motor. Build one control with `liftMotors.positionControl()` or `liftMotors.velocityControl()`.

```java
MotorGroup liftMotors = hardware.motors("liftLeft", "liftRight");
liftMotors.getMotors().get(1).setDirection(Direction.REVERSE);
```

## Choose the encoder

Set each motor's direction so positive power produces the same mechanism motion. The first motor supplies the encoder measurement by default. To average the readings, build the control with `liftMotors.averaged().positionControl()`. The returned group uses the average. Verify that the encoders use the same scale, zero and direction first.

## Select the devices

| Connection | Factory |
| --- | --- |
| Configured motors | `hardware.motors("liftLeft", "liftRight")` |
| Ports on one hub | `hub.motors(0, 1)` |
| Motors on different hubs | `MotorGroup.of(left, right)` |
| Continuous rotation servos | `hardware.crServos(...)`, `hub.crServos(...)` or [CRServoGroup.of](../reference/cr-servo-group.md#of) |

A group supports software position and velocity control. A servo group requires a measurement supplier. Building a control claims every member together. If a member already has a control, construction fails without claiming the remaining devices.

## Example with two motors

Configure `liftLeft` and `liftRight` as motors on a common shaft. The sample uses two opposing 435 RPM Yellow Jackets and a 1.5-inch spool. Adjust the directions, gearing, gains, gravity feedforward and presets for your mechanism.

Create `MotorGroupTeleOp.java` in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

<details markdown="1">
<summary>Full file · MotorGroupTeleOp.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.MotorGroup;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.controllers.Feedforward;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda;
import org.firstinspires.ftc.teamcode.utilities.Direction;

@TeleOp(name = "Motor Group")
public class MotorGroupTeleOp extends TeleOpCore {
    private PositionControl lift;

    @Override
    protected void onInitialize() {
        MotorGroup liftMotors = hardware.motors("liftLeft", "liftRight");
        liftMotors.getMotors().get(1).setDirection(Direction.REVERSE);
        lift = liftMotors.positionControl()
                .unitsPerTick(GoBilda.yellowJacket(435)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.15)
                        .feedforward(Feedforward.constant(0.12)).build())
                .tolerance(0.5)
                .build();
        lift.resetPosition(0);
        display.show("Height", lift::getPosition, "in");
    }

    @Override
    protected void onTick() {
        if (gamepad1.dpadUpPressed()) lift.setTarget(12);
        if (gamepad1.dpadDownPressed()) lift.setTarget(0);
    }
}
```

</details>

Start with the lift lowered. Select **Motor Group** and press **INIT** to set zero. After **START**, use D-pad up on gamepad 1 to move to 12 inches and D-pad down to return to zero.
