# HWW

HWW is an opmode framework and hardware wrapper for the [FTC SDK](https://github.com/FIRST-Tech-Challenge/FtcRobotController) (11.2.0). You write a few short hooks that say what the robot should do. HWW runs the loop, reads every device once per loop, steps your commands and mechanism controls, and sends the telemetry.

## Quickstart

1. Fork this repository and open it in Android Studio Ladybug (2024.2) or later.
2. Add a class in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`:

```java
@TeleOp(name = "Example")
public class ExampleOpMode extends TeleOpCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // by robot configuration name
        claw = hardware.controlHub().servo(0);   // by hub port: the port needs no configuration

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

3. Run the **TeamCode** configuration to install the app, then choose **Example** on the Driver Station.

What that shows:

- **Hooks instead of a loop.** `onInitialize()` runs when INIT is pressed and `onTick()` runs every loop after START. You never write the loop, and hooks don't call `super`.
- **`hardware`** hands out devices by robot configuration name or by hub port.
- **`gamepad1`** knows about presses: `aPressed()` is true only on the loop the button goes down.
- **`display`** is the telemetry. It reads the lambda every loop, so you set it up once.

## Where it goes from there

A bigger robot keeps its mechanisms in one class that every opmode shares, moves them with commands, and drives paths that are written once for both alliances:

```java
public class Chip extends PedroRobot {                       // every mechanism, shared by every opmode
    public final PositionControl lift;

    public Chip(RobotContext context) {
        super(context, Constants::create);                   // driving, from your Pedro Pathing constants
        lift = hardware().motor("lift").positionControl()    // a lift that works in inches
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .tolerance(0.25)
                .build();
    }

    @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }   // how the field maps red onto blue
}
```

```java
public abstract class FarAuto extends RobotAuto<Chip> {
    static final Pose START = new Pose(-63, 12, 0), SCORING = new Pose(-24, 24, 45), PARK = new Pose(-12, 48, 90);   // red's

    @Override protected Pose startPose() { return robot.fromRed(START); }

    @Override protected Command routine() {
        return sequence(
                robot.drive.fromRed().lineTo(SCORING),       // drive there,
                robot.lift.moveTo(28),                       // raise the lift to 28 inches,
                robot.drive.fromRed().lineTo(PARK));         // and park
    }

    @Autonomous(name = "Red Far")  public static class Red extends FarAuto implements RedAlliance {}
    @Autonomous(name = "Blue Far") public static class Blue extends FarAuto implements BlueAlliance {}
}
```

[Getting started](docs/getting-started.md) builds up to this one step at a time.

## Documentation

Start here:

| Page | What it covers |
| --- | --- |
| [Getting started](docs/getting-started.md) | Setting up, a first opmode, then a robot with a lift, commands, driving and an autonomous |
| [Your team's repo](docs/team-repo.md) | Where your code goes, and how to pull in HWW updates |

Then look things up by topic:

| Page | What it covers |
| --- | --- |
| [Opmodes and the loop](docs/opmodes.md) | Base classes, hooks, what runs when, gamepads |
| [The robot class](docs/robot.md) | Sharing mechanisms between opmodes, alliances, start poses, autonomous routines |
| [Hardware](docs/hardware.md) | Getting motors, servos and sensors, and how readings work |
| [Mechanism control](docs/controls.md) | Moving a mechanism to a position or speed in its own units |
| [Commands](docs/commands.md) | Doing things in order, at the same time, or by default |
| [Driving](docs/driving.md) | Paths, turns and driver control with Pedro Pathing |
| [Poses and the field](docs/poses.md) | Positions, headings, and mapping between alliances |
| [Display](docs/display.md) | Telemetry and logging |
| [Vision](docs/vision.md) | Limelight and webcam AprilTags |
| [Between opmodes](docs/between-opmodes.md) | What carries over from one opmode to the next, and saving values |
| [Build, deploy and tune](docs/tools.md) | Installing, hot reload, live tuning |
| [Troubleshooting](docs/troubleshooting.md) | Error messages and common surprises |

Most HWW classes also have a Javadoc with the rules and an example: hover over a name in Android Studio.

## Build

Use Android Studio Ladybug (2024.2) or later. The shared run configurations are **TeamCode**, which installs the full app, and **Deploy Sloth**, which hot-reloads your changes after the first install. From the command line, run `./gradlew :TeamCode:assembleDebug`.
