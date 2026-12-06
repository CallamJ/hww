package org.firstinspires.ftc.teamcode.vision;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import org.firstinspires.ftc.teamcode.utilities.Pose;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;

import java.util.Locale;

/**
 * An AprilTag observation with the tag's ID, name, and estimated robot pose on the field.
 */
public class Detection {
    AprilTagDetection tagDetection;

    public Detection(AprilTagDetection aprilTagDetection) {
        this.tagDetection = aprilTagDetection;
    }

    /**
     * HWW adds 180° to the SDK robot yaw. This correction still needs verification on the robot
     * with a known field heading and the configured camera mounting pose.
     *
     * @return the robot's field pose in inches and degrees. Requires an SDK detection with a robot pose.
     */
    public Pose getRobotPose(){
        // Turned 180 degrees from the AprilTag library's robotPose. This used to happen inside
        // Pose.from(Pose3D), which now converts faithfully. It may have been compensating for the
        // old bug that zeroed SmartCamera's pitch; re-check it on the robot before trusting webcam poses.
        return Pose.from(tagDetection.robotPose).plusYaw(180);
    }

    public String getName(){
        return tagDetection.metadata.name;
    }

    public int getId(){
        return tagDetection.metadata.id;
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if(this == obj)
            return true;

        if(obj instanceof Detection){
            return ((Detection) obj).getId() == getId();
        }

        return false;
    }

    @NonNull
    @Override
    public String toString() {
        Pose pose = getRobotPose();
        return String.format(Locale.ROOT, "(x:%.2f, y:%.2f) yaw:%.2f", pose.x(), pose.y(), pose.yaw());
    }
}
