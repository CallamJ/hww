# FieldSymmetry

`org.firstinspires.ftc.teamcode.utilities.FieldSymmetry`

Describes the field transformation used by [Robot](robot.md) to map between alliances. Select one value in `fieldSymmetry()`.

| Value | New x | New y | New heading |
| --- | --- | --- | --- |
| `ROTATIONAL` | −x | −y | heading + 180° |
| `MIRROR_X` | −x | y | 180° − heading |
| `MIRROR_Y` | x | −y | −heading |

### apply

`Pose apply(Pose pose)`

Returns the mapped pose about the field center. Height, pitch and roll are preserved.

## Related pages

[Mapping between alliances](../poses.md#mapping-between-alliances) · [Class index](README.md) · [Method index](methods.md)
