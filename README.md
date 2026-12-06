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

        display.show("Intake position", intake::getPosition);
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.rightTrigger);
        if (gamepad1.aPressed()) claw.setPosition(1);
        if (gamepad1.bPressed()) claw.setPosition(0);
    }
}
```

INIT runs `onInitialize()` once, then `onInitLoop()` each loop. You can schedule commands and move mechanisms in either hook. A command in progress continues across START.

START runs `onRun()`, then `onTick()` each loop. Default commands and an auto's `routine()` begin at START. Keep hooks short and use commands to wait for a time or condition. Teleops read sticks and button presses through `gamepad1` and `gamepad2`, get devices from `hardware`, and send telemetry through `display`.

For a robot shared by several opmodes, write its mechanisms once in a `Robot` and name it in each opmode. This lift uses a 312 RPM Yellow Jacket driving a 1.5-inch-diameter spool directly, with one inch of lift travel per inch of cable. Use your motor, measured spool diameter, and actual lift travel per revolution. Tune the gain and arrival tolerance on your mechanism.

`Constants::create` builds the Pedro follower for four mecanum motors and a goBILDA Pinpoint. Set the device names, motor directions, odometry pod settings, and drive tuning for your robot in [Constants.java](TeamCode/src/main/java/org/firstinspires/ftc/teamcode/drive/pedroPathing/Constants.java).

```java
public class Chip extends PedroRobot {                           // Robot, if you don't drive with Pedro
    public final PositionControl lift;
    public Chip(RobotContext context) {
        super(context, Constants::create);
        lift = hardware().expansionHub().motor(0).positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .tolerance(0.25)     // inches
                .build();
        lift.resetPosition(0);      // this example starts with the lift fully lowered
    }
    @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }   // this season's field
    @Override protected double redDriverHeading() { return 90; }                          // red's drivers face +y
}
```

In `MainTeleOp.java`, set up driver control and calibrate field-centric forward during init.

```java
public abstract class MainTeleOp extends RobotTeleOp<Chip> {
    @Override protected void onInitialize() {                    // your controls: forward, left, counter-clockwise
        setDefault(robot.drive.fieldCentric(() -> -gamepad1.leftStickY, () -> -gamepad1.leftStickX, () -> -gamepad1.rightStickX));
    }
    @Override protected void onInitLoop() {
        // Face the robot away from the driver, then press Options to set field-centric forward.
        if (gamepad1.optionPressed()) robot.drive.resetHeading();
    }
    @Override protected void onTick() {
        if (gamepad2.aPressed()) schedule(robot.lift.moveTo(28));   // inches above the bottom
    }

    @TeleOp(name = "Red TeleOp")  public static class Red extends MainTeleOp implements RedAlliance {}    // one line per alliance
    @TeleOp(name = "Blue TeleOp") public static class Blue extends MainTeleOp implements BlueAlliance {}
}
```

In `FarAuto.java`, build one routine for both alliances.

```java
public abstract class FarAuto extends RobotAuto<Chip> {          // one routine, poses written for red...
    static final Pose START = new Pose(-63, 12, 0), SCORING = new Pose(-24, 24, 45),
            BACK_OFF = new Pose(-36, 24, 45), PARK = new Pose(-12, 48, 90);
    @Override protected Pose startPose() { return robot.fromRed(START); }
    @Override protected Command routine() {
        return Commands.sequence(
                robot.drive.fromRed().lineTo(SCORING),
                robot.lift.moveTo(28),
                robot.drive.fromRed().lineTo(BACK_OFF).curveTo(PARK, new Pose(-36, 48)));   // curves via a control point
    }

    @Autonomous(name = "Red Far")  public static class Red extends FarAuto implements RedAlliance {}      // ...and one line per alliance
    @Autonomous(name = "Blue Far") public static class Blue extends FarAuto implements BlueAlliance {}
}
```

Write the waypoints for red. In the blue opmode, `fromRed()` maps them using the robot’s `fieldSymmetry()`. The sequence drives to `SCORING`, waits for the lift to reach 28 inches within its tolerance, then follows the path through `BACK_OFF` to `PARK`.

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
