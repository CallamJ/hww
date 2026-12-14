package org.firstinspires.ftc.teamcode.core;

import android.os.SystemClock;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Locale;
import java.util.Objects;

/**
 * An autonomous for a {@link Robot}: name the robot, say where it starts, and give the routine.
 * Write one class per routine, with its poses written once for one alliance, and a one-line class
 * per alliance:
 * <pre>{@code
 * public abstract class FarAuto extends RobotAuto<Chip> {
 *     static final Pose START = new Pose(-63, 12, 0), SCORING = new Pose(-24, 24, 45);   // red's
 *
 *     @Override protected Pose startPose() { return robot.fromRed(START); }
 *     @Override protected Command routine() {
 *         return sequence(robot.drive.fromRed().lineTo(SCORING), robot.shooter.fireAll());
 *     }
 *
 *     @Autonomous(name = "Red Far")  public static class Red extends FarAuto implements RedAlliance {}
 *     @Autonomous(name = "Blue Far") public static class Blue extends FarAuto implements BlueAlliance {}
 * }
 * }</pre>
 * {@code fromRed} maps red's poses to blue's by the robot's {@link Robot#fieldSymmetry()};
 * {@code robot.drive} comes from {@link PedroRobot}. The SDK only runs opmode classes that are
 * top-level or {@code static}.
 * The robot is built and moved to {@link #startPose()} at INIT, before {@link #onInitialize()}.
 * {@link #routine()} is built when start is pressed, right after {@link #onRun()}, so it can use
 * anything worked out during init (e.g. in {@link #onInitLoop()}), and then scheduled. Telemetry
 * shows how long the routine ran.
 */
public abstract class RobotAuto<R extends Robot> extends OpModeCore {
    /** The robot, built before {@link #onInitialize()}. */
    protected R robot;

    /** Not available in autos: competition rules don't allow gamepad input during auto, init included. */
    @Deprecated
    protected final NoGamepadsInAuto gamepad1 = null;

    /** Not available in autos: competition rules don't allow gamepad input during auto, init included. */
    @Deprecated
    protected final NoGamepadsInAuto gamepad2 = null;

    /** Placeholder for the SDK's gamepads in autos, so using them fails to compile with this name. */
    public static final class NoGamepadsInAuto {
        private NoGamepadsInAuto() {
        }
    }
    private Alliance alliance;
    private Command routine;
    private MatchHandoff<R> handoff;
    private MatchHandoff.Snapshot latest, sampling;
    private boolean routineCompleted;
    private long startNanos;
    private double endedAfterSeconds = Double.NaN;

    /**
     * The alliance this auto plays for: red if the opmode {@code implements RedAlliance}, blue if it
     * {@code implements BlueAlliance}. Neither or both throws at INIT. You can override it instead.
     */
    protected Alliance alliance() {
        return Alliance.ofOpMode(this);
    }

    /** Where the robot starts on the field, for {@link #getAlliance()}; null leaves it as the robot set it up. */
    protected abstract Pose startPose();

    /** The auto itself. Built when start is pressed, right after {@link #onRun()}. */
    protected abstract Command routine();

    /**
     * Return a shared configuration such as {@code Chip.MATCH} to pass measurements to the next
     * teleop. Called once at INIT. The default is no handoff. See {@link MatchHandoff}.
     */
    protected MatchHandoff<R> handoff() {
        return null;
    }

    /** @return the alliance this run plays for. */
    protected final Alliance getAlliance() {
        return alliance;
    }

    @Override
    final void robotInitialize() {
        alliance = Objects.requireNonNull(alliance(), getClass().getSimpleName() + ".alliance() returned null");
        robot = Robots.create(getClass(), RobotAuto.class, new RobotContext(hardware, hardware.getHardwareMap(), display, alliance));
        Pose start = startPose();
        if (start != null) {
            robot.setPose(start);
        }
        display.show("Alliance", this::getAlliance);
        display.show("Auto", this::status);
        handoff = handoff();
        if (handoff != null) {
            latest = new MatchHandoff.Snapshot(handoff, getClass(), robot);
            sampling = new MatchHandoff.Snapshot(handoff, getClass(), robot);
            display.show("Handoff", () -> {
                if (routine == null) return "enabled";
                return latest.problem == null ? "ready" : latest.problem;
            });
        }
    }

    @Override
    final void robotStart() {
        routine = Objects.requireNonNull(routine(), getClass().getSimpleName() + ".routine() returned null");
        startNanos = SystemClock.elapsedRealtimeNanos();
        schedule(routine);
    }

    @Override
    final void robotTick(boolean started) {
        robot.frameworkUpdate(started);
        if (routine != null && Double.isNaN(endedAfterSeconds) && !isScheduled(routine)) {
            endedAfterSeconds = (SystemClock.elapsedRealtimeNanos() - startNanos) / 1e9;
        }
    }

    @Override
    final void commandFinished(Command command) {
        if (command == routine) {
            routineCompleted = true;
        }
    }

    @Override
    final void robotAfterTick() {
        // A hook can call tick() before START. STOP may also interrupt a loop partway through.
        if (handoff != null && routine != null && !isStopRequested()) {
            watched("handoff", HOOK_LIMIT_MS, this::sampleHandoff);
        }
    }

    private void sampleHandoff() {
        long now = SystemClock.elapsedRealtimeNanos();
        sampling.autoRunSeconds = (now - startNanos) / 1e9;
        sampling.routineCompleted = routineCompleted;
        handoff.sample(robot, sampling, now);
        // If STOP arrived inside a getter, keep the preceding completed loop intact.
        if (isStopRequested()) return;
        MatchHandoff.Snapshot previous = latest;
        latest = sampling;
        sampling = previous;
        if (latest.problem != null && !latest.problem.equals(previous.problem)) {
            display.log.warn("Handoff sample skipped. " + latest.problem);
        }
    }

    @Override
    final void robotFinished() {
        if (latest != null) {
            HandoffDelivery.send(this, latest);
        }
    }

    private String status() {
        if (routine == null) {
            return "waiting for start";
        }
        if (!Double.isNaN(endedAfterSeconds)) {
            return String.format(Locale.US, "routine ended after %.1f s", endedAfterSeconds);
        }
        return String.format(Locale.US, "running, %.1f s", (SystemClock.elapsedRealtimeNanos() - startNanos) / 1e9);
    }
}
