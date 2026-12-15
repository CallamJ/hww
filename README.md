<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/hero-dark.svg">
    <img src="docs/assets/readme/hero-light.svg" width="830" alt="HWW: Hardware Wrapper">
  </picture>
</p>

<p align="center">
  <b>Team 18650’s Java framework for the <a href="https://github.com/FIRST-Tech-Challenge/FtcRobotController">FTC SDK</a>.</b><br>
  Define your robot once and reuse its mechanisms and commands across teleop and autonomous.
</p>

<p align="center">
  <a href="https://callamj.github.io/hww/"><b>Documentation</b></a> &nbsp;·&nbsp;
  <a href="https://callamj.github.io/hww/#quickstarts">Quickstarts</a> &nbsp;·&nbsp;
  <a href="https://callamj.github.io/hww/reference/">API reference</a> &nbsp;·&nbsp;
  <a href="https://callamj.github.io/hww/troubleshooting/">Troubleshooting</a> &nbsp;·&nbsp;
  <a href="https://callamj.github.io/hww/hww-docs.zip">Offline docs</a>
</p>

## A competition robot in 99 lines of Java

[`Chip.java`](docs/examples/Chip.java) is a whole robot in one file: a lift, a claw and a Pedro Pathing drivetrain, with an autonomous routine and field-centric teleop for both alliances. It scores at a waypoint in autonomous or at the press of a button in teleop, and its pose and lift height carry over from autonomous into teleop.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/anatomy-dark.svg">
    <img src="docs/assets/readme/anatomy-light.svg" width="830" alt="Every line of Chip.java drawn as a row of bars and grouped by purpose: imports 18 lines, robot 35, autonomous 14, teleop 23 and opmodes 9.">
  </picture>
</p>

