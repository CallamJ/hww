package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.Alliance;
import org.firstinspires.ftc.teamcode.core.RobotAuto;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Locale;

import static org.firstinspires.ftc.teamcode.commands.Commands.instant;
import static org.firstinspires.ftc.teamcode.commands.Commands.sequence;
import static org.firstinspires.ftc.teamcode.commands.Commands.waitSeconds;

/**
 * TEMPORARY: checks the auto side of the framework on a real Control Hub. Delete when done. Needs no
 * devices: press INIT, wait a moment, press START, and watch the Checks section and the Auto line.
 */
@Autonomous(name = "HWW Check: Auto", group = "HWW checks")
public class HwwCheckAuto extends RobotAuto<CheckRobot> {
    private Checks checks;
    private int initLoops;
    private int loops;
    private boolean onRunCalled;
    private long firstStepNanos;
    private double waitedSeconds = Double.NaN;

    @Override
    protected Alliance alliance() {
        return Alliance.RED;
    }

    @Override
    protected Pose startPose() {
        return new Pose(10, 20, 30);
    }

    @Override
    protected void onInitialize() {
        checks = new Checks(display);
        checks.check("Robot built for this alliance", robot.builtFor == Alliance.RED, String.valueOf(robot.builtFor));
        checks.check("At the start pose before onInitialize",
                robot.poseSets == 1 && robot.pose != null && robot.pose.x() == 10 && robot.pose.y() == 20,
                String.valueOf(robot.pose));
        checks.look("Auto status line", "'waiting for start', then 'running', then 'routine ended after' about 2.0 s");
    }

    @Override
    protected void onInitLoop() {
        initLoops++;
    }

    @Override
    protected void onRun() {
        onRunCalled = true;
        checks.check("Init loop ran", initLoops > 5, initLoops + " init loops");
    }

    @Override
    protected void beforeTick() {
        loops++;
    }

    @Override
    protected Command routine() {
        checks.check("routine() built after onRun()", onRunCalled, onRunCalled ? "yes" : "before onRun");
        return sequence(
                instant(() -> firstStepNanos = System.nanoTime()),
                waitSeconds(1.0),
                instant(() -> {
                    waitedSeconds = (System.nanoTime() - firstStepNanos) / 1e9;
                    display.put("Step", "waited 1 s");
                }),
                waitSeconds(1.0),
                instant(() -> {
                    checks.check("waitSeconds(1.0)", Math.abs(waitedSeconds - 1.0) < 0.1,
                            String.format(Locale.US, "%.3f s", waitedSeconds));
                    checks.check("robot.update every loop", robot.updates == loops,
                            robot.updates + " updates in " + loops + " loops");
                    display.put("Step", "done");
                }));
    }
}
