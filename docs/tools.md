# Build, deploy and tune

## Installing

Use Android Studio Ladybug (2024.2) or later. Two run configurations are shared with the project:

| Configuration | What it does | When to use it |
| --- | --- | --- |
| **TeamCode** | Builds and installs the whole app | The first time, and whenever something outside your code changes |
| **Deploy Sloth** | Hot-reloads your code into the app that's already installed | Day to day |

From the command line, `./gradlew :TeamCode:assembleDebug` builds the app and `./gradlew :TeamCode:deploySloth` hot-reloads.

## Hot reload

HWW includes Sloth, which swaps new code into the running Robot Controller app without reinstalling it.

- Install normally once with **TeamCode**. After that, **Deploy Sloth** sends just your changes.
- Sloth reloads classes in the `org.firstinspires.ftc.teamcode` package and its subpackages. A change anywhere else, or to the project's dependencies, needs a full install.
- The **TeamCode** configuration runs `removeSlothRemote` first, which clears earlier hot-reloaded code off the robot so the fresh install is what runs.

## Panels

Panels is a dashboard that runs in a browser. Connect to the robot's Wi-Fi and open `http://192.168.43.1:8001`.

- Everything on the [display](display.md) is mirrored to Panels, and `display.debug(...)` sends a value there without putting it on the Driver Station.
- Panels can change numbers in your code while an opmode runs.

## Live tuning

Put the numbers you want to tune in a class of their own, marked `@Configurable`:

```java
@Configurable
public class LiftTuning {
    public static double kP = 0.12;
    public static double kD = 0;
    public static double kG = 0.1;
}
```

Then give a controller lambdas that read them. It reads them every loop, so a change on Panels takes effect at once:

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

Two rules for a `@Configurable` class:

- Keep it to `public static` numbers and booleans. No objects, enums, arrays, lists or hardware.
- Don't put `@Configurable` on a robot, a mechanism or an opmode. Make a small class that holds only the numbers.

When a number is right, type it back into the code. A change made on Panels isn't written to your source.

## Tuning the drive

Pedro Pathing's settings live in `drive/pedroPathing/Constants.java`, and the tuners are listed in `drive/pedroPathing/Tuning.java`. Follow [Pedro's tuning guide](https://pedropathing.com/docs/pathing/tuning/constants) and copy the results into `Constants.java`. See [Driving](driving.md).

## Reading the log

`display.log` writes every line to the Control Hub's log with the tag `HWW`. While connected in Android Studio, open Logcat and filter for `HWW`.
