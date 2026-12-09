# Vision

HWW wraps two kinds of camera: the Limelight 3A, and a USB webcam reading AprilTags through the SDK's vision library.

## Limelight

### Getting one

```java
SmartLimelight3A limelight = hardware.limelight("limelight");    // by robot configuration name
SmartLimelight3A usb = hardware.limelight();                     // or the one plugged in over USB, no configuration
SmartLimelight3A byAddress = hardware.limelightAt("172.29.0.1"); // or by address

limelight.switchPipeline(0);     // never blocks: applied as soon as the Limelight answers
```

None of these wait for the camera. A Limelight takes a while to boot, and until it answers it simply reports no results, then starts working by itself. An unplugged or slow camera never stops your opmode. `switchPipeline` works the same way: it's applied when the Limelight answers, and again if the Limelight reboots.

Two things do stop it. `hardware.limelight(name)` throws if that name isn't in the robot configuration. And `hardware.limelight()` throws if more than one Limelight is already connected when you call it. If a second one appears later, it logs a warning and reports no results. With two Limelights, use `limelightAt(address)`.

### Results

```java
LimelightResult result = limelight.getResult();      // this loop's result; never null
if (result.isValid()) {                              // a target was found, and the frame is fresh
    double tx = result.getTx();                      // degrees left or right of the crosshair
    double ty = result.getTy();
    double area = result.getTa();                    // percent of the image
}
```

- `getResult()` gives the same result for the whole loop.
- `isValid()` is false when the pipeline found nothing, and also when the result is stale. Once a result is more than 250 ms old, its target lists, pose estimates and Python output are empty. Change the limit with `setMaxResultAgeMs(...)`.
- Check `isValid()` before using `getTx()`, `getTy()` or `getTa()`. On a stale result they still hold the last frame's numbers.
- `getAgeMs()` is roughly how long ago the image was taken.

### Targets

```java
for (LimelightTarget target : result.getTargets()) { }               // whatever the pipeline found
for (Fiducial tag : result.getFiducials()) {                         // AprilTags
    int id = tag.getId();
    Pose tagFromRobot = tag.getTargetPoseRobotSpace();
}
Optional<Fiducial> goalTag = result.getFiducial(20);                 // one tag by ID, if it's in view
for (NeuralDetection sample : result.getDetections("sample")) { }    // neural detections by label
```

| Pipeline | Methods | Each one is a |
| --- | --- | --- |
| Any that finds positions | `getTargets()` | `LimelightTarget`, for code that only needs to aim at something. Classifier and Python pipelines have none |
| AprilTag | `getFiducials()`, `getFiducial(id)` | `Fiducial`, with the tag's ID and poses |
| Color | `getColorTargets()` | `ColorTarget` |
| Neural detector | `getDetections()`, `getDetections(label)` | `NeuralDetection`, with a label and confidence |
| Neural classifier | `getClassifications()`, `getTopClassification()` | `NeuralClassification` |
| Barcode | `getBarcodes()` | `Barcode`, with the decoded text |
| Python | `getPythonOutput()` | The numbers your script published |

Every target with a position has `getTx()`, `getTy()`, `getTa()`, its pixel position and its corners.

### The robot's position from AprilTags

```java
limelight.setRobotYaw(robot.getPose());      // every loop, so MegaTag2 knows which way the robot faces
result.getBotPoseMT2().ifPresent(estimate -> {
    Pose fieldPose = estimate.getPose();     // inches and degrees
    int tags = estimate.getTagCount();       // more tags, and closer ones, mean a better estimate
    display.put("Limelight pose", fieldPose);
});
```

- `getBotPoseMT2()` is MegaTag2, which needs the robot's heading sent every loop with `setRobotYaw(...)`. `getBotPoseMT1()` is MegaTag1, which doesn't.
- The heading you send has to be in the same field frame as the Limelight's field map. That means the robot needs a correct pose first: a start pose in field coordinates.
- An estimate comes with ways to judge it: `getTagCount()`, `getTagSpan()`, `getAverageTagDistance()` and standard deviations.
- Poses are HWW [poses](poses.md), in inches and degrees. Rely on the position and the heading. The tilt angles of Limelight poses haven't been checked against HWW's convention yet.
- The field map and the camera's position on the robot are set up on the Limelight itself.

### New frames and connection

```java
if (limelight.isNewFrame()) { }              // this loop's result is a frame the last loop didn't have
if (!limelight.isConnected()) { }            // nothing has arrived in the last 250 ms
```

### Calls that take time

Most methods return at once. The ones documented as a **network call**, such as `reloadPipeline()`, `captureSnapshot(...)`, the uploads and `fetchStatus()`, wait for the Limelight to answer, so keep them out of code that runs every loop. `waitUntilConnected(timeout, unit)` waits on purpose, which suits a test opmode.

## Webcam AprilTags

```java
Pose cameraOnRobot = new Pose(0, 6, 8, 0, 0, 0);     // x, y, z in inches, then yaw, pitch, roll; see the axes below
SmartCamera camera = hardware.camera("Webcam 1", cameraOnRobot);
AprilTagReader tags = new AprilTagReader(camera);

for (Detection tag : tags.getDetections()) {
    int id = tag.getId();
    Pose robotOnField = tag.getRobotPose();
}
Optional<Pose> firstPose = tags.getFirstPose();      // the robot's pose from the first tag seen, if any
```

- `hardware.camera(name, pose)` takes where the camera sits on the robot. This pose is the one place HWW doesn't use its own robot axes. It goes to the SDK's AprilTag processor, whose sample opmode `ConceptAprilTagLocalization` describes the axes it expects: typically x to the robot's right, y forward and z up, with a yaw of 0 for a camera facing forward. HWW changes one thing: it takes 90 degrees off the pitch, so a pitch of 0 means a level camera.
- `getRobotPose()` is the robot's field pose in inches and degrees. HWW adds 180 degrees to the SDK's heading here, and that correction hasn't been confirmed on a robot yet. Check a webcam pose against a known spot on the field before you rely on it.
- Only the field's own tags are safe in view. For a tag that isn't in the SDK's tag library, `getId()`, `getName()` and `getRobotPose()` throw, and so does `getFirstPose()` if that tag is the first one seen.
- `MultiAprilTagReader` reads several cameras at once, with `getAllUniqueDetections()` and `getFirstPose()`. Its source carries an unresolved note that setting up the multi-camera preview failed, so test it on your robot before you rely on it.

A camera can also act as a color sensor:

```java
Hsv color = camera.asColorSensor().getHsv();         // the main color in the middle of the image
```

`asColorSensor(region)` reads a part of the image instead of the middle.
