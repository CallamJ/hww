package dev.cjomaa.hww.hardware;

import android.content.Context;
import android.graphics.ImageFormat;
import android.util.Size;
import org.firstinspires.ftc.robotcore.external.function.Consumer;
import org.firstinspires.ftc.robotcore.external.function.Continuation;
import org.firstinspires.ftc.robotcore.external.hardware.camera.BuiltinCameraName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraCharacteristics;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;
import org.firstinspires.ftc.robotcore.internal.camera.delegating.SwitchableCameraName;
import org.firstinspires.ftc.robotcore.internal.system.Deadline;
import dev.cjomaa.hww.utilities.Pose;
import org.firstinspires.ftc.vision.opencv.ImageRegion;

import java.util.function.BiConsumer;

/**
 * A webcam, and where it sits on the robot, for the SDK's vision library. Get one with
 * {@code hardware.camera(name, pose)}, then give it to an
 * {@link dev.cjomaa.hww.vision.AprilTagReader}, or read colors with
 * {@link #asColorSensor()}.
 * <p>
 * The pose is handed to the SDK's AprilTag processor with 90 degrees taken off its pitch, so a
 * pitch of 0 is a level camera (the SDK's own zero is a camera pointing straight up). The SDK
 * sample {@code ConceptAprilTagLocalization} describes the axes that processor expects.
 */
public class SmartCamera extends Device implements CameraName, WrappedDevice<CameraName> {
    private final CameraName cameraName;
    private final Pose pose;
    private final BiConsumer<String, Runnable> onClose;
    private SmartCameraColorSensor colorSensor;
    private ImageRegion colorSensorRegion;

    /**
     * @param cameraName base camera object to operate on.
     * @param name configured name of the camera to create.
     * @param pose pose of the camera relative to the robot. The pitch is adjusted -90 degrees for the processor.
     * @param onClose registers cleanup to run when the opmode ends.
     */
    SmartCamera(CameraName cameraName, String name, Pose pose, BiConsumer<String, Runnable> onClose) {
        super(name);
        this.cameraName = cameraName;
        this.pose = pose.plusPitch(-90);
        this.onClose = onClose;
    }

    @Override
    public CameraName getRaw() {
        return cameraName;
    }

    public Position getPosition() {
        return pose.getPosition();
    }

    public YawPitchRollAngles getAngles() {
        return pose.getAngles();
    }

    public Pose getPose() {
        return pose;
    }

    /**
     * @return this camera's color sensor, reading the predominant color in the middle of the image.
     * The first call starts a VisionPortal; later calls return the same sensor.
     */
    public SmartCameraColorSensor asColorSensor() {
        return colorSensor != null ? colorSensor : asColorSensor(null);
    }

    /**
     * @return this camera's color sensor, reading the predominant color inside {@code roi}. The first
     * call starts a VisionPortal; later calls must pass the same region object and get the same sensor.
     * @throws IllegalStateException if the sensor was already created with a different region.
     */
    public SmartCameraColorSensor asColorSensor(ImageRegion roi) {
        if (colorSensor == null) {
            colorSensor = roi == null ? new SmartCameraColorSensor(this) : new SmartCameraColorSensor(this, roi);
            colorSensorRegion = roi;
            onClose.accept(getName() + " color sensor", colorSensor::close);
        } else if (roi != colorSensorRegion) {
            throw new IllegalStateException(getName() + " already has a color sensor with a different region."
                    + " A camera can only run one; create it once and share it.");
        }
        return colorSensor;
    }

    public Size getResolution() {
        org.firstinspires.ftc.robotcore.external.android.util.Size ftcSize = getRaw().getCameraCharacteristics()
                .getDefaultSize(ImageFormat.YUY2);
        return new Size(ftcSize.getWidth(), ftcSize.getHeight());
    }

    /**
     * Returns whether or not this name is that of a webcam. If true, then the
     * {@link CameraName} can be cast to a {@link WebcamName}.
     *
     * @return whether or not this name is that of a webcam
     * @see WebcamName
     */
    @Override
    public boolean isWebcam() {
        return getRaw().isWebcam();
    }

    /**
     * Returns whether or not this name is that of a builtin phone camera. If true, then the
     * {@link CameraName} can be cast to a {@link BuiltinCameraName}.
     *
     * @return whether or not this name is that of a builtin phone camera
     * @see BuiltinCameraName
     */
    @Override
    public boolean isCameraDirection() {
        return getRaw().isCameraDirection();
    }

    /**
     * Returns whether this name is one representing the ability to switch amongst a
     * series of member cameras. If true, then the receiver can be cast to a
     * {@link SwitchableCameraName}.
     *
     * @return whether this is a {@link SwitchableCameraName}
     */
    @Override
    public boolean isSwitchable() {
        return getRaw().isSwitchable();
    }

    /**
     * Returns whether or not this name represents that of an unknown or indeterminate camera.
     *
     * @return whether or not this name represents that of an unknown or indeterminate camera
     */
    @Override
    public boolean isUnknown() {
        return getRaw().isUnknown();
    }

    /**
     * Requests from the user permission to use the camera if same has not already been granted.
     * This may take a long time, as interaction with the user may be necessary. When the outcome
     * is known, the reportResult continuation is called with the result. The report may occur either
     * before or after the call to {@link #asyncRequestCameraPermission} has itself returned. The report will
     * be delivered using the indicated {@link Continuation}
     *
     * @param context      the context in which the permission request should run
     * @param deadline     the time by which the request must be honored or given up as ungranted.
     *                     If this {@link Deadline} is cancelled while the request is outstanding,
     *                     then the permission request will be aborted and false reported as
     *                     the result of the request.
     * @param continuation the dispatcher used to deliver results of the permission request
     * @throws IllegalArgumentException if the cameraName does not match any known camera device.
     * @see #requestCameraPermission
     * @noinspection JavadocDeclaration
     */
    @Override
    public void asyncRequestCameraPermission(Context context, Deadline deadline,
                                             Continuation<? extends Consumer<Boolean>> continuation) {
        getRaw().asyncRequestCameraPermission(context, deadline, continuation);
    }

    /**
     * Requests from the user permission to use the camera if same has not already been granted.
     * This may take a long time, as interaction with the user may be necessary. The call is made
     * synchronously: the calling thread blocks until an answer is obtained.
     *
     * @param deadline the time by which the request must be honored or given up as ungranted
     * @return whether or not permission to use the camera has been granted.
     * @see #asyncRequestCameraPermission
     */
    @Override
    public boolean requestCameraPermission(Deadline deadline) {
        return getRaw().requestCameraPermission(deadline);
    }

    /**
     * <p>Query the capabilities of a camera device. These capabilities are
     * immutable for a given camera.</p>
     *
     * @return The properties of the given camera. A degenerate empty set of properties is returned on error.
     */
    @Override
    public CameraCharacteristics getCameraCharacteristics() {
        return getRaw().getCameraCharacteristics();
    }
}
