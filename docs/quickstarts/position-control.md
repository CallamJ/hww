# Use position control

With [PositionControl](../reference/position-control.md), you can request the same position from different starting points. You set a target in units such as inches or degrees. Each loop, HWW compares the measured position with the target and adjusts motor power, so your code doesn’t have to choose a direction or time the move.

Call `positionControl()` on your motor. If several motors drive the same mechanism together, you can call it on a [motor group](../guides/multiple-motors.md) instead.

```java
PositionControl.Builder builder = hardware.motor("lift").positionControl();
```

This gives you a [builder](../reference/position-control-builder.md) for that motor. The example uses a motor named `lift` and its encoder. You can keep the following calls together wherever you set up the motor, such as a mechanism constructor or your teleop’s `onInitialize()`.

## Choosing position units

By default, positions are in encoder ticks. To work in inches or degrees, `unitsPerTick` specifies how far the mechanism moves per tick.

For example, a 1.5-inch spool moves about 4.71 inches of cable per turn. HWW’s [gearing helpers](../concepts/units.md) divide that distance by the encoder ticks per turn of the output shaft. Here’s the conversion for a 312 RPM Yellow Jacket driving that spool.

```java
builder.unitsPerTick(GoBilda.yellowJacket(312)
        .spool(1.5, DistanceUnit.INCH).inchesPerTick());
```

## Choosing a controller

Next, `controller()` sets how the control calculates motor power from the target and measured position. A controller is required. A simple option is a [proportional controller](../concepts/controllers.md#position-pid), where the correction gets smaller as the mechanism approaches the target.

```java
builder.controller(PID.builder().kP(0.12).build());
```

This `build()` creates the PID controller. With the example gain, a 2-inch error produces `0.12 × 2 = 0.24` power. The gain depends on your mechanism.

## Arrival tolerance and travel limits

The other required setting is `tolerance`. It determines how close to the target counts as arrived. For this lift, `isBusy()` becomes false within a quarter inch of the target. The control continues correcting any remaining error.

The position reading moves one encoder tick at a time, about 0.009 inches for this lift. [getResolution](../reference/position-control.md#getresolution) returns that [step](../concepts/units.md#resolution), and `build()` rejects a tolerance below half of it.

```java
builder.tolerance(0.25);
```

If your mechanism has a limited range, you can also restrict the targets it accepts. This lift has 30 inches of travel.

```java
builder.travel(Travel.clamped(0, 30));
```

For a rotating mechanism, [angle wrapping](../concepts/travel.md) lets the control choose between equivalent angles. To limit speed and acceleration during a move, you can add a [motion profile](../concepts/motion-profiles.md).

## Building the control

Finally, `builder.build()` returns the `PositionControl`. HWW now updates it each loop. A motor can have only one control, so build it once and reuse it for each target.

```java
lift = builder.build();
```

Here `lift` is a `PositionControl` field in the teleop. If the mechanism starts at a known position, you can use `resetPosition` to assign that position to the current encoder reading. **This example assumes the lift is fully lowered at INIT.**

```java
lift.resetPosition(0);
```

## Changing the target

[setTarget](../reference/position-control.md#settarget) stores a position and returns immediately. HWW keeps adjusting the motor after the button is released, so the teleop only needs to set the target once per press.

For example, you can map two heights to the D-pad in `onTick()`.

```java
@Override
protected void onTick() {
    if (gamepad1.dpadUpPressed()) lift.setTarget(28);
    if (gamepad1.dpadDownPressed()) lift.setTarget(0);
}
```

## Position and target readings

Positive power must increase the measured position. For the motor named `lift` in this example, positive power raises the lift. You can compare the position and target by registering these readings at the end of `onInitialize()`.

```java
display.show("Position", lift::getPosition, "in");
display.show("Target", lift::getTarget, "in");
display.show("Busy", lift::isBusy);
```

<details markdown="1">
<summary>Full file · PositionTeleOp.java</summary>

```java
package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import dev.cjomaa.hww.core.TeleOpCore;
import dev.cjomaa.hww.hardware.PositionControl;
import dev.cjomaa.hww.hardware.Travel;
import dev.cjomaa.hww.hardware.controllers.PID;
import dev.cjomaa.hww.hardware.gobilda.GoBilda;

@TeleOp(name = "Position Control")
public class PositionTeleOp extends TeleOpCore {
    private PositionControl lift;

    @Override
    protected void onInitialize() {
        PositionControl.Builder builder = hardware.motor("lift").positionControl();
        builder.unitsPerTick(GoBilda.yellowJacket(312)
                .spool(1.5, DistanceUnit.INCH).inchesPerTick());
        builder.controller(PID.builder().kP(0.12).build());
        builder.tolerance(0.25);
        builder.travel(Travel.clamped(0, 30));
        lift = builder.build();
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

</details>

With the lift fully lowered at **INIT**, **Position** reads zero and **Target** shows a dash until the first request.

After **START**, tapping D-pad up on gamepad 1 changes **Target** to 28. **Position** increases as the lift rises. **Busy** becomes false within 0.25 inches of the target. D-pad down returns the lift to zero.

If the starting height varies, a [homing switch](../guides/homing.md) or an [absolute sensor](../concepts/absolute-sensors.md) can provide a known reference.
