package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorController;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.robotcore.external.navigation.VoltageUnit;
import org.firstinspires.ftc.teamcode.core.Alliance;
import org.firstinspires.ftc.teamcode.core.Display;
import org.firstinspires.ftc.teamcode.core.RobotTeleOp;
import org.firstinspires.ftc.teamcode.hardware.Hub;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.SmartLimelight3A;
import org.firstinspires.ftc.teamcode.hardware.SmartMotor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.firstinspires.ftc.teamcode.commands.Commands.instant;
import static org.firstinspires.ftc.teamcode.commands.Commands.run;

/**
 * TEMPORARY: checks on a real Control Hub for what couldn't be tested on a laptop. Delete when done.
 * Runs on a bare hub; configure or plug in things to unlock the SKIP lines.
 * <p>
 * Gamepad 1, before start: press A a few times; hold B while pressing START.
 * After start: A counts presses; X rumbles; dpad up lights the light bar red; hold left bumper to
 * show a hidden entry; Y freezes onTick for 1.5 s (the watchdog should warn); dpad left/right switch
 * the Limelight to pipeline 0/1. Motor checks are in HWW Check: Motors.
 */
@TeleOp(name = "HWW Check: TeleOp", group = "HWW checks")
public class HwwCheckTeleOp extends RobotTeleOp<CheckRobot> {
    /** Survives between runs, for the stop-during-init check. */
    private static String lastRunPhase;

    private Checks checks;
    private final List<String> events = new ArrayList<>();
    private int loops;
    private int initLoops;
    private int initAPresses;
    private int aPresses;
    private int scheduledInInitRanAt = -1;
    private long lastLoopNanos;
    private double loopMs;
    private long lastSecondNanos;
    private int secondsPut;

    private Hub freeHub;
    private int freePort = -1;

    private SmartLimelight3A limelight;
    private volatile int backgroundCount;

    @Override
    protected Alliance alliance() {
        return Alliance.BLUE;
    }

