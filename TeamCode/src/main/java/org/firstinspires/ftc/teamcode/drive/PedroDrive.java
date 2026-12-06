package org.firstinspires.ftc.teamcode.drive;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Vector2D;
import com.pedropathing.paths.Path;
import com.pedropathing.utils.Angle;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.UnaryOperator;

/**
 * Drives with Pedro Pathing 3 in HWW {@link Pose}s; a {@code PedroRobot} has one as
 * {@code robot.drive}. A path is a command: a chain of waypoints, starting from wherever the robot
 * is when the command starts. One waypoint is the simple case, and a longer path is the same chain
 * with more on it:
 * <pre>{@code
 * robot.drive.lineTo(SCORE)                       // straight there, turning to SCORE's heading
 *
 * robot.drive.fromRed()                           // these poses are red's, mapped on blue
 *         .lineTo(PICKUP).backwards()
 *         .curveTo(SCORE, CONTROL).tangent()
 *         .lineTo(PARK).facing(GOAL).maxSpeed(30) // one smooth path, stopping only at PARK
 * }</pre>
 * {@link DrivePath} has the rules; {@link #turnTo(double)} turns in place. In a teleop, make
 * driver-controlled driving the default, and paths and turns take over from it and hand back when
 * they finish. The teleop picks the controls:
 * <pre>{@code
 * setDefault(robot.drive.fieldCentric(() -> -gamepad1.leftStickY, () -> -gamepad1.leftStickX, () -> -gamepad1.rightStickX));
 * if (gamepad1.optionPressed()) robot.drive.resetHeading();    // in onTick: robot faces away from the driver
 * }</pre>
 * {@link #turnPowerTo} and {@link #turnPowerToward} give a turn from Pedro's tuned heading control,
 * to aim while the driver drives:
 * {@code () -> gamepad1.rightBumper ? robot.drive.turnPowerToward(robot.nearestGoal()) : -gamepad1.rightStickX}.
 * Every drive command requires this object, so a new one interrupts the one in progress; a command
 * of your own that drives the robot should {@code .requires(robot.drive)} too.
 * <p>
 * {@link #follower} and {@link #follow(Path)} are there for anything this doesn't cover.
 */
public final class PedroDrive {
    /** After a pause this long between {@link #turnPowerTo} calls, it starts Pedro's heading controllers fresh. */
    static final double RESTART_AFTER_SECONDS = 0.1;

    /** The Pedro follower. A {@code PedroRobot} updates it every loop; don't call {@code update()} on it yourself. */
    public final Follower follower;
    private final Robot robot;
    private long lastTurnPowerNanos;

    /** {@code PedroRobot} makes one; there's no need to make your own. */
    public PedroDrive(Follower follower, Robot robot) {
        this.follower = Objects.requireNonNull(follower, "follower");
        this.robot = Objects.requireNonNull(robot, "robot");
    }

    /** @return a path in a straight line from wherever the robot is to {@code end}; see {@link DrivePath#lineTo}. */
    public DrivePath lineTo(Pose end) {
        return start().lineTo(end);
    }

    /** @return a path that curves from wherever the robot is to {@code end}; see {@link DrivePath#curveTo}. */
    public DrivePath curveTo(Pose end, Pose control, Pose... moreControls) {
        return start().curveTo(end, control, moreControls);
    }

    /** @return a path in one smooth curve through the given points; see {@link DrivePath#curveThrough}. */
    public DrivePath curveThrough(Pose first, Pose second, Pose... more) {
        return start().curveThrough(first, second, more);
    }

    /**
     * Starts a path whose poses are written for the red alliance: unchanged on red, mapped by the
     * robot's {@code fieldSymmetry()} on blue. Waypoints, control points and points to face are all
     * mapped; where the robot starts isn't, since that's already a real position.
     */
    public DrivePath.Start fromRed() {
        return start().fromRed();
    }

    /** Starts a path whose poses are written for the blue alliance; see {@link #fromRed()}. */
    public DrivePath.Start fromBlue() {
        return start().fromBlue();
    }

    /**
     * Starts a path that drives no faster than {@code inchesPerSecond} all the way, e.g.
     * {@code robot.drive.maxSpeed(30).lineTo(A).lineTo(B)}. It doesn't change the robot's speed
     * outside that path. Needs Pedro's Foresight algorithm (the default).
     */
    public DrivePath.Start maxSpeed(double inchesPerSecond) {
        return start().maxSpeed(inchesPerSecond);
    }

    /**
     * Holds the current position and turns to field heading {@code headingDegrees} by the shortest
     * route. The command finishes within {@value TurnInPlace#TOLERANCE_DEGREES}° of the target
     * when the angular speed falls below {@value TurnInPlace#STOPPED_DEGREES_PER_SECOND}°/s.
     * It also finishes if the speed stays below that threshold for {@value TurnInPlace#STALL_SECONDS} s
     * outside tolerance. The follower keeps holding the target after completion. Interrupting the
     * command holds the pose reached at interruption.
     */
    public Command turnTo(double headingDegrees) {
        return start().turnTo(headingDegrees);
    }

    // ---------------------------------------------------------------------------------------------
    // Teleop

