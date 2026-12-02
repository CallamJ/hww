# HWW

A hardware wrapper for the [FTC SDK](https://github.com/FIRST-Tech-Challenge/FtcRobotController) (11.2.0).

## Usage

Extend `OpModeCore`. It creates `hardware`, refreshes the caches every loop and closes everything when the OpMode ends.

```java
@TeleOp(name = "Example")
public class ExampleOpMode extends OpModeCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // by config name
        claw = hardware.controlHub().servo(0);   // by hub port, no config needed

        prettyTelem.addData("Intake position", intake::getCurrentPosition);
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.right_trigger);
        claw.setPosition(gamepad1.a ? 1 : 0);
    }
}
```

`onInitialize` runs on init, `onRun` once on start and `onTick` every loop. Extend `TeleOpCore` instead to get edge-detected gamepads.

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
