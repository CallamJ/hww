# Use the REV hub control loops

A REV hub can maintain position or velocity on a single motor between opmode updates. Targets and tolerance use the configured mechanism units. Gains use the hub's native units.

## Position

Declare `lift` as a `HubPositionControl` field. In `onInitialize()`, build the control at a known zero. Use `lift.setTarget(12)` to select 12 inches.

```java
lift = hardware.motor("lift").hubPositionControl()
        .unitsPerTick(GoBilda.yellowJacket(312)
                .spool(38, DistanceUnit.MM).inchesPerTick())
        .tolerance(0.25)
        .maxPower(0.8)
        .build();
lift.resetPosition(0);
```

## Velocity

Declare `intake` as a `HubVelocityControl` field and use a separate motor. Call `schedule(intake.spinUpTo(100))` to select 100 RPM.

```java
intake = hardware.motor("intake").hubVelocityControl()
        .unitsPerTick(Rev.coreHex().rpmPerTick())
        .tolerance(10)
        .build();
```

## Run both controls

Configure two motors named `lift` and `intake` and connect both encoders. The lift uses a 312 RPM Yellow Jacket with a 38 mm spool. The intake uses a REV Core Hex. Adjust the gearing, power, heights and speed for your hardware.

Create `HubControlTeleOp.java` in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

<details markdown="1">
<summary>Full file · HubControlTeleOp.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.HubPositionControl;
import org.firstinspires.ftc.teamcode.hardware.HubVelocityControl;
import org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda;
import org.firstinspires.ftc.teamcode.hardware.rev.Rev;

@TeleOp(name = "Hub Control")
public class HubControlTeleOp extends TeleOpCore {
    private HubPositionControl lift;
    private HubVelocityControl intake;

    @Override
    protected void onInitialize() {
        lift = hardware.motor("lift").hubPositionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(38, DistanceUnit.MM).inchesPerTick())
                .tolerance(0.25)
                .maxPower(0.8)
                .build();
        lift.resetPosition(0);

        intake = hardware.motor("intake").hubVelocityControl()
                .unitsPerTick(Rev.coreHex().rpmPerTick())
                .tolerance(10)
                .build();
    }

    @Override
    protected void onTick() {
        if (gamepad1.dpadUpPressed()) lift.setTarget(12);
        if (gamepad1.dpadDownPressed()) lift.setTarget(0);
        if (gamepad1.aPressed()) schedule(intake.spinUpTo(100));
        if (gamepad1.bPressed()) schedule(intake.spinDown());
    }
}
```

</details>

Start with the lift lowered. Select **Hub Control** and press **INIT** to set zero. After **START**, D-pad up and down on gamepad 1 select 12 inches and zero. A starts the intake at 100 RPM and B stops it. Setting a target during INIT can move a mechanism before START.

## Choose a loop

| Feature | [Software control](../controls.md) | Hub control |
| --- | --- | --- |
| Feedback calculation | Once per HWW loop | On the REV hub |
| Position | `positionControl()` | [hubPositionControl()](../reference/hub-position-control-builder.md) uses `RUN_TO_POSITION` |
| Velocity | `velocityControl()` | [hubVelocityControl()](../reference/hub-velocity-control-builder.md) uses `RUN_USING_ENCODER` |
| Profiles, battery compensation, custom feedforward | Supported | Only the hub velocity loop's own `kF` term |
| External sensors, wrapping, multiple motors | Supported | Single motor and its own encoder |
| Maximum velocity target | No hub target encoding limit | ±32,767 ticks/s after unit conversion |

## Set tolerance and gains

Both builders require a tolerance. HWW checks arrival from the current reading. The position control also sends the converted tolerance to the hub. The default gains come from the configured SDK motor type. Use the builder's gain methods to override them. HWW sends only changes to the hub.

[HubPositionControl](../reference/hub-position-control.md) supports presets, direct manual power and holding. `maxPower` limits both manual and automatic output. [HubVelocityControl](../reference/hub-velocity-control.md) rejects speeds outside the hub's target range. Use [VelocityControl](../reference/velocity-control.md) for a higher tick rate.
