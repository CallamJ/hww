package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.ServoController;

import java.util.Collections;
import java.util.function.DoubleSupplier;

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

    /**
     * Starts building position control on this servo, measured by another sensor such as
     * {@code potentiometer::getAngle}. See {@link PositionControl}.
     */
    public PositionControl.Builder positionControl(DoubleSupplier position) {
        return new PositionControl.Builder(Collections.singletonList(this), this::setPower, position,
                ControlResolution.UNKNOWN, () -> {});
    }

    /** Starts building velocity control on this servo, measured by another source. See {@link VelocityControl}. */
    public VelocityControl.Builder velocityControl(DoubleSupplier velocity) {
        return new VelocityControl.Builder(Collections.singletonList(this), this::setPower, velocity,
                ControlResolution.UNKNOWN, () -> {});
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
