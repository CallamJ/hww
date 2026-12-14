package org.firstinspires.ftc.teamcode.core;

import android.os.SystemClock;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeManagerImpl;
import com.qualcomm.robotcore.eventloop.opmode.OpModeManagerNotifier;
import com.qualcomm.robotcore.util.RobotLog;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.core.HandoffPolicy.Decision;

import java.util.Locale;

/** Offer a sample at each user INIT until it's consumed, discarded, replaced or expired. */
final class HandoffDelivery implements OpModeManagerNotifier.Notifications {
    // The SDK holds listeners weakly. Keep this one alive, without holding a manager or an opmode.
    private static final HandoffDelivery LISTENER = new HandoffDelivery();
    private volatile MatchHandoff.Snapshot pending;

    private HandoffDelivery() {
    }

    static void send(RobotAuto<?> auto, MatchHandoff.Snapshot snapshot) {
        LISTENER.pending = null; // A newer auto supersedes any sample kept through it.
        OpModeManagerImpl manager = OpModeManagerImpl.getOpModeManagerOfActivity(AppUtil.getInstance().getRootActivity());
        if (manager == null || manager.registerListener(LISTENER) != auto) {
            auto.display.log.warn("Handoff skipped. Couldn't watch the next opmode INIT.");
            return;
        }
        // The SDK waits for runOpMode() to return before it initializes another opmode.
        LISTENER.pending = snapshot;
    }

    @Override
    public void onOpModePreInit(OpMode opMode) {
        // The SDK runs its own idle opmode between STOP and the driver's next INIT.
        if (opMode instanceof OpModeManagerImpl.DefaultOpMode) return;
        MatchHandoff.Snapshot snapshot = pending;
        pending = null;
        if (snapshot == null) return;
        // Without a policy, other opmodes simply consume the sample as before.
        if (snapshot.policy == null && !(opMode instanceof RobotTeleOp<?>)) return;
        Offer offer = new Offer(snapshot, SystemClock.elapsedRealtimeNanos());
        if (opMode instanceof OpModeCore) {
            // Run HWW policies on the opmode thread with a display and the actual teleop settings.
            ((OpModeCore) opMode).incomingHandoff = offer;
        } else {
            offer.decide(opMode, null, null);
        }
    }

    @Override public void onOpModePreStart(OpMode opMode) { }
    @Override public void onOpModePostStop(OpMode opMode) { }

    /** Belongs to just this INIT. Only an explicit KEEP can put its sample back. */
    static final class Offer {
        final MatchHandoff.Snapshot snapshot;
        private final double age;
        private String reason = "";

        Offer(MatchHandoff.Snapshot snapshot, long initNanos) {
            this.snapshot = snapshot;
            this.age = (initNanos - snapshot.sampledNanos) / 1e9;
        }

        boolean decide(OpMode next, Robot robot, MatchHandoff<?> target) {
            String invalid = snapshot.invalidReason(age);
            if (invalid != null) {
                report(next, "skipped, " + invalid);
                return false;
            }
            String mismatch;
            if (target != null) {
                mismatch = target.mismatch(robot, snapshot);
            } else {
                mismatch = next instanceof RobotTeleOp<?> ? "disabled in this teleop" : "not a robot teleop";
            }
            Decision decision = Decision.DEFAULT;
            if (snapshot.policy != null) {
                try {
                    decision = snapshot.policy.decide(new HandoffPolicy.Snapshot(snapshot, age),
                            new HandoffPolicy.NextOpMode(next.getClass(), mismatch == null));
                    if (decision == null) throw new IllegalStateException("policy returned null");
                } catch (OpModeManagerImpl.ForceStopException e) {
                    throw e;
                } catch (RuntimeException e) {
                    report(next, "discarded, policy failed: " + e);
                    return false;
                }
            }
            if (decision.reason != null) reason = ", " + decision.reason;
            if (decision.action == Decision.Action.KEEP) {
                snapshot.interveningOpModes++;
                LISTENER.pending = snapshot;
                report(next, "kept for later" + reason);
                return false;
            }
            if (decision.action == Decision.Action.DISCARD) {
                report(next, "discarded by policy" + reason);
                return false;
            }
            if (mismatch != null) {
                report(next, "skipped, " + mismatch + reason);
                return false;
            }
            return true;
        }

        void reportRestored(RobotTeleOp<?> next) {
            report(next, String.format(Locale.US, "restored from %s (%.1f s old)%s",
                    snapshot.source.getSimpleName(), age, reason));
        }

        static void report(OpMode next, String status) {
            if (next instanceof OpModeCore) {
                OpModeCore op = (OpModeCore) next;
                String key = op instanceof RobotAuto<?> ? "Previous handoff" : "Handoff";
                op.display.put(key, status).whenever(() -> !op.isStarted());
                op.display.log.debug(key + " " + status);
            } else {
                RobotLog.dd("HWW", "Handoff " + status + " at " + next.getClass().getSimpleName());
            }
        }
    }
}
