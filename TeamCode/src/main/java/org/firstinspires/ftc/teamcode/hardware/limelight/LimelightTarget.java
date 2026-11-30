package org.firstinspires.ftc.teamcode.hardware.limelight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Something the Limelight found at a position in the image: an AprilTag, a color blob, a neural
 * detection, or a barcode. {@link LimelightResult#getTargets()} returns these for whichever
 * pipeline is running, so aiming code doesn't need to know the pipeline type.
 */
public abstract class LimelightTarget {
    private final double tx;
    private final double ty;
    private final double txNoCrosshair;
    private final double tyNoCrosshair;
    private final double xPixels;
    private final double yPixels;
    private final double area;
    private final List<PixelPoint> corners;

    LimelightTarget(double tx, double ty, double txNoCrosshair, double tyNoCrosshair,
                    double xPixels, double yPixels, double area, List<List<Double>> corners) {
        this.tx = tx;
        this.ty = ty;
        this.txNoCrosshair = txNoCrosshair;
        this.tyNoCrosshair = tyNoCrosshair;
        this.xPixels = xPixels;
        this.yPixels = yPixels;
        this.area = area;
        this.corners = toPoints(corners);
    }

    /** @return horizontal angle from the crosshair to the target ("tx"), in degrees. */
    public double getTx() {
        return tx;
    }

    /** @return vertical angle from the crosshair to the target ("ty"), in degrees. */
    public double getTy() {
        return ty;
    }

    /** @return like {@link #getTx()}, but measured from the image's principal pixel instead of the crosshair. */
    public double getTxNoCrosshair() {
        return txNoCrosshair;
    }

    /** @return like {@link #getTy()}, but measured from the image's principal pixel instead of the crosshair. */
    public double getTyNoCrosshair() {
        return tyNoCrosshair;
    }

    /** @return target centre x in image pixels. */
    public double getXPixels() {
        return xPixels;
    }

    /** @return target centre y in image pixels. */
    public double getYPixels() {
        return yPixels;
    }

    /** @return target area, as a percentage of the image. */
    public double getTa() {
        return area;
    }

    /** @return the target's corners in image pixels; empty if the pipeline doesn't send corners. */
    public List<PixelPoint> getCorners() {
        return corners;
    }

    /** The SDK sends corners as [x, y] lists; skip any that are malformed. */
    private static List<PixelPoint> toPoints(List<List<Double>> raw) {
        if (raw == null || raw.isEmpty()) {
            return Collections.emptyList();
        }
        List<PixelPoint> points = new ArrayList<>(raw.size());
        for (List<Double> corner : raw) {
            if (corner != null && corner.size() >= 2 && corner.get(0) != null && corner.get(1) != null) {
                points.add(new PixelPoint(corner.get(0), corner.get(1)));
            }
        }
        return Collections.unmodifiableList(points);
    }
}
