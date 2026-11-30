package org.firstinspires.ftc.teamcode.hardware;

import android.graphics.Color;
import com.qualcomm.robotcore.hardware.DistanceSensor;
import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;
import org.firstinspires.ftc.teamcode.hardware.filters.DataFilter;
import org.firstinspires.ftc.teamcode.hardware.filters.RollingAverage;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

/**
 * A color sensor whose colors, HSV and distance are cached once per loop.
 * <p>
 * The gain stays at the driver's default until {@link #setGain(float)} is called.
 */
public class SmartColorSensor extends Device implements NormalizedColorSensor, WrappedDevice<NormalizedColorSensor> {
    private final NormalizedColorSensor colorSensor;
    private final HardwareCache<NormalizedRGBA> colorCache;
    private final HardwareCache<Hsv> hsvCache;
    private final HardwareCache<Double> distanceCacheMm;
    private DataFilter hueFilter = DataFilter.NONE;
    private DataFilter saturationFilter = DataFilter.NONE;
    private DataFilter valueFilter = DataFilter.NONE;

    SmartColorSensor(NormalizedColorSensor colorSensor, String name) {
        super(name);
        this.colorSensor = colorSensor;
        this.colorCache = cache(colorSensor::getNormalizedColors);
        this.hsvCache = cache(this::computeHsv);
        this.distanceCacheMm = colorSensor instanceof DistanceSensor
                ? cache(() -> ((DistanceSensor) colorSensor).getDistance(DistanceUnit.MM))
                : null;
    }

    @Override
    public NormalizedColorSensor getRaw() {
        return colorSensor;
    }

    /** @return the current color as HSV, after any HSV filters. */
    public Hsv getHsv() {
        return hsvCache.read();
    }

    /**
     * Smooths HSV readings. Each filter receives one sample per cache refresh. Pass {@code null}
     * for no filtering on a channel.
     */
    public void setHsvFilters(DataFilter hueFilter, DataFilter saturationFilter, DataFilter valueFilter) {
        this.hueFilter = hueFilter == null ? DataFilter.NONE : hueFilter;
        this.saturationFilter = saturationFilter == null ? DataFilter.NONE : saturationFilter;
        this.valueFilter = valueFilter == null ? DataFilter.NONE : valueFilter;
        hsvCache.invalidateCache();
    }

    /** Applies a rolling average of {@code window} samples to each HSV channel; 0 or less turns filtering off. */
    public void setHsvRollingAverageWindow(int window) {
        if (window <= 0) {
            setHsvFilters(DataFilter.NONE, DataFilter.NONE, DataFilter.NONE);
            return;
        }
        setHsvFilters(
                new RollingAverage(window),
                new RollingAverage(window),
                new RollingAverage(window)
        );
    }

    /**
     * @param distanceUnit The unit the distance should be returned in
     * @return distance to the closest obstruction directly in front of the color sensor
     * @throws IllegalStateException if this color sensor does not support distance sensing. You can check this programmatically by calling hasDistanceSensing().
     */
    public double getDistance(DistanceUnit distanceUnit){
        if (distanceCacheMm != null) {
            return distanceUnit.fromUnit(DistanceUnit.MM, distanceCacheMm.read());
        }else {
            throw new IllegalStateException("Color sensor is not an instance of DistanceSensor, this color sensor likely doesn't support distance sensing.");
        }
    }

    /**
     * @implNote if this method returns false on a color sensor object, then calling getDistance() on that object will throw an IllegalStateException
     * @return whether this color sensor supports distance sensing.
     */
    public boolean hasDistanceSensing(){
        return distanceCacheMm != null;
    }

    @Override
    public void setGain(float gain){
        if(gain <= 0)
            throw new IllegalArgumentException("Gain must be positive");

        colorSensor.setGain(gain);
        // Cached readings were taken at the old gain.
        colorCache.invalidateCache();
        hsvCache.invalidateCache();
    }

    @Override
    public float getGain(){
        return colorSensor.getGain();
    }

    /**
     * Reads the colors from the sensor
     *
     * @return the current set of colors from the sensor
     */
    @Override
    public NormalizedRGBA getNormalizedColors() {
        return colorCache.read();
    }

    /**
     * Returns an indication of the manufacturer of this device.
     *
     * @return the device's manufacturer
     */
    @Override
    public Manufacturer getManufacturer() {
        return colorSensor.getManufacturer();
    }

    /**
     * Returns a string suitable for display to the user as to the type of device.
     * Note that this is a device-type-specific name; it has nothing to do with the
     * name by which a user might have configured the device in a robot configuration.
     *
     * @return device manufacturer and name
     */
    @Override
    public String getDeviceName() {
        return colorSensor.getDeviceName();
    }

    /**
     * Get connection information about this device in a human readable format
     *
     * @return connection info
     */
    @Override
    public String getConnectionInfo() {
        return colorSensor.getConnectionInfo();
    }

    /**
     * Version
     *
     * @return get the version of this device
     */
    @Override
    public int getVersion() {
        return colorSensor.getVersion();
    }

    /**
     * Resets the device's configuration to that which is expected at the beginning of an OpMode.
     * For example, motors will reset the their direction to 'forward'.
     */
    @Override
    public void resetDeviceConfigurationForOpMode() {
        colorSensor.resetDeviceConfigurationForOpMode();
    }

    /**
     * Closes this device
     */
    @Override
    public void close() {
        colorSensor.close();
    }

    private Hsv computeHsv() {
        float[] hsv = new float[3];
        Color.colorToHSV(colorCache.read().toColor(), hsv);
        return new Hsv(
                normalizeHue((float) hueFilter.compute(hsv[0])),
                clamp01((float) saturationFilter.compute(hsv[1])),
                clamp01((float) valueFilter.compute(hsv[2]))
        );
    }

    private static float normalizeHue(float hue) {
        float normalized = hue % 360f;
        if (normalized < 0f) {
            normalized += 360f;
        }
        return normalized;
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
