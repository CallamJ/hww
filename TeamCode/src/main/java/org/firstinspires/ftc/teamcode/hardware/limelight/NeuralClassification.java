package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;
import com.qualcomm.hardware.limelightvision.LLResultTypes;

import java.util.Locale;

/**
 * A label from a neural classifier pipeline. It describes the whole image, so unlike the other
 * result types it has no position.
 */
public final class NeuralClassification {
    private final LLResultTypes.ClassifierResult raw;

    NeuralClassification(LLResultTypes.ClassifierResult raw) {
        this.raw = raw;
    }

    public LLResultTypes.ClassifierResult getRaw() {
        return raw;
    }

    /** @return the label from the model's labels file. */
    public String getClassName() {
        return raw.getClassName();
    }

    public int getClassId() {
        return raw.getClassId();
    }

    public double getConfidence() {
        return raw.getConfidence();
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "NeuralClassification{%s conf=%.2f}", getClassName(), getConfidence());
    }
}
