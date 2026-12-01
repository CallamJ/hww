package org.firstinspires.ftc.teamcode.hardware;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * CR servos that turn the same thing, such as two servos on one arm joint, driven as one: the same
 * power goes to every servo, and one control measures the mechanism once.
 * <pre>{@code
 * RevPotentiometer pot = new RevPotentiometer(hardware.getAnalogInput("armPot"));
 * PositionControl arm = hardware.getCRServoGroup("armLeft", "armRight")   // or hub.getCRServoGroup(0, 1)
 *         .positionControl(pot::getAngle)
 *         .controller(PID.builder().kP(0.02).build())
 *         .tolerance(2)
 *         .build();
 * }</pre>
 * Direction stays on each servo: if two servos face each other, reverse one with
 * {@code servo.setDirection(REVERSE)}. Building a control claims every servo in the group, so a
 * separate control on one of them throws.
 */
public final class CRServoGroup {
    private final List<SmartCRServo> servos;

    private CRServoGroup(List<SmartCRServo> servos) {
        this.servos = servos;
    }

    public static CRServoGroup of(SmartCRServo first, SmartCRServo... others) {
        List<SmartCRServo> servos = new ArrayList<>();
        servos.add(first);
        servos.addAll(Arrays.asList(others));
        for (int i = 0; i < servos.size(); i++) {
            SmartCRServo servo = servos.get(i);
            if (servo == null) {
                throw new IllegalArgumentException("CRServoGroup servo " + i + " is null");
            }
            if (servos.indexOf(servo) != i) {
                throw new IllegalArgumentException(servo.getName() + " is in the CRServoGroup twice");
            }
        }
        return new CRServoGroup(Collections.unmodifiableList(servos));
    }

    public List<SmartCRServo> getServos() {
        return servos;
    }

    /** Sets the same power on every servo. While a control is enabled it overwrites this each loop. */
    public void setPower(double power) {
        for (SmartCRServo servo : servos) {
            servo.setPower(power);
        }
    }

    /** @return the first servo's power; the others are given the same. */
    public double getPower() {
        return servos.get(0).getPower();
    }

    /** Starts building position control on the whole group, measured by another sensor. See {@link PositionControl}. */
    public PositionControl.Builder positionControl(DoubleSupplier position) {
        return new PositionControl.Builder(servos, this::setPower, position, () -> { });
    }

    /** Starts building velocity control on the whole group, measured by another source. See {@link VelocityControl}. */
    public VelocityControl.Builder velocityControl(DoubleSupplier velocity) {
        return new VelocityControl.Builder(servos, this::setPower, velocity, () -> { });
    }
}
