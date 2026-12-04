package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.Display;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.DeviceNotFoundException;
import org.firstinspires.ftc.teamcode.hardware.Hub;
import org.firstinspires.ftc.teamcode.hardware.PositionControl;
import org.firstinspires.ftc.teamcode.hardware.SmartMotor;
import org.firstinspires.ftc.teamcode.hardware.VelocityControl;
import org.firstinspires.ftc.teamcode.hardware.controllers.PID;
import org.firstinspires.ftc.teamcode.hardware.controllers.VelocityPID;

import java.util.Locale;

import static org.firstinspires.ftc.teamcode.commands.Commands.instant;
import static org.firstinspires.ftc.teamcode.commands.Commands.sequence;
import static org.firstinspires.ftc.teamcode.commands.Commands.waitSeconds;

/**
 * TEMPORARY: checks the controls on real motors. Delete when done. No robot config needed.
 * Plug motors with their encoder cables into the Control Hub: port 0 for position, port 1 for speed.
 * With one motor, run this twice and move the cable. Nothing should be attached to the shafts.
 * <p>
 * Gamepad 1: dpad up/down move port 0 by +/-1000 ticks (the first press checks the encoder direction
 * with a short nudge). Hold right bumper and squeeze the right trigger to spin port 1 by hand
 * (velocity multiple-of-20 check; try several speeds). Press A to measure port 1 and run it under
 * VelocityControl.
 */
@TeleOp(name = "HWW Check: Motors", group = "HWW checks")
public class HwwCheckMotors extends TeleOpCore {
    private static final double TOLERANCE_TICKS = 20;

    private Checks checks;
    private SmartMotor positionMotor;
    private SmartMotor velocityMotor;

    // Port 0: position
    private enum PositionPhase { WAITING, NUDGING, READY, REFUSED }
    private PositionPhase positionPhase = PositionPhase.WAITING;
    private long phaseStartNanos;
    private int nudgeStart;
    private double pendingMove;
    private PositionControl position;
    private Command move;
    private double moveTarget;
    private double moveDirection;
    private long moveStartNanos;
    private double maxOvershoot;
    private boolean moveReported;
    private long holdUntilNanos;
    private double holdMaxError;

    // Port 1: speed
    private enum VelocityPhase { RAW, MEASURING, CONTROLLED }
    private VelocityPhase velocityPhase = VelocityPhase.RAW;
    private int samples;
    private int offGrid;
    private double maxSpeed;
    private double minBattery = Double.NaN;
    private double measureSum;
    private int measureCount;
    private double kV = Double.NaN;
    private double referenceVolts = Double.NaN;
    private double target;
    private VelocityControl velocity;
    private long spinUpStartNanos;
    private double holdWorst;
    private boolean holding;

    @Override
    protected void onInitialize() {
        checks = new Checks(display);
        Hub hub;
        try {
            hub = hardware.controlHub();
        } catch (DeviceNotFoundException e) {
            hub = hardware.hubs().get(0);
        }
        positionMotor = hub.motor(0);
        velocityMotor = hub.motor(1);
        // Ports not in the config keep whatever mode the last opmode left them in
        positionMotor.getRaw().setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        velocityMotor.getRaw().setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        display.put("Setup", "motors with encoders on " + hub.getName() + " ports 0 (position) and 1 (speed), shafts free");

        Display.Section pos = display.section("Port 0: position");
        pos.put("Try", "dpad up/down: move +/-1000 ticks");
        pos.show("Phase", () -> positionPhase);
        pos.show("Position", () -> position != null ? position.getPosition() : positionMotor.getPosition(), "ticks").decimals(0);
        pos.show("Target", () -> position != null ? position.getTarget() : Double.NaN, "ticks").decimals(0);
        pos.show("Setpoint", () -> position != null ? position.getSetpoint().getPosition() : Double.NaN, "ticks").decimals(0);
        pos.show("Power", () -> position != null ? position.getPower() : positionMotor.getPower()).decimals(2);
        pos.show("Busy", () -> position != null && position.isBusy());

        Display.Section vel = display.section("Port 1: speed");
        vel.put("Try", "hold right bumper + right trigger to spin; A: measure, then run under control");
        vel.show("Phase", () -> velocityPhase);
        vel.show("Speed", velocityMotor::getVelocity, "ticks/s").decimals(0);
        vel.show("Target", () -> velocity != null ? velocity.getTarget() : Double.NaN, "ticks/s").decimals(0);
        vel.show("Ramped target", () -> velocity != null ? velocity.getCommandedVelocity() : Double.NaN, "ticks/s").decimals(0);
        vel.show("Power", () -> velocity != null ? velocity.getPower() : velocityMotor.getPower()).decimals(3);
        vel.show("kV (power per tick/s)", () -> kV).decimals(6);
        vel.show("Reference / battery", () -> String.format(Locale.US, "%.2f / %.2f V", referenceVolts, hardware.getBatteryVoltage()));
        vel.show("Lowest battery while spinning", () -> minBattery, "V").decimals(2);

        checks.look("PositionControl", "press dpad up");
        checks.look("Encoder velocity is a multiple of 20", "hold right bumper + right trigger, at several speeds");
        checks.look("VelocityControl", "press A");
    }

