package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;

import java.util.Arrays;
import java.util.function.DoubleSupplier;

/**
 * Gains for a hub's own motor loops, in the hub's units. Unset gains keep what the hub has (the
 * SDK's defaults for the motor type, restored at the start of every opmode). Each send is its own
 * hub request, so gains are only sent when one changes.
 */
final class HubGains {
    private static final String[] VELOCITY_NAMES = {"velocity kP", "velocity kI", "velocity kD", "velocity kF"};

    private final DoubleSupplier positionP;
    private final DoubleSupplier[] velocity;
    private final String motorName;
    private double sentPositionP = Double.NaN;
    private double[] hubVelocity;
    private double[] sentVelocity;

    /** @param velocity kP, kI, kD and kF for the speed loop; any may be null. */
    HubGains(String motorName, DoubleSupplier positionP, DoubleSupplier... velocity) {
        this.motorName = motorName;
        this.positionP = positionP;
        this.velocity = velocity;
    }

    void send(DcMotorEx motor) {
        if (positionP != null) {
            double p = read(positionP, "position kP");
            if (p != sentPositionP) {
                motor.setPositionPIDFCoefficients(p);
                sentPositionP = p;
            }
        }
        boolean anyVelocity = false;
        for (DoubleSupplier gain : velocity) {
            anyVelocity |= gain != null;
        }
        if (!anyVelocity) {
            return;
        }
        if (hubVelocity == null) {
            PIDFCoefficients c = motor.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);
            hubVelocity = new double[]{c.p, c.i, c.d, c.f};
        }
        double[] gains = new double[4];
        for (int k = 0; k < 4; k++) {
            gains[k] = velocity[k] == null ? hubVelocity[k] : read(velocity[k], VELOCITY_NAMES[k]);
        }
        if (!Arrays.equals(gains, sentVelocity)) {
            motor.setVelocityPIDFCoefficients(gains[0], gains[1], gains[2], gains[3]);
            sentVelocity = gains;
        }
    }

    private double read(DoubleSupplier gain, String name) {
        double value = gain.getAsDouble();
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(
                    motorName + ": hub " + name + " is " + value + "; gains must be numbers");
        }
        return value;
    }
}
