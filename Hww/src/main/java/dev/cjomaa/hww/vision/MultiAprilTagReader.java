package dev.cjomaa.hww.vision;

import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import dev.cjomaa.hww.hardware.SmartCamera;
import dev.cjomaa.hww.utilities.Pose;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.stream.Collectors;

/**
 * Reads AprilTags from several webcams at once, each with its own AprilTag processor and
 * VisionPortal. Test several cameras on the robot before relying on them.
 */
public class MultiAprilTagReader {
    private final List<AprilTagProcessor> processors;
    private final List<VisionPortal> portals;

    public MultiAprilTagReader(List<SmartCamera> cameras) {
        processors = new ArrayList<>(cameras.size());
        portals = new ArrayList<>(cameras.size());
        int[] viewIds = VisionPortal.makeMultiPortalView(cameras.size(), VisionPortal.MultiPortalLayout.VERTICAL);
        if (viewIds == null) {
            throw new CancellationException("Stopped while opening the cameras");
        }

        for (int i = 0; i < cameras.size(); i++) {
            SmartCamera camera = cameras.get(i);
            Pose cameraPose = camera.getPose();
            CameraName camName = camera.getRaw();

            processors.add(new AprilTagProcessor.Builder()
                    .setCameraPose(cameraPose.getPosition(), cameraPose.getAngles())
                    .setOutputUnits(DistanceUnit.INCH, AngleUnit.DEGREES)
                    .build()
            );

            portals.add(new VisionPortal.Builder()
                    .setCamera(camName)
                    .setLiveViewContainerId(viewIds[i])
                    .addProcessor(processors.get(i))
                    .setCameraResolution(camera.getResolution())
                    .build()
            );
        }
    }

    public MultiAprilTagReader(SmartCamera... cameras) {
        this(Arrays.asList(cameras));
    }

    public List<Detection> getAllUniqueDetections() {
        List<Detection> out = new ArrayList<>();
        for (int i = 0; i < processors.size(); i++) {
            out.addAll(getDetections(i));
        }

        return out.stream().distinct().collect(Collectors.toList());
    }

    /** @return the first available single-tag field pose in camera order, or an empty optional. */
    public Optional<Pose> getFirstPose() {
        for (int i = 0; i < processors.size(); i++) {
            Optional<Pose> pose = getFirstPose(i);
            if (pose.isPresent()) {
                return pose;
            }
        }
        return Optional.empty();
    }

    /** @return the first single-tag field pose for this camera, or an empty optional for no pose or invalid index. */
    public Optional<Pose> getFirstPose(int cameraNum) {
        if (cameraNum < 0 || cameraNum >= processors.size()) {
            return Optional.empty();
        }
        return Detection.firstPose(getDetections(cameraNum));
    }

    public List<Detection> getDetections(int cameraNum) {
        return processors.get(cameraNum).getDetections().stream().map(Detection::new).collect(Collectors.toList());
    }

    public List<VisionPortal> getPortals() {
        return portals;
    }

    public List<AprilTagProcessor> getProcessors() {
        return processors;
    }
}
