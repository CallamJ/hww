# Getting started

This guide takes you from a fresh copy of HWW to a robot with a driver-controlled teleop and a small autonomous. Each step adds one idea. It assumes you know basic Java and have used the FTC Driver Station before.

## 1. Set up

You need Android Studio Ladybug (2024.2) or later, a Control Hub and a Driver Station.

1. Fork HWW on GitHub and clone your fork. [Your team's repo](team-repo.md) explains how to pull in HWW updates later.
2. Open the folder in Android Studio and let Gradle finish syncing.
3. Connect to the Control Hub, choose the **TeamCode** run configuration and press Run. That installs the app on the robot.

Everything is under `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`. Your code goes in `core/implementations/`; the rest is HWW itself:

| Folder | What's in it |
| --- | --- |
| `core/` | Opmode base classes, the robot class, display, gamepads |
| `core/implementations/` | **Your robot and opmodes** |
| `commands/` | Commands and the scheduler |
| `hardware/` | Devices, mechanism controls, gearing, vendor parts |
| `drive/` | Driving with Pedro Pathing, and your Pedro constants |
| `vision/` | Webcam AprilTags |
| `utilities/` | Poses, field symmetry, saved values |

## 2. A first opmode

Create `FirstTeleOp.java` in `core/implementations/`:

```java
package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.SmartMotor;
import org.firstinspires.ftc.teamcode.hardware.SmartServo;

@TeleOp(name = "First TeleOp")
public class FirstTeleOp extends TeleOpCore {
    private SmartMotor intake;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // the name in the robot configuration
        claw = hardware.controlHub().servo(0);   // Control Hub servo port 0: the port needs no configuration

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

Install it, choose **First TeleOp** on the Driver Station, and press INIT, then START.

- `TeleOpCore` is the base class for a teleop. You fill in *hooks*: `onInitialize()` runs once when INIT is pressed, and `onTick()` runs every loop after START. You never write the loop yourself, and hooks don't call `super`.
- `hardware` hands out devices. `hardware.motor("intake")` looks the name up in the robot configuration. `hardware.controlHub().servo(0)` uses the port number instead, so that servo doesn't need an entry in the robot configuration. Only the hub does.
- `gamepad1` and `gamepad2` know about presses. `aPressed()` is true only on the loop the button goes down, while `gamepad1.a` is true for as long as it's held.
- `display` is the telemetry. `display.show(...)` takes a lambda and reads it every loop, so you set a line up once and it stays current.

If a device name is wrong, the opmode stops at INIT with a message listing the names that are configured.

More: [Opmodes and the loop](opmodes.md), [Hardware](hardware.md), [Display](display.md).

## 3. A mechanism that holds its position

Setting a motor's power by hand can't hold a lift at a height. A `PositionControl` can: you tell it how encoder ticks become inches, how hard to correct, and how close is close enough.

```java
@TeleOp(name = "Lift TeleOp")
public class LiftTeleOp extends TeleOpCore {
    private PositionControl lift;
    private SmartServo claw;

    @Override
    protected void onInitialize() {
        lift = hardware.motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .travel(Travel.clamped(0, 30))   // never asked to go below 0 or above 30 inches
                .tolerance(0.25)                 // within a quarter inch counts as arrived
                .build();
        lift.resetPosition(0);                   // this example starts with the lift fully lowered
        claw = hardware.servo("claw");

        display.show("Lift", lift::getPosition, "in");
    }

    @Override
    protected void onTick() {
        if (gamepad1.dpadUpPressed()) lift.setTarget(28);     // inches
        if (gamepad1.dpadDownPressed()) lift.setTarget(0);
    }
}
```

- `unitsPerTick` is what makes the lift work in inches. `GoBilda.yellowJacket(312)` knows that motor's encoder and gearbox, and `.spool(1.5, DistanceUnit.INCH)` adds a 1.5 inch spool. Use your own motor and your measured spool diameter.
- `controller` turns the distance from the target into motor power. Start with a small `kP` and raise it until the lift gets there briskly without bouncing.
- `tolerance` is how close counts as arrived. It's required.
- `resetPosition(0)` says "where the lift is right now is 0 inches", so start this opmode with the lift fully lowered.
- `setTarget(28)` starts the lift moving and returns straight away. HWW runs the control at the end of every loop, so the lift keeps correcting, and holds its place, with no more code from you.

More: [Mechanism control](controls.md).

## 4. Doing things in order with commands

Raising the lift, opening the claw, waiting, and lowering it again takes many loops, and a hook has to return quickly so the loop keeps running. A *command* is something the robot does over several loops. You schedule it, and HWW steps it once per loop until it's done.

Import the command factories:

```java
import static org.firstinspires.ftc.teamcode.commands.Commands.*;
```

and move the lift with commands:

```java
@Override
protected void onTick() {
    if (gamepad1.dpadUpPressed()) schedule(lift.moveTo(28));
    if (gamepad1.dpadDownPressed()) schedule(lift.moveTo(0));

    if (gamepad1.yPressed()) {
        schedule(sequence(
                lift.moveTo(28),                      // finishes when the lift arrives
                instant(() -> claw.setPosition(1)),   // open the claw
                waitSeconds(0.3),
                lift.moveTo(0)));
    }
}
```

- `lift.moveTo(28)` is a command that sets the target and finishes when the lift arrives.
- `sequence(...)` runs commands one after another. `instant(...)` runs a piece of code once, and `waitSeconds(0.3)` waits.
- Two commands that use the lift can't run at the same time, and the newest one wins. Pressing D-pad down in the middle of the sequence stops the sequence and lowers the lift.

More: [Commands](commands.md).

## 5. One robot class for every opmode

A real robot has a teleop and several autonomous routines, and they all need the same lift. Put the mechanisms in one class:

```java
public class Chip extends Robot {
    public final PositionControl lift;
    public final SmartServo claw;

    public Chip(RobotContext context) {
        super(context);

        lift = hardware().motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .travel(Travel.clamped(0, 30))
                .tolerance(0.25)
                .build();
        claw = hardware().servo("claw");
    }

    /** Lifts to scoring height, opens the claw, and comes back down. */
    public Command score() {
        return sequence(
                lift.moveTo(28),
                instant(() -> claw.setPosition(1)),
                waitSeconds(0.3),
                lift.moveTo(0));
    }
}
```

and name it in the opmode:

```java
public abstract class MainTeleOp extends RobotTeleOp<Chip> {
    @Override
    protected void onInitialize() {
        display.show("Lift", robot.lift::getPosition, "in");
    }

    @Override
    protected void onTick() {
        if (gamepad2.yPressed()) schedule(robot.score());
        if (gamepad2.dpadDownPressed()) schedule(robot.lift.moveTo(0));
    }

    @TeleOp(name = "Red TeleOp")  public static class Red extends MainTeleOp implements RedAlliance {}
    @TeleOp(name = "Blue TeleOp") public static class Blue extends MainTeleOp implements BlueAlliance {}
}
```

- HWW builds a new `Chip` every time an opmode is initialized and gives it to you as `robot`.
- Inside the robot class, `hardware()` and `display()` are methods rather than fields.
- Each alliance gets its own entry on the Driver Station. The shared code goes in an abstract class, and each alliance is a one-line class that `implements RedAlliance` or `BlueAlliance`. Nested like this, those classes must be `static`.
- `score()` shows where an action that involves several mechanisms belongs: a method on the robot that returns a command, which any opmode can schedule.
- The lift no longer calls `resetPosition(0)`. Every opmode builds the robot, and teleop mustn't re-zero a lift that autonomous left raised. Its height now counts from where the lift was when the robot was switched on, so switch it on with the lift down. See [Between opmodes](between-opmodes.md).

More: [The robot class](robot.md).

## 6. Driving

HWW drives with [Pedro Pathing](https://pedropathing.com/). Tell Pedro about your drivetrain first:

1. Open `drive/pedroPathing/Constants.java` and set your motor names and directions and your odometry settings. As it ships, it expects four mecanum motors named `LFront`, `RFront`, `LRear` and `RRear`, and a goBILDA Pinpoint named `pinpoint`.
2. Tune it by following [Pedro's tuning guide](https://pedropathing.com/docs/pathing/tuning/constants), and put the numbers it gives you into `Constants.java`.

Then make the robot a `PedroRobot`:

```java
public class Chip extends PedroRobot {                   // was Robot
    public final PositionControl lift;
    public final SmartServo claw;

    public Chip(RobotContext context) {
        super(context, Constants::create);               // builds robot.drive from your Pedro constants

        lift = hardware().motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .travel(Travel.clamped(0, 30))
                .tolerance(0.25)
                .build();
        claw = hardware().servo("claw");
    }

    /** Lifts to scoring height, opens the claw, and comes back down. */
    public Command score() {
        return sequence(
                lift.moveTo(28),
                instant(() -> claw.setPosition(1)),
                waitSeconds(0.3),
                lift.moveTo(0));
    }

    @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }   // how this season's field maps red onto blue
    @Override protected double redDriverHeading() { return 90; }                          // red's drivers face +y
}
```

and drive it from the teleop:

```java
public abstract class MainTeleOp extends RobotTeleOp<Chip> {
    @Override
    protected void onInitialize() {
        setDefault(robot.drive.fieldCentric(
                () -> -gamepad1.leftStickY,      // forward (the SDK reads stick-up as negative)
                () -> -gamepad1.leftStickX,      // left
                () -> -gamepad1.rightStickX));   // counter-clockwise

        display.show("Pose", robot::getPose);
        display.show("Lift", robot.lift::getPosition, "in");
    }

