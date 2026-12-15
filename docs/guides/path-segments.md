# Choose path geometry, heading and speed

Each segment can have its own heading and speed. Add a rule immediately after the segment it affects.

The examples use [named poses](../driving.md#chain-segments) in inches and degrees.

## Segments

```java
Command line = robot.drive.lineTo(SCORE);
Command curve = robot.drive.curveTo(SCORE, CONTROL);
Command through = robot.drive.curveThrough(PICKUP, SCORE);
```

| Method | Geometry |
| --- | --- |
| `lineTo(end)` | Straight line to the endpoint |
| `curveTo(end, control, more...)` | Bézier with the endpoint first and control points in travel order. Control points shape the curve and can lie off it. |
| `curveThrough(a, b, more...)` | One Bézier through the listed points, ending at the last point. Large point counts can produce wide excursions. |

Only the final point of each segment supplies a heading. Other points contribute position only.

## Heading

The default heading interpolates along the short arc from the starting heading to the waypoint heading. Apply one of the following rules immediately after a segment to change that segment alone.

| Rule | Result |
| --- | --- |
| `tangent()` | Face the direction of travel |
| `backwards()` | Face opposite the direction of travel. On curves the alignment can be approximate between endpoints. |
| `keepHeading()` | Maintain the segment's initial heading |
| `facing(point)` | Turn toward a fixed field point |
| `turnWithin(fraction)` | Complete interpolation to the waypoint heading by the specified fraction of the curve parameter |

Only `turnWithin` uses the waypoint heading among these rules. Its argument must be greater than zero and at most 1.

## Speed

```java
Command slowAllTheWay = robot.drive.maxSpeed(20).lineTo(PICKUP).lineTo(SCORE);
Command slowAtTheEnd = robot.drive.lineTo(PICKUP).lineTo(SCORE).maxSpeed(20);
```

`maxSpeed` limits speed in inches per second and requires Foresight. Before the first segment it sets a path-wide limit. After a segment it overrides the limit for that segment. The limit ends when the path ends.

## Both alliances

[DrivePath.Start](../reference/drive-path-start.md) maps waypoints, control points and facing points with the robot's [field symmetry](../poses.md#mapping-between-alliances). Select `fromRed()` for red coordinates or `fromBlue()` for blue. The live starting pose remains unchanged. Omit both to use every coordinate as written.

<details markdown="1">
<summary>Short or invalid segments</summary>

Leading segments shorter than 0.5 inches are skipped. If none remain, the robot turns in place using the last segment's heading. `keepHeading`, `tangent` and `backwards` retain the current heading in this case. `facing` turns toward the specified point.

Construction fails for a subsequent segment shorter than 0.5 inches, a repeated speed or heading rule on one segment, or edits after the path's first start. A finished path can run again from a new pose.

</details>
