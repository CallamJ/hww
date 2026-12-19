# Use velocity control

The same motor power can produce different speeds as the load changes. With [VelocityControl](../reference/velocity-control.md), you set the speed you want in units such as RPM. Each loop, HWW compares the measured speed with the commanded speed and adjusts motor power to correct the difference.

Call `velocityControl()` on your motor. If several motors drive the same mechanism together, you can call it on a [motor group](../guides/multiple-motors.md) instead.

```java
VelocityControl.Builder builder = hardware.motor("shooter").velocityControl();
```

This gives you a [builder](../reference/velocity-control-builder.md) for that motor. The example uses a flywheel driven by a motor named `shooter`. You can keep the following calls together wherever you set up the motor, such as a mechanism constructor or your teleop’s `onInitialize()`.

## Choosing speed units

By default, the motor’s encoder reports speed in ticks per second. To work in RPM, `unitsPerTick` needs the conversion from ticks per second to revolutions per minute.

If the encoder and output shaft turn at different speeds, [include the gear ratio](../concepts/units.md#add-the-reduction) in the conversion.

For example, a direct-drive flywheel with 28 ticks per revolution turns at 60 RPM when the encoder reads 28 ticks per second.

```java
builder.unitsPerTick(Gearing.encoder(28).rpmPerTick());
```

## Choosing a controller

Next, `controller()` sets how the control calculates motor power. A controller is required. For a flywheel, [VelocityPID](../concepts/controllers.md#velocity-pid) can estimate the power needed to maintain a speed and correct for changes in load.

```java
builder.controller(VelocityPID.builder()
        .kP(0.0005).kV(0.00016).kS(0.03).build());
```

This `build()` creates the PID controller. The example uses three gains that need tuning for your mechanism.

- **`kV`** estimates the power needed to maintain the requested speed.
- **`kS`** adds power to overcome friction.
- **`kP`** corrects the difference between the commanded and measured speeds.

## Speed tolerance

The other required setting is `tolerance`. It determines how close to the target counts as up to speed. For this flywheel, `isBusy()` becomes false within 100 RPM of the target.

```java
builder.tolerance(100);
```

A motor's speed reading moves in steps of 20 ticks per second. With this 28-tick encoder, one step is about 43 RPM. `build()` rejects a tolerance below half a step, because a target can be that far from the nearest reading. Once the control is built, [getResolution](../reference/velocity-control.md#getresolution) returns the [step](../concepts/units.md#resolution) for your own mechanism.

## Optional acceleration and voltage settings

You can limit how quickly the commanded speed changes with `maxAcceleration`. The **target** is the speed you request. The **setpoint** is the speed the controller tries to maintain on the current loop. At 3000 RPM per second, the setpoint takes one second to reach 3000 RPM from rest.

```java
builder.maxAcceleration(3000);
```

For [battery compensation](../concepts/readings.md#battery-compensation), `referenceVoltage` scales motor power as the battery voltage changes. This example uses 12.5 V as its tuning reference.

```java
builder.referenceVoltage(12.5);
```

## Building the control

Finally, `builder.build()` returns the `VelocityControl`. HWW now updates it each loop. A motor can have only one control, so build it once and reuse it for each target.

```java
flywheel = builder.build();
```

Here `flywheel` is a `VelocityControl` field in the teleop.

## Changing the speed

[spinUpTo](../reference/velocity-control.md#spinupto) creates a command that sets the target and finishes when the measured speed is within the configured tolerance. The control maintains that target after the command finishes. Scheduling `spinDown()` sets the target back to zero.

For example, you can schedule these commands from `onTick()` to start and stop a flywheel with A and B.

```java
@Override
protected void onTick() {
    if (gamepad2.aPressed()) schedule(flywheel.spinUpTo(3000));
    if (gamepad2.bPressed()) schedule(flywheel.spinDown());
}
```

Both commands [require the flywheel](../guides/command-conflicts.md). If the driver presses B while the wheel is still accelerating, the scheduler interrupts `spinUpTo` and starts `spinDown`.

## Speed readings

The **measured speed** can lag behind the setpoint during acceleration. You can compare all three speeds by registering these readings at the end of `onInitialize()`.

```java
display.show("Target", flywheel::getTarget, "RPM");
display.show("Setpoint", flywheel::getCommandedVelocity, "RPM");
display.show("Measured", flywheel::getVelocity, "RPM");
```

<details markdown="1">
<summary>Full file · VelocityTeleOp.java</summary>

```java
package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import dev.cjomaa.hww.core.TeleOpCore;
import dev.cjomaa.hww.hardware.Gearing;
import dev.cjomaa.hww.hardware.VelocityControl;
import dev.cjomaa.hww.hardware.controllers.VelocityPID;

@TeleOp(name = "Velocity Control")
public class VelocityTeleOp extends TeleOpCore {
    private VelocityControl flywheel;

    @Override
    protected void onInitialize() {
        VelocityControl.Builder builder = hardware.motor("shooter").velocityControl();
        builder.unitsPerTick(Gearing.encoder(28).rpmPerTick());
        builder.controller(VelocityPID.builder()
                .kP(0.0005).kV(0.00016).kS(0.03).build());
        builder.tolerance(100);
        builder.maxAcceleration(3000);
        builder.referenceVoltage(12.5);
        flywheel = builder.build();

        display.show("Target", flywheel::getTarget, "RPM");
        display.show("Setpoint", flywheel::getCommandedVelocity, "RPM");
        display.show("Measured", flywheel::getVelocity, "RPM");
    }

    @Override
    protected void onTick() {
        if (gamepad2.aPressed()) schedule(flywheel.spinUpTo(3000));
        if (gamepad2.bPressed()) schedule(flywheel.spinDown());
    }
}
```

</details>

The **Velocity Control** example uses a motor named `shooter` with a connected encoder. Starting from rest, a press of A on gamepad 2 after **START** produces these readings.

| Reading | Expected result |
| --- | --- |
| **Target** | Changes to 3000 RPM immediately. |
| **Setpoint** | Reaches about 1500 RPM after half a second and 3000 RPM after one second. |
| **Measured** | Shows the encoder speed. It can lag behind the setpoint. |

Pressing B sets **Target** to zero while **Setpoint** decreases gradually.
