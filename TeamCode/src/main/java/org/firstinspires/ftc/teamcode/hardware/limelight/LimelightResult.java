package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * One frame of Limelight output. Targeting values are only meaningful when {@link #isValid()} is
 * true; the SDK reports zeros otherwise.
 * <p>
 * The SDK keeps returning the last frame forever if the Limelight stops answering. So once a result
 * is older than its age limit ({@link #DEFAULT_MAX_AGE_MS} unless changed with
 * {@link org.firstinspires.ftc.teamcode.hardware.SmartLimelight3A#setMaxResultAgeMs(double)}),
 * it reports nothing: {@link #isValid()} is false, the target lists and bot poses are empty, and
 * Python output is an empty array. Frame details such as {@link #getAgeMs()} stay available.
 * <p>
 * Results come back typed by pipeline: {@link #getFiducials()}, {@link #getColorTargets()},
 * {@link #getDetections()}, {@link #getBarcodes()}, {@link #getClassifications()} and
 * {@link #getPythonOutput()}. {@link #getTargets()} returns the positioned ones from whichever
 * pipeline is running, for code that just needs to aim at something.
 */
public final class LimelightResult {
    /** Results older than this report nothing; matches the SDK's own 250 ms "connected" cut-off. */
    public static final double DEFAULT_MAX_AGE_MS = 250;

    private final LLResult result;
    private final double maxAgeMs;
    private List<Fiducial> fiducials;
    private List<ColorTarget> colorTargets;
    private List<NeuralDetection> detections;
    private List<Barcode> barcodes;
    private List<NeuralClassification> classifications;
    private List<LimelightTarget> targets;

    public LimelightResult(LLResult result) {
        this(result, DEFAULT_MAX_AGE_MS);
    }

    /** @param maxAgeMs how old the result can get, per {@link #getAgeMs()}, before it reports nothing. */
    public LimelightResult(LLResult result, double maxAgeMs) {
        this.result = result;
        this.maxAgeMs = maxAgeMs;
    }

    /** @return the SDK result, for anything not covered here. */
    public LLResult getRaw() {
        return result;
    }

    // ---------------------------------------------------------------------------------------------
    // Frame
    // ---------------------------------------------------------------------------------------------

    /** @return whether the pipeline found a target in this frame, and the frame is still fresh. */
    public boolean isValid() {
        return result.isValid() && isFresh();
    }

    /** @return whether this result is younger than its age limit, whether or not it found a target. */
    public boolean isFresh() {
        return getAgeMs() <= maxAgeMs;
    }

    /**
     * @return roughly how long ago the image was captured, in milliseconds: camera capture and
     * processing latency plus the time since the Control Hub received the result.
     */
    public double getAgeMs() {
        return result.getStaleness() + result.getCaptureLatency() + result.getTargetingLatency();
    }

    public double getCaptureLatencyMs() {
        return result.getCaptureLatency();
    }

    /** @return how long the pipeline took to process the image. */
    public double getTargetingLatencyMs() {
        return result.getTargetingLatency();
    }

    /** @return how long the Control Hub took to parse the result. */
    public double getParseLatencyMs() {
        return result.getParseLatency();
    }

    /**
     * @return the Limelight's own monotonic timestamp for this frame. Compare two results' values
     * to tell whether a new frame has arrived.
     */
    public double getFrameTimestamp() {
        return result.getTimestamp();
    }

    public int getPipelineIndex() {
        return result.getPipelineIndex();
    }

    public String getPipelineType() {
        return result.getPipelineType();
    }

    // ---------------------------------------------------------------------------------------------
    // Primary target (whatever the pipeline ranks first)
    // ---------------------------------------------------------------------------------------------

    /** @return horizontal angle from the crosshair to the primary target, in degrees. */
    public double getTx() {
        return result.getTx();
    }

    /** @return vertical angle from the crosshair to the primary target, in degrees. */
    public double getTy() {
        return result.getTy();
    }

    /** @return like {@link #getTx()}, but measured from the image's principal pixel instead of the crosshair. */
    public double getTxNoCrosshair() {
        return result.getTxNC();
    }

    /** @return like {@link #getTy()}, but measured from the image's principal pixel instead of the crosshair. */
    public double getTyNoCrosshair() {
        return result.getTyNC();
    }

    /** @return primary target area, as a percentage of the image. */
    public double getTa() {
        return result.getTa();
    }

    /** @return image sharpness; only reported while the focus pipeline is enabled. */
    public double getFocusMetric() {
        return result.getFocusMetric();
    }

    // ---------------------------------------------------------------------------------------------
    // Results by pipeline type. Lists keep the Limelight's ordering and are never null.
    // ---------------------------------------------------------------------------------------------

    /** @return every positioned target this frame (tags, color blobs, detections, barcodes). */
    public List<LimelightTarget> getTargets() {
        if (!isFresh()) {
            return Collections.emptyList();
        }
        if (targets == null) {
            List<LimelightTarget> all = new ArrayList<>();
            all.addAll(allFiducials());
            all.addAll(allColorTargets());
            all.addAll(allDetections());
            all.addAll(allBarcodes());
            targets = Collections.unmodifiableList(all);
        }
        return targets;
    }

    /** @return AprilTags, from a fiducial pipeline. */
    public List<Fiducial> getFiducials() {
        return isFresh() ? allFiducials() : Collections.<Fiducial>emptyList();
    }

    /** @return the AprilTag with this ID, if it was seen this frame. */
    public Optional<Fiducial> getFiducial(int id) {
        for (Fiducial fiducial : getFiducials()) {
            if (fiducial.getId() == id) {
                return Optional.of(fiducial);
            }
        }
        return Optional.empty();
    }

    /** @return blobs, from a color pipeline. */
    public List<ColorTarget> getColorTargets() {
        return isFresh() ? allColorTargets() : Collections.<ColorTarget>emptyList();
    }

    /** @return objects, from a neural detector pipeline. */
    public List<NeuralDetection> getDetections() {
        return isFresh() ? allDetections() : Collections.<NeuralDetection>emptyList();
    }

    /** @return detections labelled {@code className}, in the Limelight's order. */
    public List<NeuralDetection> getDetections(String className) {
        List<NeuralDetection> matching = new ArrayList<>();
        for (NeuralDetection detection : getDetections()) {
            if (detection.getClassName().equals(className)) {
                matching.add(detection);
            }
        }
        return Collections.unmodifiableList(matching);
    }

    /** @return codes, from a barcode pipeline. */
    public List<Barcode> getBarcodes() {
        return isFresh() ? allBarcodes() : Collections.<Barcode>emptyList();
    }

    /** @return labels for the whole image, from a neural classifier pipeline. */
    public List<NeuralClassification> getClassifications() {
        if (!isFresh()) {
            return Collections.emptyList();
        }
        if (classifications == null) {
            classifications = wrap(result.getClassifierResults(), NeuralClassification::new);
        }
        return classifications;
    }

    /** @return the classification with the highest confidence, if any. */
    public Optional<NeuralClassification> getTopClassification() {
        NeuralClassification best = null;
        for (NeuralClassification classification : getClassifications()) {
            if (best == null || classification.getConfidence() > best.getConfidence()) {
                best = classification;
            }
        }
        return Optional.ofNullable(best);
    }

    /** @return the numbers a Python SnapScript pipeline published this frame; empty if none. */
    public double[] getPythonOutput() {
        double[] output = isFresh() ? result.getPythonOutput() : null;
        return output == null ? new double[0] : output.clone();
    }

    private List<Fiducial> allFiducials() {
        if (fiducials == null) {
            fiducials = wrap(result.getFiducialResults(), Fiducial::new);
        }
        return fiducials;
    }

    private List<ColorTarget> allColorTargets() {
        if (colorTargets == null) {
            colorTargets = wrap(result.getColorResults(), ColorTarget::new);
        }
        return colorTargets;
    }

    private List<NeuralDetection> allDetections() {
        if (detections == null) {
            detections = wrap(result.getDetectorResults(), NeuralDetection::new);
        }
        return detections;
    }

    private List<Barcode> allBarcodes() {
        if (barcodes == null) {
            barcodes = wrap(result.getBarcodeResults(), Barcode::new);
        }
        return barcodes;
    }

    // ---------------------------------------------------------------------------------------------
    // Localization
    // ---------------------------------------------------------------------------------------------

    /** @return the field-space robot pose from MegaTag1, if any AprilTags were used for it. */
    public Optional<BotPose> getBotPoseMT1() {
        return botPose(result.getBotpose(), result.getStddevMt1());
    }

    /**
     * @return the field-space robot pose from MegaTag2, if any AprilTags were used for it. Only
     * accurate while the robot's yaw is being sent with
     * {@link org.firstinspires.ftc.teamcode.hardware.SmartLimelight3A#setRobotYaw(double)}.
     */
    public Optional<BotPose> getBotPoseMT2() {
        return botPose(result.getBotpose_MT2(), result.getStddevMt2());
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US,
                "valid=%b fresh=%b pipeline=%d (%s) age=%.0fms targets=%d classifications=%d tx=%.2f ty=%.2f ta=%.2f",
                isValid(), isFresh(), getPipelineIndex(), getPipelineType(), getAgeMs(),
                getTargets().size(), getClassifications().size(), getTx(), getTy(), getTa());
    }

    private Optional<BotPose> botPose(Pose3D pose, double[] stddevs) {
        if (!isValid() || result.getBotposeTagCount() == 0 || pose == null) {
            return Optional.empty();
        }
        return Optional.of(new BotPose(
                Pose.from(pose),
                stddevs,
                result.getBotposeTagCount(),
                result.getBotposeSpan(),
                result.getBotposeAvgDist(),
                result.getBotposeAvgArea()));
    }

    private static <S, T> List<T> wrap(List<S> raw, Function<S, T> wrapper) {
        if (raw == null || raw.isEmpty()) {
            return Collections.emptyList();
        }
        List<T> wrapped = new ArrayList<>(raw.size());
        for (S item : raw) {
            wrapped.add(wrapper.apply(item));
        }
        return Collections.unmodifiableList(wrapped);
    }

    /**
     * A field-space robot pose estimate and how much to trust it. More tags, a wider span, and
     * closer tags all mean a better estimate. Distances are in inches, like {@link Pose}.
     */
    public static final class BotPose {
        private final Pose pose;
        private final double[] stddevs = new double[6];
        private final int tagCount;
        private final double tagSpanInches;
        private final double averageTagDistanceInches;
        private final double averageTagArea;

        BotPose(Pose pose, double[] stddevsMetersDegrees, int tagCount, double tagSpanMeters,
                double averageTagDistanceMeters, double averageTagArea) {
            this.pose = pose;
            for (int i = 0; i < stddevs.length; i++) {
                // The Limelight sends x, y, z in meters, then roll, pitch, yaw in degrees.
                if (stddevsMetersDegrees == null || i >= stddevsMetersDegrees.length) {
                    stddevs[i] = Double.NaN;
                } else {
                    stddevs[i] = i < 3 ? DistanceUnit.INCH.fromMeters(stddevsMetersDegrees[i]) : stddevsMetersDegrees[i];
                }
            }
            this.tagCount = tagCount;
            this.tagSpanInches = DistanceUnit.INCH.fromMeters(tagSpanMeters);
            this.averageTagDistanceInches = DistanceUnit.INCH.fromMeters(averageTagDistanceMeters);
            this.averageTagArea = averageTagArea;
        }

        /** @return the robot pose in field space, in inches and degrees. */
        public Pose getPose() {
            return pose;
        }

        /** @return standard deviation of x, in inches; NaN if the Limelight didn't report it. */
        public double getStddevX() {
            return stddevs[0];
        }

        /** @return standard deviation of y, in inches; NaN if the Limelight didn't report it. */
        public double getStddevY() {
            return stddevs[1];
        }

        /** @return standard deviation of z, in inches; NaN if the Limelight didn't report it. */
        public double getStddevZ() {
            return stddevs[2];
        }

        /** @return standard deviation of roll, in degrees; NaN if the Limelight didn't report it. */
        public double getStddevRoll() {
            return stddevs[3];
        }

        /** @return standard deviation of pitch, in degrees; NaN if the Limelight didn't report it. */
        public double getStddevPitch() {
            return stddevs[4];
        }

        /** @return standard deviation of yaw, in degrees; NaN if the Limelight didn't report it. */
        public double getStddevYaw() {
            return stddevs[5];
        }

        public int getTagCount() {
            return tagCount;
        }

        /** @return distance between the furthest-apart tags used, in inches. */
        public double getTagSpan() {
            return tagSpanInches;
        }

        /** @return average distance from the camera to the tags used, in inches. */
        public double getAverageTagDistance() {
            return averageTagDistanceInches;
        }

        /** @return average tag area, as a percentage of the image. */
        public double getAverageTagArea() {
            return averageTagArea;
        }

        @NonNull
        @Override
        public String toString() {
            return String.format(Locale.US, "%s tags=%d avgDist=%.1fin", pose, tagCount, averageTagDistanceInches);
        }
    }
}