    @Override
    protected void onInitLoop() {
        // Point the robot away from the drivers, then press Options to set which way is forward.
        if (gamepad1.optionPressed()) robot.drive.resetHeading();
    }

    @Override
    protected void onTick() {
        if (gamepad2.yPressed()) schedule(robot.score());
        if (gamepad2.dpadDownPressed()) schedule(robot.lift.moveTo(0));
    }

    @TeleOp(name = "Red TeleOp")  public static class Red extends MainTeleOp implements RedAlliance {}
    @TeleOp(name = "Blue TeleOp") public static class Blue extends MainTeleOp implements BlueAlliance {}
}
```

- `robot.drive.fieldCentric(...)` returns a command that drives from three numbers it reads every loop: forward, left, and counter-clockwise turn, each from -1 to 1. Which sticks they come from is up to you.
- `setDefault(...)` makes it the drive's default command: from START on, it runs whenever nothing else is driving.
- Field-centric means "forward" is away from the drivers, whichever way the robot is facing. `redDriverHeading()` says which way that is on the field, and pressing Options during INIT tells the robot it's facing that way now.
- `fieldSymmetry()` says how the field maps red's side onto blue's. The autonomous in the next step uses it.

More: [Driving](driving.md), [Poses and the field](poses.md).

## 7. An autonomous

```java
public abstract class FarAuto extends RobotAuto<Chip> {
    // Written once, for red: x and y in inches from the field center, heading in degrees.
    static final Pose START = new Pose(-63, 12, 0), SCORING = new Pose(-24, 24, 45), PARK = new Pose(-12, 48, 90);

