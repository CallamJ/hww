package org.firstinspires.ftc.teamcode.drive;

import org.firstinspires.ftc.teamcode.commands.Command;

import java.util.Objects;
import java.util.Set;
import java.util.function.DoubleSupplier;

/**
 * Drives from three numbers read every loop, as a command that runs until interrupted; get one
 * from {@code robot.drive.fieldCentric(..)} or {@code robotCentric(..)} and make it the drive's
 * default, so paths and turns take over and hand back when they finish. Which sticks, curves,
 * deadbands or slow modes feed it are up to the teleop:
 * <pre>{@code
 * setDefault(robot.drive.fieldCentric(
 *         () -> -gamepad1.leftStickY,      // forward; the SDK reads stick-up as negative
 *         () -> -gamepad1.leftStickX,      // left
 *         () -> -gamepad1.rightStickX));   // counter-clockwise
 * }</pre>
 * Each is -1 to 1. The same three work for both kinds, so if robot-centric drives the right way,
 * field-centric does too. When it ends, the drive stops.
 */
public final class TeleOpDrive implements Command {
    private final PedroDrive drive;
    private final DoubleSupplier forward, left, counterClockwise;
    private final boolean fieldCentric;
    private final double driverHeadingRadians;

    TeleOpDrive(PedroDrive drive, DoubleSupplier forward, DoubleSupplier left, DoubleSupplier counterClockwise,
                boolean fieldCentric, double driverHeadingDegrees) {
        this.drive = drive;
        this.forward = Objects.requireNonNull(forward, "forward");
        this.left = Objects.requireNonNull(left, "left");
        this.counterClockwise = Objects.requireNonNull(counterClockwise, "counterClockwise");
        this.fieldCentric = fieldCentric;
        this.driverHeadingRadians = Math.toRadians(driverHeadingDegrees);
    }

    @Override
    public void update() {
        double forward = this.forward.getAsDouble();
        double left = this.left.getAsDouble();
        if (fieldCentric) {
            // Forward and left are the driver's; turn them into the robot's.
            double angle = driverHeadingRadians - drive.follower.pose().heading();
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double robotForward = forward * cos - left * sin;
            left = forward * sin + left * cos;
            forward = robotForward;
        }
        drive.follower.manual(forward, left, counterClockwise.getAsDouble());   // Pedro: forward, left, counter-clockwise
    }

    @Override
    public boolean isDone() {
        return false;
    }

    @Override
    public void end(boolean interrupted) {
        drive.follower.stop();
    }

    @Override
    public Set<Object> requirements() {
        return drive.requirement();
    }
}
