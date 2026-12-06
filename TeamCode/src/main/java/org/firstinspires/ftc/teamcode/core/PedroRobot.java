package org.firstinspires.ftc.teamcode.core;

import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.teamcode.drive.PedroDrive;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Objects;
import java.util.function.Function;

/**
 * A {@link Robot} that drives with Pedro Pathing 3. Give it the follower's factory and it handles
 * the rest: it updates the follower every loop (before {@link #update()}, which stays yours and
 * needs no {@code super}), its pose is the robot's ({@link #getPose()}, {@link #setPose}, an
 * auto's start pose), and {@link #drive} drives it in HWW {@link Pose}s:
 * <pre>{@code
 * public class Chip extends PedroRobot {
 *     public Chip(RobotContext context) {
 *         super(context, Constants::create);
 *         ...
 *     }
 * }
 *
 * // in an auto's routine():
 * return sequence(
 *         robot.drive.fromRed().lineTo(SCORING),
 *         robot.lift.moveTo(28),
 *         robot.drive.fromRed().lineTo(BACK_OFF).curveTo(PARK, AROUND_THE_POLE));
 * }</pre>
 */
public abstract class PedroRobot extends Robot {
    /** Drives the robot: paths ({@code robot.drive.lineTo(..)}), and the Pedro {@code follower} itself. */
    public final PedroDrive drive;

    /**
     * @param createFollower builds the follower from the hardware map, usually
     *                       {@code Constants::create}
     */
    protected PedroRobot(RobotContext context, Function<HardwareMap, Follower> createFollower) {
        super(context);
        Follower follower = Objects.requireNonNull(createFollower.apply(hardwareMap()),
                getClass().getSimpleName() + ": the follower factory returned null");
        drive = new PedroDrive(follower, this);
    }

    @Override
    void frameworkUpdate(boolean started) {
        drive.follower.update();
        super.frameworkUpdate(started);
    }

    /** @return the follower's pose. */
    @Override
    public Pose getPose() {
        return Pose.fromPedro(drive.follower.pose());
    }

    /** Moves the follower's pose. */
    @Override
    public void setPose(Pose pose) {
        drive.follower.setPose(pose.toPedro());
    }
}
