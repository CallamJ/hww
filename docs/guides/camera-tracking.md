# Track a field point with a camera turret

The default command tracks a field marker with a yaw motor and a pitch servo. Holding the right bumper gives the driver manual control of yaw. Pitch stays at its last setting.

## Calculate yaw and pitch

A non-static inner class can read the enclosing robot’s pose and alliance directly. The example places the pivot at the robot’s pose origin and the marker 36 inches above it.

```java
private void aimAtMarker() {
    Pose here = getPose();
    Pose marker = getAlliance().pick(RED_MARKER, BLUE_MARKER);
    double range = here.distanceTo2D(marker);
    if (range > 0.5) {
        yaw.setTarget(-here.bearingTo(marker));
    }
    double elevation = Math.toDegrees(Math.atan2(36, range));
    pitch.setPosition(0.5 + elevation / 270.0);
}
```

- [Pose.bearingTo](../poses.md#measuring) returns the turn from the robot's current heading in degrees, positive counter-clockwise. This turret's positive yaw is clockwise, so the example negates the bearing. For counter-clockwise positive yaw, use `here.bearingTo(marker)` directly.
- `distanceTo2D` returns horizontal distance in inches. Within half an inch of the marker's field position, the example keeps the previous yaw target because the bearing changes rapidly near zero distance.
- `atan2` converts the height difference and horizontal range into an elevation angle. Here the servo is level at 0.5 and spans 270° over its full range.

## Configure the robot

Configure the motor as `yaw` and the servo as `pitch`. Configure the drivetrain motors, directions and odometry in `drive/pedroPathing/Constants.java`. HWW's supplied configuration uses `LFront`, `RFront`, `LRear`, `RRear` and a goBILDA Pinpoint named `pinpoint`. Follow [Pedro Pathing's tuning guide](https://pedropathing.com/docs/pathing/tuning) and save the results in [HWW's `Constants.java`](../tools.md#tuning-the-drive).

Replace the marker coordinates, gearing, limits, gain and servo calibration with values for your robot. Create both files in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

Set `startPose()` to the robot's measured [starting pose](../concepts/state-lifetime.md#the-robots-position). The example starts at the field center facing +x on red. To use the blue marker, change `RedAlliance` to `BlueAlliance` in the import and class declaration.

<details markdown="1">
<summary>Full file · CameraBot.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.commands.Commands;
import org.firstinspires.ftc.teamcode.core.PedroRobot;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.drive.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.SmartServo;
import org.firstinspires.ftc.teamcode.hardware.Travel;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.rev.Rev;
import org.firstinspires.ftc.teamcode.utilities.Pose;
import java.util.function.DoubleSupplier;

public class CameraBot extends PedroRobot {
    private static final Pose RED_MARKER = new Pose(-60, 60);
    private static final Pose BLUE_MARKER = new Pose(-60, -60);
    public final Turret turret;

    public CameraBot(RobotContext context) {
        super(context, Constants::create);
        turret = new Turret();
    }

    public final class Turret {
        private final SmartServo pitch = hardware().servo("pitch");
        private final PositionControl yaw = hardware().motor("yaw").positionControl()
                .unitsPerTick(Rev.coreHex().stage(20, 100).degreesPerTick())
                .controller(PID.builder().kP(0.01).build())
                .travel(Travel.wrapped(-270, 270))
                .tolerance(1)
                .build();

        private Turret() {
            yaw.resetPosition(0);
        }

        public Command autoAim() {
            return Commands.run(this::aimAtMarker).requires(yaw, pitch);
        }

        public Command manualYaw(DoubleSupplier power) {
            return yaw.manualPower(power);
        }

        private void aimAtMarker() {
            Pose here = getPose();
            Pose marker = getAlliance().pick(RED_MARKER, BLUE_MARKER);
            double range = here.distanceTo2D(marker);
            if (range > 0.5) {
                yaw.setTarget(-here.bearingTo(marker));
            }
            double elevation = Math.toDegrees(Math.atan2(36, range));
            pitch.setPosition(0.5 + elevation / 270.0);
        }
    }
}
```

</details>

<details markdown="1">
<summary>Full file · CameraDriver.java</summary>

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.RobotTeleOp;
import org.firstinspires.ftc.teamcode.utilities.Pose;

@TeleOp(name = "Manual Override")
public class CameraDriver extends RobotTeleOp<CameraBot> implements RedAlliance {
    @Override
    protected Pose startPose() {
        return new Pose(0, 0, 0);
    }

    @Override
    protected void onInitialize() {
        setDefault(robot.turret.autoAim());
    }

    @Override
    protected void onTick() {
        if (gamepad2.rightBumperPressed()) {
            schedule(robot.turret.manualYaw(() -> gamepad2.rightStickX)
                    .until(() -> !gamepad2.rightBumper));
        }
    }
}
```

</details>

> **Before INIT.** Point the camera forward. The constructor sets this position to zero degrees. If the camera can start at an unknown angle, [establish yaw from a sensor](../concepts/absolute-sensors.md) before tracking.

## Test the manual override

Select **Manual Override** and press **INIT**. Use gamepad 2 to control yaw with the right stick.

| Driver action | Scheduler behavior |
| --- | --- |
| Press START | The default command updates yaw and pitch every loop while both are free. |
| Press the right bumper | [manualPower](../reference/position-control.md#manualpower) requires the same yaw control as auto-aim. The scheduler interrupts the entire default command. Pitch remains at its last setting. |
| Release the bumper | Manual yaw ends and selects a hold. The default restarts when both requirements are free and can replace the hold with a new tracking target. |

[How manual override works](manual-override.md)