    @Override
    protected void onTick() {
        positionTick();
        velocityTick();
    }

    // ---------------------------------------------------------------------------------------------
    // Port 0
    // ---------------------------------------------------------------------------------------------

    private void positionTick() {
        double asked = gamepad1.dpadUpPressed() ? 1000 : gamepad1.dpadDownPressed() ? -1000 : 0;
        long now = System.nanoTime();
        switch (positionPhase) {
            case WAITING:
                if (asked != 0) {
                    // Check the encoder counts up with positive power before handing it to a control
                    pendingMove = asked;
                    nudgeStart = positionMotor.getPosition();
                    positionMotor.setPower(0.3);
                    phaseStartNanos = now;
                    positionPhase = PositionPhase.NUDGING;
                }
                break;
            case NUDGING:
                if (now - phaseStartNanos < 250_000_000L) {
                    break;
                }
                positionMotor.setPower(0);
                int moved = positionMotor.getPosition() - nudgeStart;
                if (Math.abs(moved) <= 10) {
                    checks.check("Encoder direction", false, "no counts from port 0: is a motor plugged in, with its encoder cable?");
                    positionPhase = PositionPhase.WAITING;
                } else if (moved < 0) {
                    checks.check("Encoder direction", false, "counts go DOWN with positive power (" + moved
                            + "): a control would run away. Use positionControl(motor.getEncoder()::getPosition) with the encoder reversed");
                    positionPhase = PositionPhase.REFUSED;
                } else {
                    checks.check("Encoder direction", true, "positive power counts up (" + moved + " ticks)");
                    position = positionMotor.positionControl()
                            .controller(PID.builder().kP(0.003).kD(0.0001).kS(0.05).deadband(5).build())
                            .profile(1000, 2000).kV(1.0 / 2800)
                            .tolerance(TOLERANCE_TICKS)
                            .build();
                    positionPhase = PositionPhase.READY;
                    startMove(pendingMove);
                }
                break;
            case READY:
                if (asked != 0) {
                    startMove(asked);
                }
                trackMove(now);
                break;
            default:
                break;
        }
    }

    private void startMove(double delta) {
        double from = Double.isNaN(position.getTarget()) ? position.getPosition() : position.getTarget();
        moveTarget = from + delta;
        moveDirection = Math.signum(delta);
        maxOvershoot = 0;
        moveReported = false;
        holdUntilNanos = 0;
        moveStartNanos = System.nanoTime();
        move = position.moveTo(moveTarget);
        schedule(move);
    }

