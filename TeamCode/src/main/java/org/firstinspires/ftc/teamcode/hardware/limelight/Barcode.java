package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;
import com.qualcomm.hardware.limelightvision.LLResultTypes;

import java.util.Locale;

/** A barcode or QR code found by a barcode pipeline. */
public final class Barcode extends LimelightTarget {
    private final LLResultTypes.BarcodeResult raw;

    Barcode(LLResultTypes.BarcodeResult raw) {
        super(raw.getTargetXDegrees(), raw.getTargetYDegrees(),
                raw.getTargetXDegreesNoCrosshair(), raw.getTargetYDegreesNoCrosshair(),
                raw.getTargetXPixels(), raw.getTargetYPixels(),
                raw.getTargetArea(), raw.getTargetCorners());
        this.raw = raw;
    }

    public LLResultTypes.BarcodeResult getRaw() {
        return raw;
    }

    /** @return the barcode format, as reported by the Limelight. */
    public String getFamily() {
        return raw.getFamily();
    }

    /** @return the decoded contents. */
    public String getData() {
        return raw.getData();
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "Barcode{%s \"%s\" tx=%.2f ty=%.2f}", getFamily(), getData(), getTx(), getTy());
    }
}
