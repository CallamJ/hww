package org.firstinspires.ftc.teamcode.drive;

import com.pedropathing.follower.Follower;
import org.firstinspires.ftc.teamcode.utilities.Pose;

/**
 * Holds a pose with Pedro and says when the robot has turned to its heading. Pedro's own busy flag
 * can't be used for this: Foresight stops being busy 100 ms into any hold, long before a big turn
 * is over. The robot keeps holding the pose after this says it's done.
 */
final class TurnInPlace {
    /** Within this many degrees of the target heading, and turning slowly, the turn is done. */
    static final double TOLERANCE_DEGREES = 2;
    /** Turning slower than this, the robot counts as stopped. */
    static final double STOPPED_DEGREES_PER_SECOND = 10;
    /** Stopped short of the tolerance for this long, the robot isn't going to get closer, so the turn is done. */
    static final double STALL_SECONDS = 0.5;

    private final Follower follower;
    private Pose target;
    private long lastTurningNanos;

    TurnInPlace(Follower follower) {
        this.follower = follower;
    }

    void start(Pose target) {
        this.target = target;
        lastTurningNanos = System.nanoTime();
        follower.algorithm().reset();   // so follower.isBusy() reads true for anything watching it
        follower.hold(target.toPedro());
    }

    boolean isDone() {
        if (!follower.holding()) {
            return true;    // something else has taken the follower over
        }
        long now = System.nanoTime();
        boolean stopped = Math.abs(Math.toDegrees(follower.twist().omega)) < STOPPED_DEGREES_PER_SECOND;
        if (!stopped) {
            lastTurningNanos = now;
            return false;
        }
        double error = Math.abs(Pose.fromPedro(follower.pose()).headingDifferenceTo(target));
        return error <= TOLERANCE_DEGREES || (now - lastTurningNanos) / 1e9 >= STALL_SECONDS;
    }
}