    @Override
    protected void onInitialize() {
        checks = new Checks(display);
        display.log.info("HWW check started");

        checks.check("Robot built before onInitialize", robot != null && robot.builtFor == Alliance.BLUE,
                robot == null ? "robot is null" : "for " + robot.builtFor);

        if ("init".equals(lastRunPhase)) {
            checks.check("Stop during init skips onRun", true, "the last run was stopped in init and onRun didn't run");
        } else {
            checks.look("Stop during init skips onRun", "press INIT, then STOP, then run this again");
        }
        lastRunPhase = "init";

        threadCensus();
        hubChecks();
        batteryChecks();
        gamepadSetup();
        displayChecks();
        limelightSetup();

        // The order of one loop: beforeTick, robot.update, onTick, commands, controls
        robot.onUpdate = () -> events.add("robot.update");
        setDefault(run(() -> events.add("command")).requires(new Object()));
        if (freeHub != null) {
            PositionControl orderProbe = freeHub.motor(freePort).positionControl()
                    .controller((target, measured) -> {
                        events.add("control");
                        return 0;   // never moves anything
                    })
                    .tolerance(1)
                    .build();
            orderProbe.setTarget(0);
        }

        // Scheduled now, but commands only run once the opmode has started
        schedule(instant(() -> scheduledInInitRanAt = loops));

        // put() from another thread while the screen renders
        Thread background = new Thread(() -> {
            while (!isStopRequested()) {
                display.section("Display").put("Background thread counter", ++backgroundCount);
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "HWW check background");
        background.setDaemon(true);
        background.start();
    }

    @Override
    protected void onInitLoop() {
        initLoops++;
        if (gamepad1.aPressed()) {
            initAPresses++;
        }
        if (scheduledInInitRanAt != -1) {
            checks.check("Commands wait for start", false, "a command ran during init");
        }
    }

    @Override
    protected void onRun() {
        lastRunPhase = "started";
        checks.check("Init loop ran", initLoops > 5, initLoops + " init loops");
        if (scheduledInInitRanAt == -1) {
            checks.check("Commands wait for start", true, "nothing ran during init");
        }
    }

    @Override
    protected void beforeTick() {
        long now = System.nanoTime();
        if (lastLoopNanos != 0) {
            double ms = (now - lastLoopNanos) / 1e6;
            loopMs = loopMs == 0 ? ms : loopMs * 0.95 + ms * 0.05;
        }
        lastLoopNanos = now;
        if (loops == 1) {
            List<String> expected = freeHub != null
                    ? Arrays.asList("beforeTick", "robot.update", "onTick", "command", "control")
                    : Arrays.asList("beforeTick", "robot.update", "onTick", "command");
            checks.check("Loop order", events.equals(expected), String.join(" > ", events)
                    + (freeHub == null ? " (controls not checked: no free motor port)" : ""));
        }
        events.clear();
        events.add("beforeTick");
        loops++;
    }

    @Override
    protected void onTick() {
        events.add("onTick");

        if (loops == 1) {
            if (gamepad1.b) {
                checks.check("Held through start isn't a press", !gamepad1.bPressed(), "B was held at start");
            } else {
                checks.look("Held through start isn't a press", "hold B while pressing START");
            }
        }
        if (loops == 2) {
            checks.check("Command scheduled in init runs on the first loop", scheduledInInitRanAt == 1,
                    "ran on loop " + scheduledInInitRanAt);
        }
        if (loops == 3) {
            checks.check("robot.update every loop", robot.updates == 3, robot.updates + " updates in 3 loops");
        }

        // Gamepads
        if (gamepad1.aPressed()) {
            aPresses++;
        }
        if (gamepad1.xPressed()) {
            gamepad1.rumble(300);
        }
        if (gamepad1.dpadUpPressed()) {
            gamepad1.setLedColor(1, 0, 0, 1000);
        }

        // Watchdog: block this hook on purpose
        if (gamepad1.yPressed()) {
            display.log.warn("Freezing onTick for 1.5 s on purpose");
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // put() overwriting in place
        long now = System.nanoTime();
        if (now - lastSecondNanos >= 1_000_000_000L) {
            lastSecondNanos = now;
            display.section("Display").put("Put every second", ++secondsPut);
        }


        if (limelight != null) {
            if (gamepad1.dpadLeftPressed()) {
                limelight.switchPipeline(0);
            }
            if (gamepad1.dpadRightPressed()) {
                limelight.switchPipeline(1);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------

    private void threadCensus() {
        int watchdogs = 0;
        int limelightThreads = 0;
        int background = 0;
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            String name = thread.getName();
            if (name.equals("HWW hook watchdog")) {
                watchdogs++;
            } else if (name.endsWith(" finder") || name.endsWith(" pipeline") || name.endsWith(" input sender")) {
                limelightThreads++;
            } else if (name.equals("HWW check background")) {
                background++;
            }
        }
        checks.check("No threads left from earlier runs", watchdogs == 1 && limelightThreads == 0 && background == 0,
                watchdogs + " watchdog (expect 1), " + limelightThreads + " Limelight, " + background + " check");
    }

    private void hubChecks() {
        List<Hub> hubs = hardware.hubs();
        StringBuilder names = new StringBuilder();
        for (Hub hub : hubs) {
            names.append(hub.getName()).append(hub.isControlHub() ? " (control)" : "").append("; ");
        }
        checks.check("Hubs found", !hubs.isEmpty(), names.toString());

        HardwareMap map = hardware.getHardwareMap();
        int compared = 0;
        int same = 0;
        String mismatch = "";
        for (Hub hub : hubs) {
            Set<Integer> configuredPorts = new HashSet<>();
            DcMotorController controller = map.tryGet(DcMotorController.class, hub.getName());
            if (controller != null) {
                for (DcMotor motor : map.getAll(DcMotor.class)) {
                    if (motor.getController() != controller) {
                        continue;
                    }
                    configuredPorts.add(motor.getPortNumber());
                    String name = map.getNamesOf(motor).iterator().next();
                    compared++;
                    if (hardware.motor(name) == hub.motor(motor.getPortNumber())) {
                        same++;
                    } else {
                        mismatch = name;
                    }
                }
            }
            if (freeHub == null) {
                for (int port = 0; port < 4; port++) {
                    if (!configuredPorts.contains(port)) {
                        freeHub = hub;
                        freePort = port;
                        break;
                    }
                }
            }
        }
        if (compared == 0) {
            checks.skip("Name and port give the same motor", "configure a motor (any name, any port)");
        } else {
            checks.check("Name and port give the same motor", same == compared,
                    same + "/" + compared + (mismatch.isEmpty() ? "" : "; not " + mismatch + " (config XML not re-read?)"));
        }

        if (freeHub == null) {
            checks.skip("Unconfigured motor port", "every motor port is configured");
        } else {
            SmartMotor unconfigured = freeHub.motor(freePort);
            int position = unconfigured.getPosition();
            checks.check("Unconfigured motor port", unconfigured.getName().contains("motor port"),
                    unconfigured.getName() + ", position " + position);
        }

    }

    private void batteryChecks() {
        double volts = hardware.getBatteryVoltage();
        checks.check("Battery reading", volts >= 7 && volts <= 20,
                Double.isNaN(volts) ? "no reading (running without a battery?)" : String.format(Locale.US, "%.2f V", volts));
        List<Hub> hubs = hardware.hubs();
        if (!hubs.isEmpty()) {
            int reads = 20;
            long start = System.nanoTime();
            for (int i = 0; i < reads; i++) {
                hubs.get(0).getModule().getInputVoltage(VoltageUnit.VOLTS);
            }
            double msPerRead = (System.nanoTime() - start) / 1e6 / reads;
            checks.info("Battery read cost", String.format(Locale.US, "%.2f ms per read (estimated a few ms)", msPerRead));
        }
        display.show("Battery", hardware::getBatteryVoltage, "V").decimals(2);
        display.show("Loop time", () -> loopMs, "ms");
    }

    private void gamepadSetup() {
        Display.Section pads = display.section("Gamepads");
        pads.put("Try", "before start: press A; hold B through START. After: A counts, X rumbles, dpad up lights red");
        pads.show("A presses during init", () -> initAPresses);
        pads.show("A presses after start", () -> aPresses);
        pads.show("Left stick Y", () -> gamepad1.leftStickY).decimals(2);
        checks.look("Gamepads", "A counts once per press; X rumbles; dpad up turns the light bar red");
    }

    private void displayChecks() {
        Display.Section section = display.section("Display");
        section.show("Units and 1 decimal", () -> 3.14159, "rpm");
        section.show("3 decimals", () -> 3.14159).decimals(3);
        section.show("NaN shows a dash", () -> Double.NaN);
        section.put("<b>Not bold</b>", "a < b & c");
        long initNanos = System.nanoTime();
        section.show("Fails for the first 3 s", () -> {
            if (System.nanoTime() - initNanos < 3_000_000_000L) {
                throw new IllegalStateException("on purpose");
            }
            return "recovered";
        });
        section.show("Shown while left bumper held", () -> "visible").whenever(() -> gamepad1.leftBumper);
        display.debug("Panels only: loop count", () -> loops);
        display.log.info("An info line");
        display.log.warn("A warning line (amber)");
        display.log.error("An error line (red)");
        checks.look("Display", "the sections read well, logs are coloured at the bottom, Panels shows 'Panels only'");
        checks.look("Watchdog", "press Y: a warning about onTick should appear on the Driver Station");
    }

    private void limelightSetup() {
        try {
            limelight = hardware.limelight();
        } catch (IllegalStateException e) {
            checks.skip("Limelight", e.getMessage());
            return;
        }
        checks.check("hardware.limelight() returns at once", true, limelight.getRaw() == null ? "not found yet, searching" : "found");
        Display.Section section = display.section("Limelight");
        section.show("Found", () -> limelight.getRaw() != null);
        section.show("Connected", limelight::isConnected);
        section.show("Since last result", () -> limelight.getTimeSinceLastResultMs() == Long.MAX_VALUE
                ? "never" : limelight.getTimeSinceLastResultMs() + " ms");
        section.show("Pipeline asked / running", () -> limelight.getRequestedPipeline() + " / "
                + (limelight.isConnected() ? String.valueOf(limelight.getResult().getPipelineIndex()) : "-"));
        section.show("Tags seen", () -> limelight.getResult().getFiducials().size());
        section.show("MegaTag1 yaw / pitch / roll", () -> limelight.getResult().getBotPoseMT1()
                .map(bot -> String.format(Locale.US, "%.1f / %.1f / %.1f", bot.getPose().yaw(), bot.getPose().pitch(), bot.getPose().roll()))
                .orElse("-"));
        section.put("Try", "dpad left/right: pipeline 0/1. Unplug and replug: it reconnects on the same pipeline. "
                + "Tilt the camera at a tag: do pitch and roll change the way you'd expect?");
        checks.look("Limelight", "see the Limelight section");
    }
}
