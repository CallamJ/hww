package org.firstinspires.ftc.teamcode.hardware;

import androidx.annotation.NonNull;

import java.util.Locale;

/** A color as hue (0-360 degrees), saturation (0-1) and value/brightness (0-1). */
public final class Hsv {
    private final float hue;
    private final float saturation;
    private final float value;

    public Hsv(float hue, float saturation, float value) {
        this.hue = hue;
        this.saturation = saturation;
        this.value = value;
    }

    /** @return hue in degrees, 0-360. */
    public float getHue() {
        return hue;
    }

    /** @return saturation, 0-1. */
    public float getSaturation() {
        return saturation;
    }

    /** @return value (brightness), 0-1. */
    public float getValue() {
        return value;
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "Hsv(%.1f, %.2f, %.2f)", hue, saturation, value);
    }
}
