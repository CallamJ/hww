# Use velocity control

Use a [VelocityControl](../reference/velocity-control.md) to maintain motor speed in RPM. This teleop ramps to a preset speed on A and slows to a stop on B.

## Set up the motor

Configure one motor named `shooter` and connect its encoder. This example uses a direct-drive flywheel with 28 encoder ticks per revolution. Adjust the [gearing](../concepts/units.md), gains, ramp rate and target speed for your hardware.

## Create VelocityTeleOp.java

Save the file in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.Gearing;
import org.firstinspires.ftc.teamcode.hardware.VelocityControl;
import org.firstinspires.ftc.teamcode.hardware.controllers.VelocityPID;

@TeleOp(name = "Velocity Control")
public class VelocityTeleOp extends TeleOpCore {
    private VelocityControl flywheel;

    @Override
    protected void onInitialize() {
        flywheel = hardware.motor("shooter").velocityControl()
                .unitsPerTick(Gearing.encoder(28).rpmPerTick())
                .controller(VelocityPID.builder().kP(0.0005).kV(0.00016).kS(0.03).build())
                .maxAcceleration(3000)
                .referenceVoltage(12.5)
                .tolerance(100)
                .build();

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

## Start and stop

1. Select **Velocity Control** and press **INIT**. The display shows the encoder speed. The Driver Station shows a dash for **Target** and **Setpoint** until the first request.
2. Press **START**, then A on gamepad 2. **Target** changes to 3000 RPM. **Setpoint** ramps toward that speed. Compare **Measured** with **Setpoint** to check how closely the motor follows the ramp.
3. Press B to ramp back to zero. This also works while the motor is accelerating.

[spinUpTo](../reference/velocity-control.md#spinupto) and [spinDown](../reference/velocity-control.md#spindown) return commands that require the control. Cancellation leaves the selected speed in effect. `stop()` sets the target to zero under control. `disable()` cuts power immediately and retains the previous target for `enable()`.

For direct control without commands, call `flywheel.setTarget(3000)` to start and `flywheel.stop()` to slow down. A direct target change leaves any scheduled command running.

## Adjust the speed control

- `rpmPerTick()` converts ticks per second to RPM.
- At 3000 RPM the sample gains contribute `0.00016 × 3000 + 0.03 = 0.51` power before feedback and voltage compensation. Tune these gains on your own mechanism.
- `maxAcceleration(3000)` limits setpoint changes to 3000 RPM per second.
- `referenceVoltage(12.5)` scales output for the voltage used during tuning.
- `tolerance(100)` defines arrival within 100 RPM of the final requested speed.

Hubs report speed in increments of 20 ticks/s. With a 28-tick encoder that corresponds to about 43 RPM. A narrow tolerance can fall between two possible readings and prevent completion.

For the hub's built-in velocity loop, see [Hub controls](../guides/hub-controls.md).
