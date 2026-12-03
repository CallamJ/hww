# HWW

A hardware wrapper for the [FTC SDK](https://github.com/FIRST-Tech-Challenge/FtcRobotController) (11.2.0).

## Usage

Extend `TeleOpCore` for a teleop (or `OpModeCore` for anything without gamepads). It creates `hardware` and `display`, refreshes the caches every loop and closes everything when the OpMode ends.

```java
@TeleOp(name = "Example")
public class ExampleOpMode extends TeleOpCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // by config name
        claw = hardware.controlHub().servo(0);   // by hub port, no config needed

        display.show("Intake position", intake::getCurrentPosition);
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.rightTrigger);
        if (gamepad1.aPressed()) claw.setPosition(1);
        if (gamepad1.bPressed()) claw.setPosition(0);
    }
}
```

`onInitialize` runs on init, `onInitLoop` every loop until start (nothing moves yet), `onRun` once on start and `onTick` every loop. In a teleop, `gamepad1` and `gamepad2` are `SmartGamepad`s (presses, releases, rumble), usable in any hook. The SDK's own `telemetry`, `hardwareMap` and gamepads aren't available: use `display`, `hardware` and the smart gamepads. Hooks must return quickly; to wait for something, schedule a command (see `commands/`).

For a robot shared by several opmodes, write its mechanisms once in a `Robot` and name it in each opmode:

```java
public class Chip extends Robot {
    public final PositionControl lift;
    public Chip(RobotContext context) {
        super(context);
        lift = hardware().expansionHub().motor(0).positionControl()...build();
    }
}

public abstract class MainTeleOp extends RobotTeleOp<Chip> { ... }   // robot.lift
@TeleOp(name = "Red TeleOp")
public class RedTeleOp extends MainTeleOp { @Override protected Alliance alliance() { return Alliance.RED; } }

public abstract class FarAuto extends RobotAuto<Chip> {          // one routine...
    @Override protected Pose startPose() { return getAlliance().pick(RED_START, BLUE_START); }
    @Override protected Command routine() { return sequence(robot.lift.moveTo(28), ...); }
}
@Autonomous(name = "Red Far")                                     // ...and one line per alliance
public class RedFar extends FarAuto { @Override protected Alliance alliance() { return Alliance.RED; } }
```

The framework builds the robot for each run, moves an auto to its start pose, and runs its routine at start.

## Layout

Everything is under `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`:

| Folder | Contents |
| --- | --- |
| `core/` | OpMode base classes |
| `core/implementations/` | OpModes that use the wrapper (write your code here!) |
| `commands/` | Commands and the scheduler, for autos and button macros |
| `hardware/` | Hardware wrappers, mechanism control, gearing and vendor parts |

## Build

Use Android Studio Ladybug (2024.2) or later. The shared run configs are **TeamCode**, which installs the full app, and **Deploy Sloth**, which hot-reloads changes after the first install. To build from the command line, run `./gradlew :TeamCode:assembleDebug`.
