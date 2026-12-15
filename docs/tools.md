# Build, deploy and tune

## Installing

Open the project in Android Studio Ladybug (2024.2) or later. Select a run configuration after Gradle sync completes.

| Run configuration | When to use it | Result |
| --- | --- | --- |
| **TeamCode** | First install or changes to HWW, the SDK or dependencies | Builds and installs the Robot Controller app |
| **Deploy Sloth** | Java changes in `org.firstinspires.ftc.teamcode` or its subpackages | Loads updated classes into the installed app |

From the repository root, `./gradlew :TeamCode:assembleDebug` builds the debug APK. `./gradlew :TeamCode:deploySloth` deploys a hot reload.

## Hot reload

Install with **TeamCode** at least once before using **Deploy Sloth**. The **TeamCode** configuration runs `removeSlothRemote` before installation to clear previous hot reloads. After an update to the `Hww` library, install with **TeamCode** again. Robot code and Pedro tuning in `TeamCode` still support hot reload.

## Panels

Connect to the robot's Wi-Fi and open `http://192.168.43.1:8001`. Panels receives [display entries](display.md) and can edit tuning values during a run. `display.debug(...)` publishes a value only to Panels.

## Live tuning

Import `com.bylazar.configurables.annotations.Configurable`. Declare tuning values in a separate `@Configurable` class. Use public static numeric or boolean fields. Keep objects, collections, arrays, enums and hardware in the robot code.

```java
@Configurable
public class LiftTuning {
    public static double kP = 0.12;
    public static double kD = 0;
    public static double kG = 0.1;
}
```

Supply lambdas so the controller reads the latest values at each update. Passing a number directly fixes its value at construction.

```java
PositionControl lift = hardware.motor("lift").positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
        .controller(PID.builder()
                .kP(() -> LiftTuning.kP)                                  // read every loop,
                .kD(() -> LiftTuning.kD)                                  // so changes on Panels apply at once
                .feedforward(Feedforward.constant(() -> LiftTuning.kG))
                .build())
        .tolerance(0.25)
        .build();
```

Copy the final values back into source code. Edits in Panels apply to the running app only.

## Tuning the drive

Follow [Pedro Pathing's tuning guide](https://pedropathing.com/docs/pathing/tuning) for the AutoTune procedures. HWW already registers the three tuners for its default setup in [Tuning.java](reference/tuning.md). Skip the steps that add those same methods.

After each procedure, copy the generated settings into the matching field in [`drive/pedroPathing/Constants.java`](reference/constants.md). Keep HWW's field names and set `globalDistanceUnit` to `DistanceUnit.INCH`.

| Pedro tuning instructions, in order | HWW field |
| --- | --- |
| 1. [Mecanum drivetrain](https://pedropathing.com/docs/pathing/tuning/drivetrain/mecanum) | `drivetrainConfig` |
| 2. [Pinpoint localizer](https://pedropathing.com/docs/pathing/tuning/localization/pinpoint) | `localizerConfig` |
| 3. [Foresight](https://pedropathing.com/docs/pathing/tuning/foresight) | `foresightConfig` |

For a different localizer, follow [Pedro's localization instructions](https://pedropathing.com/docs/pathing/tuning/localization). Use the same localizer in `Constants.create()` and `Tuning.foresightTuner()`.

## Reading the log

In Android Studio, open Logcat while connected to the Control Hub and filter by `HWW`. [Display.Log](reference/display-log.md) writes every severity level to this log.
