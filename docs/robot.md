# The robot class

A robot class holds every mechanism on your robot. You write it once, and each opmode names it instead of setting up hardware itself.

## Writing one

```java
public class Chip extends PedroRobot {                  // or Robot, if you don't drive with Pedro
    public final SmartMotor intake;
    public final PositionControl lift;
    public final PositionControl turret;

    public Chip(RobotContext context) {                 // the framework calls this at INIT
        super(context, Constants::create);

        Hub hub = hardware().expansionHub();
        intake = hardware().motor("intake");
        lift = hub.motor(0).positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .tolerance(0.25)
                .build();
        turret = hub.motor(1).positionControl()
                .unitsPerTick(Rev.coreHex().stage(20, 100).degreesPerTick())
                .controller(PID.builder().kP(0.01).build())
                .travel(Travel.wrapped(-270, 270))
                .tolerance(1)
                .build();

        display().show("Lift", lift::getPosition, "in");
    }

    @Override
    public void update() {
        // runs every loop after START, before the opmode's onTick()
    }

    @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }
    @Override protected double redDriverHeading() { return 90; }
```

- Extend `PedroRobot` if you drive with Pedro Pathing. It adds `drive`; see [Driving](driving.md). Otherwise extend `Robot`.
- The constructor takes a `RobotContext` and passes it to `super`. HWW calls it at INIT, before `onInitialize()`. If a device is missing, the opmode stops there with a message naming it.
- Inside the class, `hardware()` hands out devices and `display()` is the telemetry. `getAlliance()` is the alliance of the opmode that's running.
- `update()` runs every loop after START, before the opmode's `onTick()`. Override it if the robot has something to do every loop. It doesn't call `super`, and like a hook it has to return quickly.
- Make the mechanisms `public final` fields, so opmodes reach them as `robot.lift`.

A new robot is built for every opmode run. See [Between opmodes](between-opmodes.md) for what sensors remember and how to carry selected values over.

## Using it in opmodes

```java
public abstract static class MainTeleOp extends RobotTeleOp<Chip> {
    @Override
    protected void onInitialize() {
        setDefault(robot.aimAtGoal());
    }

    @Override
    protected void onTick() {
        robot.intake.setPower(gamepad1.rightTrigger);
        if (gamepad2.aPressed()) schedule(robot.lift.moveTo(28));
    }

    @TeleOp(name = "Red TeleOp")  public static class Red extends MainTeleOp implements RedAlliance {}
    @TeleOp(name = "Blue TeleOp") public static class Blue extends MainTeleOp implements BlueAlliance {}
}
```

```java
public abstract static class FarAuto extends RobotAuto<Chip> {
    static final Pose START = new Pose(-63, 12, 0), SCORING = new Pose(-24, 24, 45);   // red's

    @Override
    protected Pose startPose() {
        return robot.fromRed(START);
    }

    @Override
    protected Command routine() {
        return sequence(
                robot.drive.fromRed().lineTo(SCORING),
                robot.lift.moveTo(28));
    }

    @Autonomous(name = "Red Far")  public static class Red extends FarAuto implements RedAlliance {}
    @Autonomous(name = "Blue Far") public static class Blue extends FarAuto implements BlueAlliance {}
}
```

`RobotTeleOp<Chip>` and `RobotAuto<Chip>` build the `Chip` and give it to you as `robot`. Everything else works as in any [opmode](opmodes.md).

An autonomous has two extra parts:

- `startPose()` is where the robot starts on the field. HWW reads it once at INIT, before `onInitialize()`, and gives it to the robot, so it can't depend on anything decided later. Return `null` to leave the robot's pose alone.
- `routine()` returns the whole autonomous as one [command](commands.md). It's built when START is pressed, right after `onRun()`, so it can use anything worked out during INIT. HWW schedules it, and the Driver Station shows how long it ran.

