package org.firstinspires.ftc.teamcode.utilities;

/**
 * How one alliance's half of the field maps onto the other's. Every FTC field so far has been one
 * of these. Give your season's to the robot once ({@code Robot.fieldSymmetry()}), write each pose
 * for one alliance, and {@code robot.fromRed(pose)} gives this run's version of it.
 * <p>
 * Coordinates are FTC field coordinates, with the origin at the centre of the field, the same as
 * the AprilTag and Limelight field poses. Only x, y and heading change; z, pitch, roll and the
 * acquisition time are kept. Each one is its own inverse: applying it twice gives the pose back,
 * so it maps red to blue and blue to red alike.
 */
public enum FieldSymmetry {
    /** Turned half a turn about the field centre: (x, y, heading) becomes (-x, -y, heading + 180). */
    ROTATIONAL {
        @Override
        public Pose apply(Pose pose) {
            return pose.mapped(-pose.x(), -pose.y(), pose.heading() + 180);
        }
    },
    /** Mirrored across the line x = 0: (x, y, heading) becomes (-x, y, 180 - heading). */
    MIRROR_X {
        @Override
        public Pose apply(Pose pose) {
            return pose.mapped(-pose.x(), pose.y(), 180 - pose.heading());
        }
    },
    /** Mirrored across the line y = 0: (x, y, heading) becomes (x, -y, -heading). */
    MIRROR_Y {
        @Override
        public Pose apply(Pose pose) {
            return pose.mapped(pose.x(), -pose.y(), -pose.heading());
        }
    };

    /** @return where {@code pose} is on the other alliance's half of the field. */
    public abstract Pose apply(Pose pose);
}
