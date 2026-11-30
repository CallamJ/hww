package org.firstinspires.ftc.teamcode.hardware.limelight;

import androidx.annotation.NonNull;

import java.util.Locale;

/** A point in the Limelight's camera image, in pixels. */
public final class PixelPoint {
    private final double x;
    private final double y;

    public PixelPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "(%.1f, %.1f)", x, y);
    }
}