A teleop can override `startPose()` too. It's the fallback if teleop doesn't restore a pose. To pass a pose or other values from autonomous to teleop, return the same [MatchHandoff](between-opmodes.md#passing-values-from-autonomous-to-teleop) from `handoff()` in both. A successful handoff runs before `onInitialize()`, where you can check `restoredFromAuto()`.

## Alliances

Each alliance needs its own entry on the Driver Station, and the SDK needs a class for each entry. Put the shared code in an abstract class, and add a one-line class per alliance that `implements RedAlliance` or `BlueAlliance`, as above. An opmode with neither, or with both, stops at INIT with a message saying so.

For an opmode where the alliance doesn't matter, override `alliance()` instead:

```java
@TeleOp(name = "Lift Test")
public static class LiftTest extends RobotTeleOp<Chip> {
    @Override protected Alliance alliance() { return Alliance.RED; }   // a bench test: either alliance will do
}
```

The robot reads the alliance with `getAlliance()`, and `pick` chooses between two values:

```java
static final int RED_GOAL_TAG = 24, BLUE_GOAL_TAG = 20;

int goalTag() {
    return getAlliance().pick(RED_GOAL_TAG, BLUE_GOAL_TAG);
}
```

## Writing poses once

Fields are symmetric, so you only need to write poses for one alliance. Override `fieldSymmetry()` in the robot to say how this season's field maps one side onto the other. Then:

- `robot.fromRed(pose)` takes a pose written for red. It returns it unchanged on red, and mapped across the field on blue. `robot.fromBlue(pose)` does the same for a pose written for blue.
- `robot.drive.fromRed()` starts a path whose poses are all red's.

Without `fieldSymmetry()`, these throw on both alliances, so a missing override shows up the first time you test and not at your first blue match. [Poses and the field](poses.md) describes the three symmetries.

`redDriverHeading()` is the field heading red's drivers face from their station. Field-centric driving uses it to know which way "forward" is, and works out blue's from the symmetry.

## Where logic goes

A mechanism works in its own units: a lift in inches, a turret in degrees. Logic that needs the field belongs in the robot class, where the pose and the alliance are plain calls. Write it as a method that returns a command:

```java
static final Pose GOAL = new Pose(-60, 60);   // red's goal, in inches from the field center

/** Keeps the turret pointed at this alliance's goal for as long as it runs. */
public Command aimAtGoal() {
    return Command.build()
            .onUpdate(() -> turret.setTarget(getPose().bearingTo(fromRed(GOAL))))
            .requires(turret);
}
```

This command has no end condition, so it runs until something interrupts it. That makes it a good default: `setDefault(robot.aimAtGoal())` keeps the turret aimed whenever nothing else is using it.

## Without Pedro

A plain `Robot` doesn't track where it is: `getPose()` returns `null` and `setPose(...)` does nothing. If you track the pose yourself, override both:

```java
public static class TankBot extends Robot {
    private Pose pose = new Pose(0, 0, 0);

    public TankBot(RobotContext context) {
        super(context);
    }

    @Override
    public void update() {
        // work out the new pose from your own odometry here
    }

    @Override public Pose getPose() { return pose; }
    @Override public void setPose(Pose pose) { this.pose = pose; }
}
```

## If it doesn't start

| Message | What to fix |
| --- | --- |
| `... needs to name its robot: extends RobotTeleOp<YourRobot>` | Give the base class your robot: `extends RobotTeleOp<Chip>` |
| `Chip needs a constructor taking a RobotContext` | Add `public Chip(RobotContext context) { super(context); ... }`. A robot class nested inside another class must be `static` |
| `... names Chip as its robot, but Chip is abstract` | Name a robot class that isn't abstract |
| `... doesn't say which alliance it plays for` | Add `implements RedAlliance` or `implements BlueAlliance`, or override `alliance()` |
| `... doesn't say how the field maps between alliances` | Override `fieldSymmetry()` in the robot |
| `... doesn't say which way its drivers face` | Override `redDriverHeading()` in the robot |
