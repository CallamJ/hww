# The robot class

A [Robot](reference/robot.md) defines the devices, mechanisms and actions shared by opmodes. HWW constructs a new instance at every INIT. Use [MatchHandoff](between-opmodes.md) to transfer selected measurements between runs.

## Writing one

See [Share a robot between opmodes](quickstarts/robot.md) for a complete robot class, teleop and autonomous routine.

Extend [PedroRobot](reference/pedro-robot.md) for a Pedro follower or [Robot](reference/robot.md) for a custom drive. The concrete class needs a public constructor taking one [RobotContext](reference/robot-context.md).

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
}
```

`hardware()` returns the current device registry, `display()` returns the display and `getAlliance()` returns the selected alliance. Make mechanisms `public final` for stable access through fields such as `robot.lift`. Override `update()` for work that runs every active loop before `onTick()`. HWW updates the Pedro follower even when the override omits `super`.

## Where logic goes

Define a mechanism in physical units such as inches or degrees. Put field calculations in the robot class so they can read `getPose()` and `getAlliance()` directly. For a single yaw axis, add this command inside `Chip`. It assumes that positive yaw is counter-clockwise.

```java
static final Pose GOAL = new Pose(-60, 60);   // red's goal, in inches from the field center

/** Keeps the turret pointed at this alliance's goal for as long as it runs. */
public Command aimAtGoal() {
    return Command.build()
            .onUpdate(() -> turret.setTarget(getPose().bearingTo(fromRed(GOAL))))
            .requires(turret);
}
```

The command requires the turret and updates its target each loop. The [manual override example](guides/manual-override.md) uses a non-static inner class to control two axes with direct access to the robot.

## Using it in opmodes

The following examples are nested opmode classes. Use `Chip` as the type argument so HWW constructs it before `onInitialize()`. The teleop registers aiming as a [default command](commands.md#default-commands).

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

The autonomous defines the initial pose and returns a command sequence.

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

- [startPose()](reference/robot-auto.md#startpose) runs once before `onInitialize()`. Return `null` to leave the pose unchanged.
- [routine()](reference/robot-auto.md#routine) runs after `onRun()` at START. It can use decisions made during INIT. HWW schedules the returned command and reports elapsed time on the Driver Station.
- In a [RobotTeleOp](reference/robot-tele-op.md), `startPose()` supplies a fallback when the handoff restores no pose. Check `restoredFromAuto()` in `onInitialize()`.

## Alliances

Register a concrete class for each Driver Station entry. Each class implements exactly one of [RedAlliance](reference/red-alliance.md) or [BlueAlliance](reference/blue-alliance.md). With both markers or neither, the default `alliance()` fails at INIT.

A test opmode that always uses one side can override `alliance()`.

```java
@TeleOp(name = "Lift Test")
public static class LiftTest extends RobotTeleOp<Chip> {
    @Override protected Alliance alliance() { return Alliance.RED; }   // Use red coordinates for this test.
}
```

Use [Alliance.pick](reference/alliance.md#pick) to select between values. The first argument is red's value.

```java
static final int RED_GOAL_TAG = 24, BLUE_GOAL_TAG = 20;

int goalTag() {
    return getAlliance().pick(RED_GOAL_TAG, BLUE_GOAL_TAG);
}
```

## Writing poses once

Override `fieldSymmetry()` with the season's [field transformation](poses.md#mapping-between-alliances). `fromRed(pose)` returns the original pose on red and the transformed pose on blue. `fromBlue(pose)` reverses those roles. `robot.drive.fromRed()` applies the mapping to each path input.

Both conversions throw on either alliance without an explicit symmetry. [Field-centric driving](guides/driver-control.md) also requires `redDriverHeading()`, the field heading that red drivers face from their station.

## Without Pedro

The base `Robot` returns `null` from `getPose()` and ignores `setPose(...)`. Override both methods to connect your own localizer.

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
