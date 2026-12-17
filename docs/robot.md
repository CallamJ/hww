# The robot class

Define devices and mechanisms once in a [Robot](reference/robot.md) subclass. HWW builds a fresh instance at each INIT and exposes it as `robot` before `onInitialize()`.

## Writing one

The constructor takes one [RobotContext](reference/robot-context.md). Initialize devices with `hardware()` and expose them through `public final` fields.

```java
public class MyRobot extends Robot {
    public final SmartMotor intake;

    public MyRobot(RobotContext context) {
        super(context);
        intake = hardware().motor("intake");
    }
}
```

For Pedro Pathing, extend [PedroRobot](reference/pedro-robot.md) and call `super(context, Constants::create)`. HWW updates the follower automatically.

## Using it in opmodes

Extend `RobotTeleOp<MyRobot>` or `RobotAuto<MyRobot>` and [select an alliance](guides/alliances.md). In teleop, use the robot field from `onTick()`.

```java
robot.intake.setPower(gamepad1.rightTrigger);
```

- [startPose()](reference/robot-auto.md#startpose) runs once before `onInitialize()`. Return `null` to leave the pose unchanged.
- [routine()](reference/robot-auto.md#routine) runs after `onRun()` at START. It can use decisions made during INIT. HWW schedules the returned command and reports elapsed time on the Driver Station.
- In a [RobotTeleOp](reference/robot-tele-op.md), `startPose()` supplies a fallback when the handoff restores no pose. Check `restoredFromAuto()` in `onInitialize()`.

[Complete robot, teleop and autonomous files](quickstarts/robot.md)

## Where logic goes

- **Mechanism** — control in physical units such as inches or degrees.
- **Robot** — combine mechanisms with `getPose()` or `getAlliance()`. Use `update()` for work that runs each active loop before `onTick()`.
- **Opmode** — read buttons, choose targets and schedule commands.

A [camera tracking example](guides/camera-tracking.md) shows how a nested mechanism can read the robot’s pose without extra wiring.

<details markdown="1">
<summary>Use a custom localizer</summary>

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

</details>

<details markdown="1">
<summary>Fix robot construction errors</summary>

| Message | What to fix |
| --- | --- |
| `... needs to name its robot: extends RobotTeleOp<YourRobot>` | Give the base class your robot: `extends RobotTeleOp<MyRobot>` |
| `MyRobot needs a constructor taking a RobotContext` | Add `public MyRobot(RobotContext context) { super(context); ... }`. A robot class nested inside another class must be `static` |
| `... names MyRobot as its robot, but MyRobot is abstract` | Name a robot class that isn't abstract |
| `... doesn't say which alliance it plays for` | Add `implements RedAlliance` or `implements BlueAlliance`, or override `alliance()` |
| `... doesn't say how the field maps between alliances` | Override `fieldSymmetry()` in the robot |
| `... doesn't say which way its drivers face` | Override `redDriverHeading()` in the robot |

</details>
