package org.firstinspires.ftc.teamcode.core;

import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Objects;

/**
 * A teleop for a {@link Robot}: name the robot, and it's built for you as {@link #robot}. Like
 * autos, each alliance gets its own opmode; share the code in one class and add a one-line class
 * per alliance:
 * <pre>{@code
 * public abstract class MainTeleOp extends RobotTeleOp<Chip> {
 *     @Override protected void onInitialize() {
 *         setDefault(robot.drive.fieldCentric(() -> -gamepad1.leftStickY, () -> -gamepad1.leftStickX, () -> -gamepad1.rightStickX));
 *     }
 *     @Override protected void onInitLoop() {
 *         // Face away from the driver, then press Options.
 *         if (gamepad1.optionPressed()) robot.drive.resetHeading();
 *     }
 *     @Override protected void onTick() { if (gamepad2.aPressed()) schedule(robot.lift.moveTo(28)); }
 *
 *     @TeleOp(name = "Red TeleOp")  public static class Red extends MainTeleOp implements RedAlliance {}
 *     @TeleOp(name = "Blue TeleOp") public static class Blue extends MainTeleOp implements BlueAlliance {}
 * }
 * }</pre>
 * The robot is built before {@link #onInitialize()}. An optional {@link #handoff()} restores
 * measurements then. A restored field pose takes the place of {@link #startPose()}.
 */
public abstract class RobotTeleOp<R extends Robot> extends TeleOpCore {
    /** The robot, built before {@link #onInitialize()}. */
    protected R robot;
    private Alliance alliance;
    private boolean restored;

    /**
     * The alliance this teleop plays for: red if the opmode {@code implements RedAlliance}, blue if
     * it {@code implements BlueAlliance}. Neither or both throws at INIT. You can override it instead.
     */
    protected Alliance alliance() {
        return Alliance.ofOpMode(this);
    }

    /** Where to start if no pose was restored. Null (the default) leaves the robot's pose alone. */
    protected Pose startPose() {
        return null;
    }

    /**
     * Return the same {@link MatchHandoff} as the auto to restore its values before
     * {@link #onInitialize()}. Called once at INIT. Null (the default) starts fresh.
     */
    protected MatchHandoff<R> handoff() {
        return null;
    }

    /** Whether this run restored the previous auto's handoff. Available in onInitialize(). */
    protected final boolean restoredFromAuto() {
        return restored;
    }

    /** @return the alliance this run plays for. */
    protected final Alliance getAlliance() {
        return alliance;
    }

    @Override
    final void robotInitialize() {
        alliance = Objects.requireNonNull(alliance(), getClass().getSimpleName() + ".alliance() returned null");
        robot = Robots.create(getClass(), RobotTeleOp.class, new RobotContext(hardware, hardware.getHardwareMap(), display, alliance));
        HandoffDelivery.Offer offer = incomingHandoff;
        incomingHandoff = null;
        MatchHandoff<R> handoff = handoff();
        display.show("Alliance", this::getAlliance);
        boolean restore = offer != null && offer.decide(this, robot, handoff);
        if (!restore || !handoff.includesPose()) {
            Pose start = startPose();
            if (start != null) {
                robot.setPose(start);
            }
        }
        if (restore) {
            handoff.restore(robot, offer.snapshot);
            restored = true;
            offer.reportRestored(this);
            handoff.showValues(offer.snapshot, display.section("Restored at INIT").whenever(() -> !isStarted()));
        } else if (offer == null && handoff != null) {
            HandoffDelivery.Offer.report(this, "skipped, no handoff from the previous opmode");
        }
    }

    @Override
    final void robotTick(boolean started) {
        robot.frameworkUpdate(started);
    }
}