    private void trackMove(long now) {
        if (move == null) {
            return;
        }
        maxOvershoot = Math.max(maxOvershoot, (position.getPosition() - moveTarget) * moveDirection);
        double seconds = (now - moveStartNanos) / 1e9;
        if (!moveReported && !isScheduled(move)) {
            moveReported = true;
            checks.check("PositionControl moveTo", Math.abs(position.getError()) <= TOLERANCE_TICKS && seconds < 4,
                    String.format(Locale.US, "arrived in %.2f s (about 1.5 s planned), %.0f ticks off, overshot %.0f",
                            seconds, Math.abs(position.getError()), Math.max(0, maxOvershoot)));
            holdUntilNanos = now + 1_000_000_000L;
            holdMaxError = 0;
        } else if (!moveReported && seconds > 6) {
            moveReported = true;
            cancel(move);
            checks.check("PositionControl moveTo", false, String.format(Locale.US, "didn't arrive in 6 s, %.0f ticks off", position.getError()));
        }
        if (holdUntilNanos != 0) {
            holdMaxError = Math.max(holdMaxError, Math.abs(position.getError()));
            if (now >= holdUntilNanos) {
                holdUntilNanos = 0;
                checks.check("PositionControl holds", holdMaxError <= 2 * TOLERANCE_TICKS,
                        String.format(Locale.US, "worst %.0f ticks over 1 s; twist the shaft and it should push back", holdMaxError));
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Port 1
    // ---------------------------------------------------------------------------------------------

    private void velocityTick() {
        long now = System.nanoTime();
        switch (velocityPhase) {
            case RAW:
                boolean spinning = gamepad1.rightBumper;
                velocityMotor.setPower(spinning ? gamepad1.rightTrigger : 0);
                if (spinning) {
                    sampleRawVelocity();
                }
                if (gamepad1.aPressed()) {
                    velocityPhase = VelocityPhase.MEASURING;
                    phaseStartNanos = now;
                    measureSum = 0;
                    measureCount = 0;
                    velocityMotor.setPower(0.5);
                }
                break;
            case MEASURING:
                double elapsed = (now - phaseStartNanos) / 1e9;
                if (elapsed > 1.0) {
                    measureSum += velocityMotor.getVelocity();
                    measureCount++;
                }
                if (elapsed >= 1.5) {
                    velocityMotor.setPower(0);
                    double speed = measureSum / Math.max(1, measureCount);
                    if (speed < 50) {
                        checks.check("VelocityControl", false, speed < -50
                                ? "port 1 counts down with positive power; a control can't hold speed like that"
                                : "port 1 didn't spin: is a motor plugged in, with its encoder cable?");
                        velocityPhase = VelocityPhase.RAW;
                        break;
                    }
                    kV = 0.5 / speed;
                    referenceVolts = hardware.getBatteryVoltage();
                    target = 0.6 * speed;
                    velocity = velocityMotor.velocityControl()
                            .controller(VelocityPID.builder().kV(kV).kP(kV * 0.5).build())
                            .referenceVoltage(Double.isNaN(referenceVolts) ? 12 : referenceVolts)
                            .maxAcceleration(speed * 2)
                            .tolerance(Math.max(30, 0.08 * target))
                            .build();
                    velocityPhase = VelocityPhase.CONTROLLED;
                    checks.info("Measured port 1", String.format(Locale.US, "%.0f ticks/s at half power", speed));
                    runVelocitySequence();
                }
                break;
            case CONTROLLED:
                if (holding) {
                    holdWorst = Math.max(holdWorst, Math.abs(velocity.getVelocity() - target));
                }
                if (gamepad1.aPressed()) {
                    runVelocitySequence();
                }
                break;
            default:
                break;
        }
    }

    private void runVelocitySequence() {
        schedule(sequence(
                instant(() -> spinUpStartNanos = System.nanoTime()),
                velocity.spinUpTo(target),
                instant(() -> {
                    double seconds = (System.nanoTime() - spinUpStartNanos) / 1e9;
                    checks.check("VelocityControl spinUpTo", seconds < 2.5,
                            String.format(Locale.US, "up to %.0f ticks/s in %.2f s (ramp alone takes %.2f s)", target, seconds, target / (target / 0.6 * 2)));
                    holding = true;
                    holdWorst = 0;
                }),
                waitSeconds(2),
                instant(() -> {
                    holding = false;
                    checks.check("VelocityControl holds speed", holdWorst <= 0.1 * target,
                            String.format(Locale.US, "worst %.0f ticks/s off over 2 s (%.0f%%)", holdWorst, 100 * holdWorst / target));
                }),
                velocity.spinDown(),
                instant(() -> checks.check("VelocityControl spinDown", Math.abs(velocity.getVelocity()) < Math.max(30, 0.08 * target),
                        String.format(Locale.US, "stopped at %.0f ticks/s", velocity.getVelocity())))));
        checks.look("Voltage compensation", "Power should rise a little as the battery sags; Reference / battery shows both");
    }

    private void sampleRawVelocity() {
        double battery = hardware.getBatteryVoltage();
        if (!Double.isNaN(battery)) {
            minBattery = Double.isNaN(minBattery) ? battery : Math.min(minBattery, battery);
        }
        double speed = velocityMotor.getRaw().getVelocity();
        if (speed == 0) {
            return;
        }
        samples++;
        maxSpeed = Math.max(maxSpeed, Math.abs(speed));
        if (Math.rint(speed) != speed || ((long) speed) % 20 != 0) {
            offGrid++;
        }
        if (samples >= 200) {
            checks.check("Encoder velocity is a multiple of 20", offGrid == 0,
                    String.format(Locale.US, "%d of %d samples off, up to %.0f ticks/s", offGrid, samples, maxSpeed));
        }
    }
}
