package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.TouchSensor;

/** A touch sensor whose {@link #isPressed()} and {@link #getValue()} are cached once per loop. */
public class SmartTouchSensor extends Device implements TouchSensor, WrappedDevice<TouchSensor> {

    private final TouchSensor touchSensor;

    private final HardwareCache<Boolean> pressingCache;
    private final HardwareCache<Double> valueCache;

    SmartTouchSensor(TouchSensor touchSensor, String configName) {
        super(configName);
        this.touchSensor = touchSensor;
        pressingCache = cache(touchSensor::isPressed);
        valueCache = cache(touchSensor::getValue);
    }

    @Override
    public TouchSensor getRaw() {
        return touchSensor;
    }

    /**
     * @return the cached sensor reading from 0 to 1. Digital sensors report only 0 or 1.
     */
    @Override
    public double getValue() {
        return valueCache.read();
    }

    /**
     * @return whether the cached reading indicates a press
     */
    @Override
    public boolean isPressed() {
        return pressingCache.read();
    }

    /**
     * @return the device manufacturer reported by the SDK
     */
    @Override
    public Manufacturer getManufacturer() {
        return touchSensor.getManufacturer();
    }

    /**
     * @return the SDK product name. For the configuration name or port description, see {@link #getName()}.
     */
    @Override
    public String getDeviceName() {
        return touchSensor.getDeviceName();
    }

    /**
     * @return the SDK description of the device connection
     */
    @Override
    public String getConnectionInfo() {
        return touchSensor.getConnectionInfo();
    }

    /**
     * @return the device version reported by the SDK
     */
    @Override
    public int getVersion() {
        return touchSensor.getVersion();
    }

    /**
     * Restores the underlying device's SDK settings for a new opmode.
     */
    @Override
    public void resetDeviceConfigurationForOpMode() {
        touchSensor.resetDeviceConfigurationForOpMode();
    }

    /**
     * Closes the underlying SDK device.
     */
    @Override
    public void close() {
        touchSensor.close();
    }
}