The 99 lines include imports and blank lines. [Pedro drivetrain configuration and tuning](https://callamj.github.io/hww/guides/pedro-setup/) are separate.

### Mechanisms work in real units

The lift is a 312 RPM Yellow Jacket on a 1.5 inch spool. HWW works out the distance per encoder tick, so the [position control](https://callamj.github.io/hww/quickstarts/position-control/) takes its targets, limits and tolerance in inches.

```java
lift = hardware().expansionHub().motor(0).positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312)
                .spool(1.5, DistanceUnit.INCH).inchesPerTick())
        .controller(PID.builder().kP(0.12).build())
        .travel(Travel.clamped(0, 30))
        .tolerance(0.25)
        .build();
```

### Actions are commands

`score()` raises the lift, opens the claw, waits and lowers the lift. Each step of a [sequence](https://callamj.github.io/hww/guides/compose-commands/) finishes before the next one starts, and the loop keeps running throughout, so nothing calls `sleep`.

```java
private Command grip(boolean closed) {
    return instant(() -> claw.setPosition(closed ? 0.7 : 0.2)).requires(claw);
}

private Command score() {
    return sequence(lift.moveTo(28), grip(false), waitSeconds(0.3), lift.moveTo(0));
}
```

### One routine drives both alliances

Poses are written once, for red. On blue, `fromRed()` maps each one through the robot’s [field symmetry](https://callamj.github.io/hww/guides/alliances/), which is `MIRROR_Y` for Chip.

```java
@Override protected Command routine() {
    return sequence(
            robot.grip(true),
            waitSeconds(0.3),
            robot.drive.fromRed().lineTo(new Pose(-24, 24, 45)),
            robot.score(),
            robot.drive.fromRed().lineTo(new Pose(-12, 48, 90)));
}
```

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/field-dark.svg">
    <img src="docs/assets/readme/field-light.svg" width="500" alt="Top view of the field. The red path runs through the poses written in the routine. The blue path is its mirror image across the line y = 0.">
  </picture>
</p>

### Teleop reuses the same commands

Field-centric driving is the drive’s [default command](https://callamj.github.io/hww/guides/driver-control/), so it resumes whenever nothing else is driving. Buttons schedule the same commands that autonomous runs.

```java
@Override protected void onInitialize() {
    setDefault(robot.drive.fieldCentric(
            () -> -gamepad1.leftStickY,
            () -> -gamepad1.leftStickX,
            () -> -gamepad1.rightStickX));
}

@Override protected void onInitLoop() {
    if (gamepad1.optionPressed()) robot.drive.resetHeading();
}

@Override protected void onTick() {
    if (gamepad2.aPressed()) schedule(robot.grip(true));
    if (gamepad2.bPressed()) schedule(robot.grip(false));
    if (gamepad2.yPressed()) schedule(robot.score());
    if (gamepad2.dpadDownPressed()) schedule(robot.lift.moveTo(0));
}
```

### Teleop starts where autonomous stopped

Both opmodes return this configuration. HWW records the pose and lift height during autonomous and restores them at the next teleop INIT on the same alliance. [Between opmodes](https://callamj.github.io/hww/between-opmodes/) lists the conditions.

```java
private static final MatchStateConfig<Chip> MATCH = MatchStateConfig.builder(Chip.class)
        .pose()
        .position("Lift", r -> r.lift)
        .build();
```

### Each alliance is a one-line class

The Driver Station lists four opmodes. Each one names its alliance with a marker interface.

```java
@Autonomous(name = "Red Auto")
public static class RedAuto extends Auto implements RedAlliance {}
@Autonomous(name = "Blue Auto")
public static class BlueAuto extends Auto implements BlueAlliance {}
@TeleOp(name = "Red Drive")
public static class RedDrive extends Driver implements RedAlliance {}
@TeleOp(name = "Blue Drive")
public static class BlueDrive extends Driver implements BlueAlliance {}
```

**[Read all 99 lines](docs/examples/Chip.java)**

## What’s included

<table>
  <tr>
    <td width="50%" valign="top">
      <b><a href="https://callamj.github.io/hww/opmodes/">Opmodes</a></b><br>
      Put code in hooks such as <code>onInitialize()</code> and <code>onTick()</code>. HWW runs the loop, refreshes sensor readings once per loop and detects button presses.
    </td>
    <td width="50%" valign="top">
      <b><a href="https://callamj.github.io/hww/hardware/">Hardware</a></b><br>
      Look up a motor, servo or sensor by configuration name or by hub port. A misspelled name lists the names that exist.
    </td>
  </tr>
  <tr>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/controls/">Mechanism control</a></b><br>
      Position and velocity control in inches, degrees or RPM, with PID, feedforward, motion profiles, travel limits and battery compensation.
    </td>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/commands/">Commands</a></b><br>
      Sequences, parallel groups, timeouts and default commands. Two commands that need the same mechanism never run together.
    </td>
  </tr>
  <tr>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/driving/">Driving</a></b><br>
      Pedro Pathing lines, curves and turns as commands. Field-centric or robot-centric teleop from three stick inputs.
    </td>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/vision/">Vision</a></b><br>
      Limelight 3A results and webcam AprilTags. A Limelight that hasn’t started yet returns empty results and the opmode keeps running.
    </td>
  </tr>
  <tr>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/display/">Display</a></b><br>
      Register a value once and HWW reads it every loop for the Driver Station and Panels. Events go to the hub log.
    </td>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/between-opmodes/">Between opmodes</a></b><br>
      Carry the pose, mechanism positions and your own values from autonomous into teleop.
    </td>
  </tr>
  <tr>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/tools/">Tools</a></b><br>
      Hot reload robot code with Sloth and tune gains live in Panels. The build rejects opmode code that uses hardware before INIT.
    </td>
    <td valign="top">
      <b><a href="https://callamj.github.io/hww/troubleshooting/">Troubleshooting</a></b><br>
      Look up an error message or a symptom to find its cause and what to change.
    </td>
  </tr>
</table>

## Coming from the SDK

| In an SDK opmode | With HWW |
| --- | --- |
| `hardwareMap.get(DcMotor.class, "lift")` | `hardware.motor("lift")` |
| `telemetry.addData(...)` and `telemetry.update()` | `display.show("Height", lift::getPosition, "in")`, registered once |
| Store and compare button state | `gamepad1.aPressed()` |
| `waitForStart()` and `while (opModeIsActive())` | `onRun()` and `onTick()` |
| `sleep(500)` | `waitSeconds(0.5)` in a command sequence |
| Targets in encoder ticks | Targets in inches, degrees or RPM |

## Get started

1. [Fork this repository](https://github.com/CallamJ/hww/fork) and clone your fork.
2. Open it in Android Studio Ladybug (2024.2) or later.
3. Create `FirstTeleOp.java` in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`. This example expects a motor named `intake` in the robot configuration and a servo on Control Hub port 0.

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import dev.cjomaa.hww.core.TeleOpCore;
import dev.cjomaa.hww.hardware.SmartMotor;
import dev.cjomaa.hww.hardware.SmartServo;

@TeleOp(name = "First TeleOp")
public class FirstTeleOp extends TeleOpCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // the name in the robot configuration
        claw = hardware.controlHub().servo(0);   // Control Hub servo port 0

        display.show("Intake position", intake::getPosition, "ticks");
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.rightTrigger);
        if (gamepad1.aPressed()) claw.setPosition(1);
        if (gamepad1.bPressed()) claw.setPosition(0);
    }
}
```

4. Run the **TeamCode** configuration to install the app, then choose **First TeleOp** on the Driver Station.

After the first install, **Deploy Sloth** loads changes to your robot code into the installed app. [Write your first teleop](https://callamj.github.io/hww/getting-started/) explains each part of the example, and [Set up a team repository](https://callamj.github.io/hww/team-repo/) covers pulling in HWW updates.

## Documentation

<table>
  <tr>
    <td width="33%" valign="top">
      <b><a href="https://callamj.github.io/hww/#quickstarts">Quickstarts</a></b><br>
      Learn a feature with a runnable example.
    </td>
    <td width="33%" valign="top">
      <b><a href="https://callamj.github.io/hww/reference/">API reference</a></b><br>
      Look up a class or method by name.
    </td>
    <td width="33%" valign="top">
      <b><a href="https://callamj.github.io/hww/troubleshooting/">Troubleshooting</a></b><br>
      Find an error message or symptom.
    </td>
  </tr>
</table>

[Offline docs (ZIP)](https://callamj.github.io/hww/hww-docs.zip) · [Docs for this checkout](docs/README.md)

<p align="center">
  <sub>Built on the FTC SDK 11.2.0 and Pedro Pathing 3 · <a href="LICENSE">License</a></sub>
</p>
