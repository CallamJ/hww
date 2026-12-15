# What persists between opmodes

HWW constructs a new robot at every INIT. Device readings and saved values can outlive an opmode.

## What starts fresh

Each INIT creates a new robot, mechanisms, controls, display and scheduler. Commands end at STOP. Software zeros set by `motor.resetEncoder()`, `encoder.reset()` and `control.resetPosition(...)` belong to one run.

## What carries over

| State | Lifetime |
| --- | --- |
| Match snapshot | By default, until the next user INIT or 30 seconds after the last sample, whichever comes first |
| Hub encoder count | Until hub power loss or a hub count reset |
| Sensor state, such as Pinpoint position | Depends on the sensor, its power and the initialization settings |
| Static fields | Can survive until the app restarts or code reloads |
| [PersistentStorage](../guides/persistent-storage.md) | Across opmodes, app restarts and power cycles until removed or app data is cleared |

## Encoder zeros

Retain the motor alongside its control in the robot class. If the mechanism starts at a known zero, reset the hub count once in autonomous.

```java
@Override
protected void onInitialize() {
    robot.liftMotor.resetHubCount();   // Reset in autonomous with the lift fully lowered.
}
```

A reset in the robot constructor runs in every opmode. A motor reset changes the measurement while retaining the control's numeric target. For an active control, calibrate with [resetPosition](../reference/position-control.md#resetposition). A control with an [absolute sensor](../concepts/absolute-sensors.md) aligns from its first reading.

## The robot's position

Without a restored pose or `startPose()`, initialization depends on the localizer. The supplied Pinpoint settings recalibrate the IMU and preserve position. Set a known pose with `startPose()` or `robot.setPose(...)`. To correct heading alone, face the driver-forward direction and call [resetHeading](../reference/pedro-drive.md#resetheading).

## Static fields

A static field can retain a previous run's data. Prefer instance fields for per-run state. See [Persistent settings](../guides/persistent-storage.md) for long-lived data.

## Saving values

Use [PersistentStorage](../guides/persistent-storage.md) for settings that must survive a restart. It has no automatic match, alliance or freshness checks.

[Transfer a match snapshot](../between-opmodes.md)
