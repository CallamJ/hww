package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.robotcore.hardware.DigitalChannel;
import com.qualcomm.robotcore.hardware.DigitalChannelController;

/**
 * A digital pin whose state is cached once per loop.
 */
public class SmartDigitalChannel extends Device implements DigitalChannel, WrappedDevice<DigitalChannel> {
    private final DigitalChannel channel;
    private final HardwareCache<Boolean> stateCache;

    SmartDigitalChannel(DigitalChannel channel, String name) {
        super(name);
        this.channel = channel;
        this.stateCache = cache(channel::getState);
    }

    @Override
    public DigitalChannel getRaw() {
        return channel;
    }

    @Override
    public Mode getMode() {
        return channel.getMode();
    }

    @Override
    public void setMode(Mode mode) {
        channel.setMode(mode);
        stateCache.invalidateCache();
    }

    @Deprecated
    @Override
    public void setMode(DigitalChannelController.Mode mode) {
        channel.setMode(mode);
        stateCache.invalidateCache();
    }

    @Override
    public boolean getState() {
        return stateCache.read();
    }

    @Override
    public void setState(boolean state) {
        channel.setState(state);
        stateCache.invalidateCache();
    }

    @Override
    public Manufacturer getManufacturer() {
        return channel.getManufacturer();
    }

    @Override
    public String getDeviceName() {
        return channel.getDeviceName();
    }

    @Override
    public String getConnectionInfo() {
        return channel.getConnectionInfo();
    }

    @Override
    public int getVersion() {
        return channel.getVersion();
    }

    @Override
    public void resetDeviceConfigurationForOpMode() {
        channel.resetDeviceConfigurationForOpMode();
    }

    @Override
    public void close() {
        channel.close();
    }
}
