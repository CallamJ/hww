package org.firstinspires.ftc.teamcode.hardware;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * Motors that turn the same thing, such as two motors on one lift spool or flywheel shaft, driven
 * as one: the same power goes to every motor, and one control measures the mechanism once.
 * <pre>{@code
 * MotorGroup liftMotors = hardware.motors("liftLeft", "liftRight");
 * // or by port: hardware.expansionHub().motors(0, 1)
 * // or from motors you already have, including across hubs: MotorGroup.of(left, right)
 * PositionControl lift = liftMotors.positionControl()
 *         .unitsPerTick(GoBilda.yellowJacket(435).spool(1.5, DistanceUnit.INCH).inchesPerTick())
 *         .controller(PID.builder().kP(0.15).feedforward(Feedforward.constant(0.12)).build())
 *         .tolerance(0.5)
 *         .build();
 * }</pre>
 * Direction stays on each motor: if two motors face each other, reverse one with
 * {@code motor.setDirection(Direction.REVERSE)} so that positive power moves the mechanism the same way on both.
 * Groups use software control only: the hub's own loops ({@code hubPositionControl()}) steer each
 * motor by its own port's encoder, so they're on single motors.
 * <p>
 * The group is measured by the first motor's encoder, so a follower whose encoder is unplugged
 * can't throw the reading off. Use {@link #averaged()} to average every motor's encoder instead,
 * when they all have one plugged in and count the same shaft.
 * <p>
 * Building a control claims every motor in the group, so a separate control on one of them throws.
 * For sides that aren't linked mechanically, such as two lift towers each with their own encoder,
 * a shared power would let them drift apart; give each its own control instead.
 */
public final class MotorGroup {
    private final List<SmartMotor> motors;
    private final boolean averaged;

    private MotorGroup(List<SmartMotor> motors, boolean averaged) {
        this.motors = motors;
        this.averaged = averaged;
    }

    /** Groups {@code first} and {@code others}; {@code first} is the one measured unless {@link #averaged()}. */
    public static MotorGroup of(SmartMotor first, SmartMotor... others) {
        List<SmartMotor> motors = new ArrayList<>();
        motors.add(first);
        motors.addAll(Arrays.asList(others));
        for (int i = 0; i < motors.size(); i++) {
            SmartMotor motor = motors.get(i);
            if (motor == null) {
                throw new IllegalArgumentException("MotorGroup motor " + i + " is null");
            }
            if (motors.indexOf(motor) != i) {
                throw new IllegalArgumentException(motor.getName() + " is in the MotorGroup twice");
            }
        }
        return new MotorGroup(Collections.unmodifiableList(motors), false);
    }

    /** @return a copy of this group measured by the average of every motor's encoder. */
    public MotorGroup averaged() {
        return new MotorGroup(motors, true);
    }

    public boolean isAveraged() {
        return averaged;
    }

    /** @return the motors in the group, first (measured) motor first. */
    public List<SmartMotor> getMotors() {
        return motors;
    }

    /** Sets the same power on every motor. While a control is enabled it overwrites this each loop. */
    public void setPower(double power) {
        for (SmartMotor motor : motors) {
            motor.setPower(power);
        }
    }

    /** @return the first motor's power; the others are given the same. */
    public double getPower() {
        return motors.get(0).getPower();
    }

    /** Whether every motor brakes at zero power (true) or coasts (false). */
    public void setBrake(boolean brake) {
        for (SmartMotor motor : motors) {
            motor.setBrake(brake);
        }
    }

    /** @return the measured position in encoder ticks: the first motor's, or the average if {@link #averaged()}. */
    public double getPosition() {
        if (!averaged) {
            return motors.get(0).getPosition();
        }
        double sum = 0;
        for (SmartMotor motor : motors) {
            sum += motor.getPosition();
        }
        return sum / motors.size();
    }

    /** @return the measured speed in encoder ticks per second: the first motor's, or the average if {@link #averaged()}. */
    public double getVelocity() {
        if (!averaged) {
            return motors.get(0).getVelocity();
        }
        double sum = 0;
        for (SmartMotor motor : motors) {
            sum += motor.getVelocity();
        }
        return sum / motors.size();
    }

    /**
     * Starts building position control on the whole group, measured by {@link #getPosition()}.
     * See {@link PositionControl}.
     */
    public PositionControl.Builder positionControl() {
        return new PositionControl.Builder(motors, this::setPower, this::getPosition, this::useRawPower);
    }

    /** Position control on the whole group, measured by another sensor, e.g. {@code potentiometer::getAngle}. */
    public PositionControl.Builder positionControl(DoubleSupplier position) {
        return new PositionControl.Builder(motors, this::setPower, position, this::useRawPower);
    }

    /**
     * Starts building velocity control on the whole group, measured by {@link #getVelocity()}.
     * See {@link VelocityControl}.
     */
    public VelocityControl.Builder velocityControl() {
        return new VelocityControl.Builder(motors, this::setPower, this::getVelocity, this::useRawPower);
    }

    /** Velocity control on the whole group, measured by another source. */
    public VelocityControl.Builder velocityControl(DoubleSupplier velocity) {
        return new VelocityControl.Builder(motors, this::setPower, velocity, this::useRawPower);
    }

    private void useRawPower() {
        for (SmartMotor motor : motors) {
            motor.useRawPower();
        }
    }
}
