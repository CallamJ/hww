package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Locale;

/** A blob from a color pipeline. The 3D poses are only meaningful if the pipeline is set up for 3D. */
public final class ColorTarget extends LimelightTarget {
    private final LLResultTypes.ColorResult raw;

    ColorTarget(LLResultTypes.ColorResult raw) {
        super(raw.getTargetXDegrees(), raw.getTargetYDegrees(),
                raw.getTargetXDegreesNoCrosshair(), raw.getTargetYDegreesNoCrosshair(),
                raw.getTargetXPixels(), raw.getTargetYPixels(),
                raw.getTargetArea(), raw.getTargetCorners());
        this.raw = raw;
    }

    public LLResultTypes.ColorResult getRaw() {
        return raw;
    }

    public Pose getTargetPoseCameraSpace() {
        return Pose.from(raw.getTargetPoseCameraSpace());
    }

    public Pose getTargetPoseRobotSpace() {
        return Pose.from(raw.getTargetPoseRobotSpace());
    }

    public Pose getRobotPoseFieldSpace() {
        return Pose.from(raw.getRobotPoseFieldSpace());
    }

    public Pose getRobotPoseTargetSpace() {
        return Pose.from(raw.getRobotPoseTargetSpace());
    }

    public Pose getCameraPoseTargetSpace() {
        return Pose.from(raw.getCameraPoseTargetSpace());
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "ColorTarget{tx=%.2f ty=%.2f ta=%.2f}", getTx(), getTy(), getTa());
    }
}
