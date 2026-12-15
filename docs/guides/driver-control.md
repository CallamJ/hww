# Drive from the gamepads

Register a [TeleOpDrive](../reference/tele-op-drive.md) as the drive's default command. It begins after START and resumes after a path or turn releases `robot.drive`. HWW reads the three suppliers during command updates. The next follower update sends the new powers to the motors.

See [Set up field-centric driving](../quickstarts/driving.md) for the complete robot and teleop files.

## Field-centric input

```java
@Override
protected void onInitialize() {
    setDefault(robot.drive.fieldCentric(
            () -> -gamepad1.leftStickY,      // away from the drivers
            () -> -gamepad1.leftStickX,      // left
            () -> -gamepad1.rightStickX));   // counter-clockwise
}

@Override
protected void onInitLoop() {
    // Point the robot away from the drivers, then press Options.
    if (gamepad1.optionPressed()) robot.drive.resetHeading();
}
```

| Positive input | Field-centric | Robot-centric | Typical stick |
| --- | --- | --- | --- |
| Forward | Away from the drivers | Toward the robot's front | `-gamepad1.leftStickY` |
| Left | Drivers' left | Robot's left | `-gamepad1.leftStickX` |
| Counter-clockwise turn | Left turn | Left turn | `-gamepad1.rightStickX` |

Each input ranges from −1 to 1. The SDK reports upward and leftward stick deflection as negative. Read the [current gamepad](gamepads.md) inside each supplier.

## Heading and alliance

Override `redDriverHeading()` and `fieldSymmetry()` in the [robot class](alliances.md#writing-poses-once). HWW calculates the blue driver heading from these values. Field-centric control rotates translation by driver heading minus robot heading.

Use a [restored pose](../between-opmodes.md), a known teleop `startPose()`, or a driver reset. For the reset above, face the robot directly away from the drivers and press Options during INIT. [resetHeading](../reference/pedro-drive.md#resetheading) preserves x and y.

## Robot-centric input

Test the same three stick directions in robot-centric mode first. If they work here and fail in field-centric mode, check the field heading and alliance mapping.

```java
setDefault(robot.drive.robotCentric(
        () -> -gamepad1.leftStickY,      // robot forward
        () -> -gamepad1.leftStickX,      // left
        () -> -gamepad1.rightStickX));   // counter-clockwise
```

## Slow mode

Replace the default registration with the following code. Each supplier scales its input while the left bumper is held.

```java
setDefault(robot.drive.fieldCentric(
        () -> -gamepad1.leftStickY * speed(),
        () -> -gamepad1.leftStickX * speed(),
        () -> -gamepad1.rightStickX * speed()));
```

Add the helper to the opmode class.

```java
private double speed() {
    return gamepad1.leftBumper ? 0.4 : 1;    // hold the left bumper for a slow mode
}
```

## Interrupt driving with a path

Schedule the path from `onTick()`. The scheduler interrupts the default and resumes it once the path ends.

```java
if (gamepad1.yPressed()) {
    schedule(robot.drive.lineTo(robot.fromRed(new Pose(-24, 24, 45)))   // Start a path on Y.
            .until(() -> !gamepad1.leftStickAtRest()));                 // Moving the stick cancels it.
}
if (gamepad1.xPressed()) schedule(robot.drive.turnTo(180));             // Turn on X.
```

## Aiming while driving

Use [turnPowerTo](../reference/pedro-drive.md#turnpowerto) for an absolute heading or [turnPowerToward](../reference/pedro-drive.md#turnpowertoward) for a field point. Here `robot.goal()` is a team method returning the selected goal pose.

```java
setDefault(robot.drive.fieldCentric(
        () -> -gamepad1.leftStickY,
        () -> -gamepad1.leftStickX,
        () -> gamepad1.rightBumper
                ? robot.drive.turnPowerToward(robot.goal())   // Aim while held.
                : -gamepad1.rightStickX));                    // Use the turn stick on release.
```

Both methods use Foresight's tuned heading control and return zero while the follower is following or holding. `turnPowerToward` also returns zero within half an inch of the point.
