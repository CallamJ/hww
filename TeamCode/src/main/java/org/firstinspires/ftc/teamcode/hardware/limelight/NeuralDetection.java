package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;
import com.qualcomm.hardware.limelightvision.LLResultTypes;

import java.util.Locale;

/** An object found by a neural detector pipeline. */
public final class NeuralDetection extends LimelightTarget {
    private final LLResultTypes.DetectorResult raw;

    NeuralDetection(LLResultTypes.DetectorResult raw) {
        super(raw.getTargetXDegrees(), raw.getTargetYDegrees(),
                raw.getTargetXDegreesNoCrosshair(), raw.getTargetYDegreesNoCrosshair(),
                raw.getTargetXPixels(), raw.getTargetYPixels(),
                raw.getTargetArea(), raw.getTargetCorners());
        this.raw = raw;
    }

    public LLResultTypes.DetectorResult getRaw() {
        return raw;
    }

    /** @return the label from the model's labels file. */
    public String getClassName() {
        return raw.getClassName();
    }

    public int getClassId() {
        return raw.getClassId();
    }

    /** @return the model's confidence in this detection. */
    public double getConfidence() {
        return raw.getConfidence();
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "NeuralDetection{%s conf=%.2f tx=%.2f ty=%.2f ta=%.2f}",
                getClassName(), getConfidence(), getTx(), getTy(), getTa());
    }
}
