# Driving and paths

## An autonomous drives or aims from the wrong place

Check the start pose, alliance and timing of each measurement. If a later step uses the pose from routine construction, [defer its creation](../guides/compose-commands.md#read-a-value-when-a-step-starts).

## A path doesn't stop at a waypoint

Pedro follows a compound path through its intermediate waypoints. To stop at a waypoint, [end one path there and schedule another](../driving.md#paths).

## Blue drives to red's side of the field

The path is missing `fromRed()`, or `fieldSymmetry()` is the wrong one for this field. See [Poses and the field](../poses.md#mapping-between-alliances).

## Field-centric drives in the wrong direction

Test robot-centric inputs first. If those are correct, verify `redDriverHeading()` and `fieldSymmetry()`. Point the robot away from the drivers and [reset the heading](../guides/driver-control.md#heading-and-alliance).

[All troubleshooting topics](../troubleshooting.md)
