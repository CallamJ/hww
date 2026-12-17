# Detection

`dev.cjomaa.hww.vision.Detection`

One SDK webcam observation of a single AprilTag or a cluster.

## Construction and methods

### Constructor

`Detection(AprilTagDetection aprilTagDetection)`

Wraps an SDK `AprilTagSingleDetection` or `AprilTagClusterDetection`.

### isCluster

`boolean isCluster()`

Returns true for a cluster. Use [getName()](#getname) to identify it.

### getRaw

`AprilTagDetection getRaw()`

Returns the original SDK detection. Its `ftcPose` describes the target relative to the camera when the SDK can estimate it.

### hasFieldPose

`boolean hasFieldPose()`

Returns true for a single tag with an SDK robot pose. HWW excludes clusters from field localization because BIOBUZZ targets move.

### getRobotPose

`Pose getRobotPose()`

Throws `IllegalStateException` when [hasFieldPose()](#hasfieldpose) is false. Otherwise, converts the SDK estimate to [Pose](pose.md) and adds 180° to yaw. Verify this correction at a known field position before relying on it.

### getName

`String getName()`

Returns the tag or cluster name. A single tag without metadata uses `Tag ` followed by its ID.

### getId

`int getId()`

Returns the numeric ID for a single tag, including unknown tags. All clusters return `-1`.

### equals

`boolean equals(Object obj)`

Compares single tags by ID and clusters by name. A single tag and a cluster are always distinct.

### hashCode

`int hashCode()`

Hashes the tag ID or cluster name using the same identity as [equals](#equals).

### toString

`String toString()`

Formats the robot's x, y and yaw to two decimals when a field pose is available. Otherwise, returns the target name.

## Related pages

[Read webcam AprilTags and color](../guides/webcam.md) · [Class index](README.md) · [Method index](methods.md)
