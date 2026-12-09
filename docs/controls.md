# Mechanism control

A control moves a mechanism to a position, or holds it at a speed, in the mechanism's own units: inches for a lift, degrees for an arm, RPM for a flywheel. You build it once from the motor, then give it targets. HWW runs every control at the end of every loop.

## Position control

```java
PositionControl arm = hardware.motor("arm").positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick())   // work in arm degrees
        .controller(PID.builder().kP(0.02).kD(0.001).build())                    // turns error into power
        .tolerance(2)                                                            // within 2 degrees counts as there
        .build();
```

- `unitsPerTick` converts encoder ticks into your units. [Units](#units) shows how to work it out. Without it, the control works in ticks.
- `controller` decides how much power to use. It's required. See [Controllers](#controllers).
- `tolerance` is how close to the target counts as arrived. It's required.

Using it:

```java
arm.setTarget(90);                  // start moving to 90 degrees, and hold there
if (!arm.isBusy()) { }              // it has arrived (within the tolerance)
double angle = arm.getPosition();   // where it is now, in degrees
schedule(arm.moveTo(45));           // the same as a command, which finishes on arrival
```

- `setTarget` returns at once. The control starts moving at the end of that loop, then holds the target. Nothing moves before the first target. This works during INIT too.
- `isBusy()` is true while the mechanism is still on its way: further than the tolerance from the target, or part-way through a motion profile. It's false before the first target and while the control is disabled, so `moveTo` on a disabled control finishes at once.
- `moveTo(target)` does the same as a [command](commands.md): it sets the target and finishes on arrival. Cancelling the command doesn't stop the mechanism, because the control keeps its target.
- `getTarget()`, `getError()` and `getPower()` are useful on the display while tuning.

A control reads its position from the motor's encoder, so 0 is wherever the encoder's count is 0: where the mechanism was when the hub powered on, unless something has reset it since. To say where the mechanism is now:

```java
arm.resetPosition(0);   // wherever the arm is right now reads 0 degrees
arm.disable();          // stop driving it (power 0); the target is kept
arm.enable();           // carry on toward the target
```

`resetPosition` lasts for this opmode run. See [Between opmodes](between-opmodes.md) for what carries over.

Once a control is running, zero the mechanism through the control. Resetting the motor underneath it moves the reading but not the target, so the control would drive off to the old target measured from the new zero.

## Units

`unitsPerTick` is how far the mechanism moves for one encoder tick. Start from the motor or encoder, add each stage of gearing between it and the mechanism, and end with the unit you want:

```java
// A 312 RPM Yellow Jacket turning an arm through a 20-tooth to 60-tooth gear pair
double armDegreesPerTick = GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick();

// A 435 RPM Yellow Jacket winding a lift's string on a 1.5 inch spool
double liftInchesPerTick = GoBilda.yellowJacket(435).spool(1.5, DistanceUnit.INCH).inchesPerTick();

// A REV HD Hex motor with 4:1 and 3:1 UltraPlanetary cartridges, then 15-tooth to 45-tooth sprockets
double wristDegreesPerTick = Rev.hdHex(4, 3).stage(15, 45).degreesPerTick();

// A REV Through Bore encoder on the mechanism's own shaft
double turretDegreesPerTick = Rev.throughBore().degreesPerTick();

// A bare motor's 28-count encoder on a flywheel, for speed in RPM
double flywheelRpmPerTick = Gearing.encoder(28).rpmPerTick();

// Anything else: counts per revolution of the encoder's shaft, then each reduction after it
double otherDegreesPerTick = Gearing.encoder(28).gearbox(19.2).stage(20, 60).degreesPerTick();
```

| Start from | For |
| --- | --- |
| `GoBilda.yellowJacket(rpm)` | A goBILDA Yellow Jacket motor, by its rated speed: 6000, 1620, 1150, 435, 312, 223, 117, 84, 60, 43 or 30 |
| `Rev.hdHex(cartridges...)` | A REV HD Hex motor with UltraPlanetary cartridges, by the ratio printed on each: 3, 4 or 5 |
| `Rev.coreHex()` | A REV Core Hex motor |
| `Rev.throughBore()` | A REV Through Bore encoder, on the shaft it measures |
| `Melonbotics.encoder()`, `AndyMark.hexBore()` | The quadrature output of those encoders |
| `Gearing.encoder(ticksPerRevolution)` | Anything else, by how many ticks it counts per revolution of its own shaft |

| Then add | For |
| --- | --- |
| `.gearbox(reduction)` | A gearbox, by its ratio |
| `.stage(driver, driven)` | A pair of gears, sprockets or pulleys, by tooth count, motor side first |

| End with | For |
| --- | --- |
| `.degreesPerTick()`, `.radiansPerTick()`, `.revolutionsPerTick()` | A mechanism that turns |
| `.rpmPerTick()` | A speed in RPM |
| `.spool(diameter, unit)` or `.wheel(diameter, unit)` | String wound on a spool, or a wheel rolling along |
| `.pulley(teeth, pitch, unit)` | A belt or chain pulling a carriage |
| `.distancePerRevolution(distance, unit)` | Anything else that moves a known distance per turn, such as a leadscrew |

The last three give a length, so finish them with `.inchesPerTick()` or `.distancePerTick(unit)`. `.ticksPerInch()` is handy for checking against a tape measure.

The vendor helpers use the exact gearbox ratios, not the rounded number on the label: a "19.2:1" Yellow Jacket is really 19.2032:1.

## Controllers

A controller turns the gap between target and position into motor power. `PID` is the one for position:

```java
PID liftPid = PID.builder()
        .kP(0.12)                                  // power per inch of error
        .kD(0.004)                                 // damps overshoot
        .kS(0.03).deadband(0.1)                    // a push to overcome friction, switched off within 0.1 in
        .feedforward(Feedforward.constant(0.1))    // constant power that holds the lift up against gravity
        .build();

PID armPid = PID.builder()
        .kP(0.02)
        .feedforward(Feedforward.arm(0.15))        // gravity on an arm: strongest when it's level (0 degrees)
        .derivativeFilter(new LowPassFilter(0.05)) // smooths kD on a noisy sensor
        .build();
```

| Setting | What it does |
| --- | --- |
| `kP` | Power per unit of error. Start with this one |
| `kD` | Pushes against fast movement, which damps overshoot |
| `kI` | Builds up while an error remains, for a mechanism that stops just short. It can add at most `integralLimit` of power, 1 by default |
| `kS` | A fixed push toward the target, to overcome friction. Always set a `deadband` with it, or it flips back and forth at the target |
| `deadband` | Within this distance of the target, only the feedforward is applied. Keep it at or below the control's tolerance |
| `feedforward(...)` | Power from what you know about the mechanism: `Feedforward.constant(kG)` for a lift, `Feedforward.arm(kG)` for an arm measured in degrees with 0 horizontal, or your own `(target, measured) -> power` |
| `derivativeFilter(...)` | Smooths `kD` on a noisy sensor. Give each controller its own filter |

Gains don't depend on how fast the loop runs, because the controller measures time between updates. Every gain also takes a lambda in place of a number, for [live tuning](#live-tuning).

`VelocityPID` is the one for speed. It has `kP`, `kI`, `kD` and `feedforward` as above, and adds `kV`, the power per unit of target speed, which usually does most of the work. Its `kS` is a fixed push in the direction of the target speed, and it has no `deadband`.

## Limits and wrapping

`travel` says how the mechanism is allowed to move:

```java
PositionControl turret = motor.positionControl()
        .unitsPerTick(Rev.throughBore().degreesPerTick())
        .controller(PID.builder().kP(0.01).build())
        .travel(Travel.wrapped(-270, 270))   // cabled: 350 means -10, and it never passes ±270
        .tolerance(1)
        .build();
```

| Travel | For | What happens to a target |
| --- | --- | --- |
| `Travel.free()` | No limits. The default | It's used as given |
| `Travel.clamped(min, max)` | Hard stops, such as an arm or a lift | Outside the range, it's moved to the nearest end |
| `Travel.continuous()` | Something that turns forever, such as a slip-ring turret | It's reached the short way round |
| `Travel.wrapped(min, max)` | Something that turns but has limits, such as a turret with cables | It's reached at the equivalent angle inside the range |

The turning kinds assume degrees. For other units, give the size of a full turn: `Travel.continuous(2 * Math.PI)`.

When two ways round are almost equally good, `continuous` and `wrapped` keep their previous choice unless the other is better by more than 1/36 of a turn (10 degrees), so a noisy sensor can't make the mechanism flip direction. Change the margin with `.hysteresis(margin)`.

## Smooth motion

With a profile, the control doesn't jump to a new target. It moves a setpoint toward it at a limited speed and acceleration, and the controller follows the setpoint:

```java
PositionControl arm = hardware.motor("arm").positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick())
        .controller(PID.builder().kP(0.02).feedforward(Feedforward.arm(0.15)).build())
        .travel(Travel.clamped(-30, 120))    // hard stops: never commanded outside them
        .profile(180, 360)                   // at most 180 degrees/s, speeding up at 360 degrees/s²
        .kV(0.004)                           // power per degree/s of planned speed
        .tolerance(2)
        .build();
```

`kV` and `kA` add power for the speed and acceleration the profile is planning, which helps the mechanism keep up.

## Velocity control

```java
VelocityControl flywheel = hardware.motor("shooter").velocityControl()
        .unitsPerTick(Gearing.encoder(28).rpmPerTick())                               // work in RPM
        .controller(VelocityPID.builder().kP(0.0005).kV(0.00042).kS(0.03).build())
        .maxAcceleration(3000)                                                        // ramp at 3000 RPM per second
        .referenceVoltage(12.5)                                                       // steady as the battery drains
        .tolerance(100)                                                               // within 100 RPM is up to speed
        .build();
```

```java
flywheel.setTarget(3000);               // spin up to 3000 RPM and hold it
if (!flywheel.isBusy()) { }             // up to speed
flywheel.stop();                        // slow to 0 under control
schedule(flywheel.spinUpTo(3000));      // as a command, which finishes once up to speed
```

- `maxAcceleration` ramps changes of target instead of jumping.
- A hub reports speed in steps of 20 ticks per second. On a bare motor's 28-count encoder that's about 43 RPM, so a tolerance tighter than the step may never be met.
- `stop()` slows to 0 under control. `disable()` cuts the power and lets the mechanism coast or brake.
- `spinUpTo(speed)` and `spinDown()` are the [commands](commands.md). Cancelling `spinUpTo` leaves the speed set.

## Battery compensation

`referenceVoltage(volts)` scales a control's output by `volts` divided by the battery voltage, so the mechanism behaves the same however charged the battery is. It works on position and velocity controls. There are two ways to use it:

- **Turn it on before tuning.** Pick any fixed battery voltage from 6 to 20, such as 12, and tune as usual.
- **Add it to gains you've already tuned.** Pass the battery voltage you tuned them at.

It can't add voltage that isn't there: full power on a weak battery is still full power.

## Absolute sensors

An ordinary encoder only knows how far it has turned since it was zeroed. An absolute sensor knows the position at power-on. A control can use both: it starts from the absolute sensor, then steers by the encoder.

```java
AnalogEncoder absolute = Melonbotics.analogEncoder(hub.analog(0));     // the encoder's absolute output
PositionControl arm = hub.motor(1).positionControl()                   // its quadrature output, in motor port 1
        .unitsPerTick(Melonbotics.encoder().degreesPerTick())          // encoder on the arm's shaft
        .absolute(absolute, 1)                                         // one arm degree per encoder degree
        .startNear(45)                                                 // the arm travels -30 to 120, so 45 is its middle
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```

- `absolute(encoder, unitsPerDegree)` gives the absolute encoder and how far the mechanism moves per degree of it.
- `startNear(position)` is the middle of the mechanism's travel. An absolute encoder repeats every turn, so the control takes the reading closest to this.
- Add a time constant, `absolute(encoder, unitsPerDegree, seconds)`, and the control keeps nudging toward the absolute sensor to correct slips. 0.5 to 2 seconds is typical.
- `getAbsoluteDisagreement()` shows how far apart the two sensors were. Near 0 is healthy, a gap that grows as the mechanism moves means one scale is wrong, and sudden jumps are slips.
- `resetPosition` isn't available on such a control. Calibrate the sensor instead:

```java
absolute.setDirection(Direction.REVERSE);   // so it counts the same way as the encoder the control steers by
absolute.setOffset(-37.5);                  // measured once, so the arm's zero reads 0 in every opmode
```

Set both sensors' directions first, so they count the same way. `reset()` on an `AnalogEncoder` only lasts for one opmode run, so for a zero that stays, measure the offset once and write it in the code.

An absolute encoder is only absolute within one turn of its own shaft. If it's geared so that the mechanism can travel further than one encoder turn covers, the power-on position is ambiguous.

A control can also be measured by any other sensor directly. This is how a CR servo gets one:

```java
RevPotentiometer pot = Rev.potentiometer(hardware.analog("armPot"));
PositionControl arm = hardware.crServo("arm").positionControl(pot::getAngle)   // already in degrees
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```

## Several motors on one mechanism

```java
MotorGroup liftMotors = hardware.motors("liftLeft", "liftRight");   // measured by liftLeft's encoder
liftMotors.getMotors().get(1).setDirection(Direction.REVERSE);      // liftRight faces the other way
PositionControl lift = liftMotors.positionControl()
        .unitsPerTick(GoBilda.yellowJacket(435).spool(1.5, DistanceUnit.INCH).inchesPerTick())
        .controller(PID.builder().kP(0.15).feedforward(Feedforward.constant(0.12)).build())
        .tolerance(0.5)
        .build();
```

- Every motor gets the same power. Direction stays on each motor, so reverse the one that faces the other way.
- The group is measured by its first motor's encoder. `.averaged()` averages every motor's encoder instead.
- For a group across two hubs, use `MotorGroup.of(left, right)`. CR servos have `hardware.crServos(...)` and `CRServoGroup.of(...)`.
- Use a group only when the motors are mechanically linked. Two lift towers that aren't linked need a control each, or a shared power lets them drift apart.

## The hub's own loops

A REV hub can run position and velocity loops itself. `hubPositionControl()` and `hubVelocityControl()` use those, with targets still in your units:

```java
HubPositionControl lift = hardware.motor("lift").hubPositionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).spool(38, DistanceUnit.MM).inchesPerTick())
        .tolerance(0.25)
        .maxPower(0.8)
        .build();

HubVelocityControl intake = hardware.motor("intake").hubVelocityControl()
        .unitsPerTick(Rev.coreHex().rpmPerTick())
        .tolerance(10)
        .build();

lift.setTarget(12);                  // inches
schedule(intake.spinUpTo(100));      // RPM
```

| | `positionControl()`, `velocityControl()` | `hubPositionControl()`, `hubVelocityControl()` |
| --- | --- | --- |
| The loop runs | In your opmode's loop | On the hub, however slow your loop gets |
| Profiles, `Feedforward` terms such as gravity, battery compensation | Yes | No. The hub's velocity loop has only its own `kF` |
| Absolute sensors, wrapping travel, motor groups | Yes | No |
| Gains | Yours, in the mechanism's units | The hub's own, in ticks. Left unset, they stay at the SDK's defaults for the configured motor type |
| Fastest speed target | Any | 32,767 ticks per second |

## Rules for every control

- **One control per device.** Building a second one on the same motor throws.
- **Don't also set the power.** The control sets it every loop.
- **Direction comes from the motor.** `motor.setDirection(...)` flips the power and the encoder together.
- **Controls run after commands, every loop, including during INIT.** A target set anywhere in a loop takes effect in that loop.
- **Output is limited to full power**, -1 to 1.
- `disable()` stops driving the mechanism and keeps the target. `enable()` carries on from where the mechanism is now.

## Live tuning

Any gain can be a lambda, which the controller reads every loop. Point it at a static field of a Panels `@Configurable` class and you can change it from a browser while the opmode runs:

```java
@Configurable
public class LiftTuning {
    public static double kP = 0.12;
    public static double kD = 0;
    public static double kG = 0.1;
}
```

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

Keep `@Configurable` classes to plain numbers and booleans. See [Build, deploy and tune](tools.md).

## Controllers and filters on their own

Controllers and filters are ordinary objects, so you can use them without a control:

```java
PID heading = PID.builder().kP(0.02).kD(0.001).continuous().build();   // continuous: 170 to -170 is 20 degrees, not 340
double power = heading.calculate(targetDegrees, currentDegrees);

SlewRateLimiter ramp = new SlewRateLimiter(2, 4);    // 0 to full power in 0.5 s, back to 0 in 0.25 s
motor.setPower(ramp.compute(targetPower));
```

| Filter | What it does |
| --- | --- |
| `LowPassFilter(timeConstantSeconds)` | Smooths a noisy value. Larger is smoother and slower |
| `RollingAverage(samples)` | Averages the last few values |
| `SlewRateLimiter(ratePerSecond)` | Limits how fast a value can change, such as motor power |