    /**
     * Drives relative to the field, from three numbers read every loop (-1 to 1): {@code forward}
     * is away from this alliance's driver whichever way the robot faces (see
     * {@code Robot.redDriverHeading()}), {@code left} is the driver's left, and
     * {@code counterClockwise} turns. Where they come from is up to the teleop; see
     * {@link TeleOpDrive}. It depends on the robot's heading being right: give the teleop a start
     * pose, or have the driver point the robot away from them and call {@link #resetHeading()}.
     */
    public TeleOpDrive fieldCentric(DoubleSupplier forward, DoubleSupplier left, DoubleSupplier counterClockwise) {
        return new TeleOpDrive(this, forward, left, counterClockwise, true, robot.driverHeading());
    }

    /**
     * Drives relative to the robot: {@code forward} is the way it faces, {@code left} its left,
     * {@code counterClockwise} turns. See {@link #fieldCentric}.
     */
    public TeleOpDrive robotCentric(DoubleSupplier forward, DoubleSupplier left, DoubleSupplier counterClockwise) {
        return new TeleOpDrive(this, forward, left, counterClockwise, false, 0);
    }

    /**
     * Turn power, counter-clockwise from -1 to 1, that points the robot at field heading
     * {@code headingDegrees}, using Pedro's own tuned heading control: the same controllers, static
     * feedforward and braking prediction that hold heading at the end of a path. Meant as the turn
     * for {@link #fieldCentric}/{@link #robotCentric}, e.g. while a button is held:
     * <pre>{@code
     * () -> gamepad1.rightBumper ? robot.drive.turnPowerTo(90) : -gamepad1.rightStickX
     * }</pre>
     * It reads 0 while a path, turn or hold is driving the robot, since those use the same
     * controllers, and after a pause of {@value #RESTART_AFTER_SECONDS} s it starts them fresh.
     * Needs Pedro's Foresight algorithm (the default).
     */
    public double turnPowerTo(double headingDegrees) {
        ForesightConfig config = foresight("turnPowerTo").config;
        if (follower.following() || follower.holding()) {
            return 0;
        }
        long now = System.nanoTime();
        if ((now - lastTurnPowerNanos) / 1e9 > RESTART_AFTER_SECONDS) {
            config.headingFeedback.get().reset();
            config.headingStaticFF.get().reset();
        }
        lastTurnPowerNanos = now;
        // As Foresight's hold does: correct toward where the heading will settle if braked now.
        double omega = follower.twist().omega;
        Vector2D brake = config.headingBrakeCoefficients.get();
        double settled = follower.pose().heading() + omega * Math.abs(omega) * brake.y() + omega * brake.x();
        double error = Angle.normalizeSigned(Math.toRadians(headingDegrees) - settled);
        double power = config.headingFeedback.get().calculate(0, error)
                + config.headingStaticFF.get().calculate(0, Angle.turnDirection(error));
        return Math.max(-1, Math.min(1, power));
    }

    /**
     * Turn power that points the robot at {@code point} (its heading is ignored); see
     * {@link #turnPowerTo}. 0 within half an inch of it, where there's no direction to face.
     */
    public double turnPowerToward(Pose point) {
        Pose here = Pose.fromPedro(follower.pose());
        return here.distanceTo2D(point) < DrivePath.MIN_SEGMENT_INCHES ? 0 : turnPowerTo(here.angleTo(point));
    }

    /**
     * Tells the drive the robot is facing straight away from this alliance's driver now, for
     * field-centric driving when its heading is off (e.g. teleop started without a known pose).
     * Only the heading changes, so x and y stay as they were.
     */
    public void resetHeading() {
        follower.setHeading(Math.toRadians(robot.driverHeading()));
    }

    /**
     * Follows a path made with Pedro's own API, in Pedro poses ({@code pose.toPedro()}). It needs a
     * heading ({@code .linear(..)}, {@code .tangent()}, {@code .constant(..)}...). It finishes and
     * is interrupted like any {@link DrivePath}.
     */
    public Command follow(Path path) {
        Objects.requireNonNull(path, "path");
        return Command.build()
                .onStart(() -> follower.follow(path))
                .doneWhen(() -> !follower.isBusy())
                .onEnd(this::holdIfInterrupted)
                .requires(this);
    }

    private DrivePath.Start start() {
        return new DrivePath.Start(this);
    }

    /** @return the follower's Foresight algorithm, or throws naming {@code feature}, which needs it. */
    Foresight foresight(String feature) {
        if (!(follower.algorithm() instanceof Foresight)) {
            throw new IllegalStateException(feature + " needs Pedro's Foresight algorithm, but this follower uses "
                    + follower.algorithm().getClass().getSimpleName() + ".");
        }
        return (Foresight) follower.algorithm();
    }

    UnaryOperator<Pose> fromRedMapping() {
        return robot::fromRed;
    }

    UnaryOperator<Pose> fromBlueMapping() {
        return robot::fromBlue;
    }

    Set<Object> requirement() {
        return Collections.singleton(this);
    }

    void holdIfInterrupted(boolean interrupted) {
        if (interrupted) {
            follower.hold(follower.pose());
        }
    }
}
