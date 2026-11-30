package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Locale;

/** An AprilTag from a fiducial pipeline. The 3D poses depend on how the pipeline and field map are set up on the Limelight. */
public final class Fiducial extends LimelightTarget {
    private final LLResultTypes.FiducialResult raw;

    Fiducial(LLResultTypes.FiducialResult raw) {
        super(raw.getTargetXDegrees(), raw.getTargetYDegrees(),
                raw.getTargetXDegreesNoCrosshair(), raw.getTargetYDegreesNoCrosshair(),
                raw.getTargetXPixels(), raw.getTargetYPixels(),
                raw.getTargetArea(), raw.getTargetCorners());
        this.raw = raw;
    }

    public LLResultTypes.FiducialResult getRaw() {
        return raw;
    }

    public int getId() {
        return raw.getFiducialId();
    }

    /** @return the tag family, as reported by the Limelight. */
    public String getFamily() {
        return raw.getFamily();
    }

    public double getSkew() {
        return raw.getSkew();
    }

    /** @return where the tag is relative to the camera. */
    public Pose getTargetPoseCameraSpace() {
        return Pose.from(raw.getTargetPoseCameraSpace());
    }

    /** @return where the tag is relative to the robot, using the camera pose configured on the Limelight. */
    public Pose getTargetPoseRobotSpace() {
        return Pose.from(raw.getTargetPoseRobotSpace());
    }

    /** @return the robot's field pose estimated from this tag alone. */
    public Pose getRobotPoseFieldSpace() {
        return Pose.from(raw.getRobotPoseFieldSpace());
    }

    /** @return where the robot is relative to the tag. */
    public Pose getRobotPoseTargetSpace() {
        return Pose.from(raw.getRobotPoseTargetSpace());
    }

    /** @return where the camera is relative to the tag. */
    public Pose getCameraPoseTargetSpace() {
        return Pose.from(raw.getCameraPoseTargetSpace());
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "Fiducial{id=%d tx=%.2f ty=%.2f ta=%.2f}", getId(), getTx(), getTy(), getTa());
    }
}
