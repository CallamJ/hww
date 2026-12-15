# HWW

HWW is an opmode framework and hardware wrapper for the [FTC SDK](https://github.com/FIRST-Tech-Challenge/FtcRobotController) (11.2.0). HWW manages the opmode loop, sensor caches, command scheduling, mechanism controls and telemetry. Robot code runs in lifecycle hooks.

## Quickstart for a teleop

1. Fork this repository and open it in Android Studio Ladybug (2024.2) or later.
2. Configure a motor named `intake` and connect a positional servo to Control Hub port 0. Adjust its endpoints for your mechanism.
3. Create `ExampleOpMode.java` in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`.

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.SmartMotor;
import org.firstinspires.ftc.teamcode.hardware.SmartServo;

@TeleOp(name = "Example")
public class ExampleOpMode extends TeleOpCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");
        claw = hardware.controlHub().servo(0);

        display.show("Intake position", intake::getPosition);
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.rightTrigger);
        if (gamepad1.aPressed()) claw.setPosition(1);
        if (gamepad1.bPressed()) claw.setPosition(0);
    }
}
```

Run the **TeamCode** configuration to install the app, then choose **Example** on the Driver Station.

- `onInitialize()` runs once at INIT. `onTick()` runs every loop after START.
- `hardware.motor("intake")` returns the motor configured as `intake`. `hardware.controlHub().servo(0)` returns the servo on Control Hub port 0.
- `gamepad1.aPressed()` is true only on the loop in which the button transitions from released to pressed.
- `display.show` registers a value for the Driver Station. HWW reads it every loop.

## Shared robot and autonomous routine

Create both files in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`. This example uses a Pedro drivetrain and a motor named `lift` with an encoder. [Tune the drivebase](https://pedropathing.com/docs/pathing/tuning) in [HWW's `Constants.java`](docs/tools.md#tuning-the-drive). Adjust the gearing, gain, target height, field symmetry and poses for your robot.

### Chip.java

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.core.PedroRobot;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.drive.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.gobilda.GoBilda;
import org.firstinspires.ftc.teamcode.utilities.FieldSymmetry;

public class Chip extends PedroRobot {
    public final PositionControl lift;

    public Chip(RobotContext context) {
        super(context, Constants::create);
        lift = hardware().motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .tolerance(0.25)
                .build();
        lift.resetPosition(0);
    }

    @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }
}
```

### FarAuto.java

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.BlueAlliance;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.RobotAuto;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import static org.firstinspires.ftc.teamcode.commands.Commands.sequence;

public abstract class FarAuto extends RobotAuto<Chip> {
    static final Pose START = new Pose(-63, 12, 0);
    static final Pose SCORING = new Pose(-24, 24, 45);
    static final Pose PARK = new Pose(-12, 48, 90);

    @Override protected Pose startPose() { return robot.fromRed(START); }

    @Override protected Command routine() {
        return sequence(
                robot.drive.fromRed().lineTo(SCORING),
                robot.lift.moveTo(28),
                robot.drive.fromRed().lineTo(PARK));
    }

    @Autonomous(name = "Red Far")  public static class Red extends FarAuto implements RedAlliance {}
    @Autonomous(name = "Blue Far") public static class Blue extends FarAuto implements BlueAlliance {}
}
```

Select **Red Far** or **Blue Far**. Start at the alliance's mapped starting pose with the lift fully lowered. INIT defines zero inches. At START, the robot drives to the scoring point, raises the lift to 28 inches and drives to the parking position.

## Documentation

[Browse the documentation site](https://callamj.github.io/hww/) or [download the offline docs (ZIP)](https://callamj.github.io/hww/hww-docs.zip) for upstream HWW. Extract the ZIP and open `index.html` to browse and search offline.

The [local documentation](docs/README.md) matches this checkout, including in a team fork.

| Find | Pages |
| --- | --- |
| First opmode and setup | [Quickstarts](docs/README.md#quickstarts) · [First teleop](docs/getting-started.md) · [Team repository](docs/team-repo.md) · [Build, deploy and tune](docs/tools.md) |
| Java APIs | [Class index](docs/reference/README.md) · [Method index](docs/reference/methods.md) |
| Control examples | [Position control](docs/quickstarts/position-control.md) · [Velocity control](docs/quickstarts/velocity-control.md) · [Homing](docs/guides/homing.md) · [Manual override](docs/guides/manual-override.md) · [Multiple motors](docs/guides/multiple-motors.md) |
| Robot examples | [Shared robot](docs/quickstarts/robot.md) · [Field-centric driving](docs/quickstarts/driving.md) · [Autonomous paths](docs/quickstarts/autonomous.md) |
| Opmodes | [Lifecycle](docs/opmodes.md) · [Robot class](docs/robot.md) · [Gamepads](docs/guides/gamepads.md) · [Display](docs/display.md) |
| Commands | [Scheduling and conflicts](docs/commands.md) · [Sequences and parallel actions](docs/guides/compose-commands.md) |
| Devices and controls | [Hardware](docs/hardware.md) · [Encoder zeros](docs/concepts/encoder-zeros.md) · [Absolute sensors](docs/concepts/absolute-sensors.md) · [Hub controls](docs/guides/hub-controls.md) |
| Mechanism setup | [Position control](docs/controls.md) · [Gearing](docs/concepts/units.md) · [Controllers](docs/concepts/controllers.md) · [Motion profiles](docs/concepts/motion-profiles.md) |
| Drive and vision | [Driver control](docs/guides/driver-control.md) · [Paths](docs/driving.md) · [Poses](docs/poses.md) · [Limelight](docs/vision.md) · [Webcams](docs/guides/webcam.md) |
| State between runs | [Auto to teleop](docs/between-opmodes.md) · [Persistent settings](docs/guides/persistent-storage.md) |
| Errors and symptoms | [Troubleshooting](docs/troubleshooting.md) |

To preview the site locally, run `python -m pip install -r requirements-docs.txt` in a Python 3.11+ virtual environment, then `zensical serve` from the repository root. Run `zensical build --clean --strict` to check the documentation. To package the docs from this checkout, run `python scripts/build_offline_docs.py`. It creates `site/hww-docs.zip`. The robot build has no Python dependency.

## Build

Use Android Studio Ladybug (2024.2) or later. The shared run configurations are **TeamCode**, which installs the full app, and **Deploy Sloth**, which hot-reloads your changes after the first install. From the command line, run `./gradlew :TeamCode:assembleDebug`.
