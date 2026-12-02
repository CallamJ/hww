package org.firstinspires.ftc.teamcode.drive;

import com.pedropathing.follower.Follower;
import com.pedropathing.paths.Path;
import org.firstinspires.ftc.teamcode.commands.Command;

/**
 * {@link Command}s for driving with Pedro Pathing 3. The follower is their requirement, so a new
 * drive command interrupts the one in progress. Keep calling {@code follower.update()} every loop
 * as usual; these only tell it what to do.
 */
public final class DriveCommands {
    private DriveCommands() {
    }

    /**
     * Follows {@code path}, finishing once the follower is done with it: holding its end pose and
     * settled (with Pedro's hold-end on), or stopped. If interrupted, the robot holds where it is.
     */
    public static Command follow(Follower follower, Path path) {
        return Command.build()
                .onStart(() -> follower.follow(path))
                .doneWhen(() -> !follower.isBusy())
                .onEnd(interrupted -> {
                    if (interrupted) {
                        follower.hold(follower.pose());
                    }
                })
                .requires(follower);
    }
}
