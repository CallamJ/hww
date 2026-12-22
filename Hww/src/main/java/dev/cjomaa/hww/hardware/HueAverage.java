package dev.cjomaa.hww.hardware;

import dev.cjomaa.hww.hardware.filters.DataFilter;
import dev.cjomaa.hww.hardware.filters.RollingAverage;

/**
 * Averages the last few hues as directions around the color wheel. A plain average of two reds, 358° and 2°, is
 * 180°, which is cyan.
 */
final class HueAverage implements DataFilter {
    private final RollingAverage sin;
    private final RollingAverage cos;

    HueAverage(int window) {
        sin = new RollingAverage(window);
        cos = new RollingAverage(window);
    }

    /** @return the average hue in degrees, from 0 to 360 */
    @Override
    public double compute(double hue) {
        double radians = Math.toRadians(hue);
        double average = Math.toDegrees(
                Math.atan2(sin.compute(Math.sin(radians)), cos.compute(Math.cos(radians))));
        return average < 0 ? average + 360 : average;
    }

    @Override
    public void reset() {
        sin.reset();
        cos.reset();
    }
}
