<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/hero-dark.svg">
    <img src="docs/assets/readme/hero-light.svg" width="830" alt="HWW: Hardware Wrapper">
  </picture>
</p>

<p align="center">
  <b>Team 18650’s Java framework for the <a href="https://github.com/FIRST-Tech-Challenge/FtcRobotController">FTC&nbsp;SDK</a>.</b><br>
  Define your robot once and reuse its mechanisms and commands across teleop and autonomous.
</p>

<p align="center">
  <a href="https://callamj.github.io/hww/"><img src="docs/assets/readme/documentation.svg" alt="Documentation"></a>
  <a href="https://callamj.github.io/hww/#quickstarts"><img src="docs/assets/readme/quickstarts.svg" alt="Quickstarts"></a>
  <a href="https://callamj.github.io/hww/reference/"><img src="docs/assets/readme/api-reference.svg" alt="API reference"></a>
</p>

## A competition robot in 99 lines of Java

[`Chip.java`](docs/examples/Chip.java) defines a robot with a lift, a claw and a Pedro Pathing drivetrain. Both alliances share one autonomous routine and one field-centric teleop.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/anatomy-dark.svg">
    <img src="docs/assets/readme/anatomy-light.svg" width="830" alt="Chip.java devotes 18 lines to the package and imports, 35 to the robot, 14 to autonomous, 23 to teleop and 9 to opmode registration.">
  </picture>
</p>

The 99 lines include imports and blank lines. [Pedro Pathing configuration and tuning](https://callamj.github.io/hww/guides/pedro-setup/) are separate.

## HWW and the FTC SDK side by side

<table>
<tr><th width="50%">HWW</th><th width="50%">FTC SDK + team code</th></tr>
<tr><td colspan="2"><b><a href="https://callamj.github.io/hww/guides/compose-commands/">Compose a scoring command</a></b> · Raise the lift, open the claw, wait 0.3 seconds and lower the lift.</td></tr>
<tr><td valign="top">

```java
// Define once on the robot
Command score() {
    return sequence(
        lift.moveTo(28),
        grip(false),
        waitSeconds(0.3),
        lift.moveTo(0)
    );
}

// Teleop onTick()
if (gamepad2.yPressed()) {
    schedule(robot.score());
}
if (gamepad2.dpadDownPressed()) {
    schedule(robot.lift.moveTo(0));
}
```

</td><td valign="top">

```java
// Teleop loop, RUN_TO_POSITION
if (gamepad2.dpadDownWasPressed()) {
    lift.setTargetPosition(0);
    step = IDLE;
} else if (gamepad2.yWasPressed()) {
    lift.setTargetPosition(highTicks);
    step = RAISING;
} else if (step == RAISING &&
           !lift.isBusy()) {
    claw.setPosition(0.2);
    timer.reset();
    step = RELEASING;
} else if (step == RELEASING &&
           timer.seconds() >= 0.3) {
    lift.setTargetPosition(0);
    step = IDLE;
}
```

</td></tr>
<tr><td colspan="2"><b><a href="https://callamj.github.io/hww/concepts/units/">Set lift targets in inches</a></b> · <code>Gearing</code> calculates the scale from the motor model and spool diameter.</td></tr>
<tr><td valign="top">

```java
// Configure just the hub.
Hub hub = hardware().expansionHub();

Gearing.Linear spool =
    GoBilda.yellowJacket(312)
        .spool(1.5, INCH);

lift = hub.motor(0).positionControl()
    .unitsPerTick(spool.inchesPerTick())
    .controller(pid)
    .tolerance(0.25)
    .build();
```

</td><td valign="top">

```java
// Name port 0 "lift" in config.
// Keep the name in sync here.
lift = hardwareMap.get(
    DcMotor.class, "lift");

double ratio = (1 + 46.0 / 17)
             * (1 + 46.0 / 11);
double ticksPerRev = 28 * ratio;
double inchesPerTick =
    Math.PI * 1.5 / ticksPerRev;

highTicks = (int) Math.round(
    28 / inchesPerTick);
```

</td></tr>
<tr><td colspan="2"><b><a href="https://callamj.github.io/hww/guides/alliances/#writing-poses-once">Write poses once for both alliances</a></b> · Red <code>(−24, 24, 45°)</code> maps to blue <code>(−24, −24, −45°)</code>.</td></tr>
<tr><td valign="top">

```java
// Set the field symmetry on Chip
@Override
protected FieldSymmetry fieldSymmetry() {
    return FieldSymmetry.MIRROR_Y;
}

// In autonomous
Pose goal = robot.fromRed(
    new Pose(-24, 24, 45));
```

</td><td valign="top">

```java
Pose2D fromRed(Pose2D red) {
    if (!blue) return red;
    return new Pose2D(
        INCH, red.getX(INCH),
        -red.getY(INCH), DEGREES,
        -red.getHeading(DEGREES));
}

Pose2D goal = fromRed(new Pose2D(
    INCH, -24, 24, DEGREES, 45));
```

</td></tr>
<tr><td colspan="2" align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/field-dark.svg">
    <img src="docs/assets/readme/field-light.svg" width="500" alt="Top view of the field. The red path runs through the poses written in the routine. The blue path is its mirror image across the line y = 0.">
  </picture><br>
  <em>Chip’s autonomous routine defines the red path. HWW mirrors each waypoint and heading for blue.</em>
</td></tr>
</table>

## Get started

1. [Fork HWW](https://github.com/CallamJ/hww/fork) and clone your fork.
2. Open the project in Android Studio Ladybug (2024.2) or later.
3. [Write your first teleop](https://callamj.github.io/hww/getting-started/) in `TeamCode`.

[Team repository setup](https://callamj.github.io/hww/team-repo/) · [Troubleshooting](https://callamj.github.io/hww/troubleshooting/) · [Offline docs (ZIP)](https://callamj.github.io/hww/hww-docs.zip) · [Docs for this checkout](docs/README.md)

<p align="center">
  <sub>Built on the FTC SDK 11.2.0 and Pedro Pathing 3 · <a href="LICENSE">License</a></sub>
</p>
