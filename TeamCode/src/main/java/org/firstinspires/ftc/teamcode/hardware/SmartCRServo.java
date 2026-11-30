package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.ServoController;

/**
 * A continuous rotation servo whose last commanded power is cached.
 */
public class SmartCRServo extends Device implements CRServo, WrappedDevice<CRServo> {
    private final CRServo servo;
    private final HardwareCache<Double> powerCache;

    SmartCRServo(CRServo servo, String name) {
        super(name);
        this.servo = servo;
        this.powerCache = cache(servo::getPower);
    }

    @Override
    public CRServo getRaw() {
        return servo;
    }

    @Override
    public ServoController getController() {
        return servo.getController();
    }

    @Override
    public int getPortNumber() {
        return servo.getPortNumber();
    }

    @Override
    public void setDirection(Direction direction) {
        servo.setDirection(direction);
        powerCache.invalidateCache();
    }

    @Override
    public Direction getDirection() {
        return servo.getDirection();
    }

    @Override
    public void setPower(double power) {
        servo.setPower(power);
        powerCache.invalidateCache();
    }

    @Override
    public double getPower() {
        return powerCache.read();
    }

    @Override
    public Manufacturer getManufacturer() {
        return servo.getManufacturer();
    }

    @Override
    public String getDeviceName() {
        return servo.getDeviceName();
    }

    @Override
    public String getConnectionInfo() {
        return servo.getConnectionInfo();
    }

    @Override
    public int getVersion() {
        return servo.getVersion();
    }

    @Override
    public void resetDeviceConfigurationForOpMode() {
        servo.resetDeviceConfigurationForOpMode();
    }

    @Override
    public void close() {
        servo.close();
    }
}
