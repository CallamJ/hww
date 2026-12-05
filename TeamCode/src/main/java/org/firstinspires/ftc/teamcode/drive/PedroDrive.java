package org.firstinspires.ftc.teamcode.drive;

import com.pedropathing.follower.Follower;
import com.pedropathing.paths.Path;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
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
 * {@link DrivePath} has the rules. Every drive command requires this object, so a new one interrupts
 * the one in progress; a command of your own that drives the robot (teleop driving, say) should
 * {@code .requires(robot.drive)} too.
 * <p>
 * {@link #follower} and {@link #follow(Path)} are there for anything this doesn't cover.
 */
public final class PedroDrive {
    /** The Pedro follower. A {@code PedroRobot} updates it every loop; don't call {@code update()} on it yourself. */
    public final Follower follower;
    private final Robot robot;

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