    @Override
    protected Pose startPose() {
        return robot.fromRed(START);
    }

    @Override
    protected Command routine() {
        return sequence(
                robot.drive.fromRed().lineTo(SCORING),   // drive there, turning to 45 degrees on the way
                robot.score(),
                robot.drive.fromRed().lineTo(PARK));
    }

    @Autonomous(name = "Red Far")  public static class Red extends FarAuto implements RedAlliance {}
    @Autonomous(name = "Blue Far") public static class Blue extends FarAuto implements BlueAlliance {}
}
```

- `startPose()` is where you place the robot. `routine()` is the whole autonomous as one command, and HWW schedules it when START is pressed.
- The poses are written once, for red. `robot.fromRed(...)` and `robot.drive.fromRed()` leave them alone on red and map them across the field on blue.
- `robot.drive.fromRed().lineTo(SCORING)` is a command that drives to `SCORING` from wherever the robot is. A longer path is the same chain with more on it, such as `.lineTo(A).curveTo(B, CONTROL)`, and it doesn't stop until the end.
- An autonomous has no gamepads. Using `gamepad1` in one doesn't compile.

## Where next

- Look up a topic in the [list of guides](README.md).
- Speed up testing with hot reload and live tuning: [Build, deploy and tune](tools.md).
- Stuck on an error message? See [Troubleshooting](troubleshooting.md).
