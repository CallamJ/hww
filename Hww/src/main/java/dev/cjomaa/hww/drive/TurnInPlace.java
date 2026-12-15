package dev.cjomaa.hww.drive;

import com.pedropathing.follower.Follower;
import dev.cjomaa.hww.utilities.Pose;

/**
 * Tracks turn completion from heading error and angular speed while Pedro holds a pose. Foresight can clear
 * its busy flag after 100 ms even while the robot is turning. Completion leaves the follower holding the
 * target.
 */
final class TurnInPlace {
    /** Maximum heading error for a stopped turn to finish without waiting for the stall timeout. */
    static final double TOLERANCE_DEGREES = 2;
    /** Angular speed threshold in degrees per second below which the robot counts as stopped. */
    static final double STOPPED_DEGREES_PER_SECOND = 10;
    /** Seconds below the stopped-speed threshold before a turn outside tolerance finishes. */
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
