package dev.cjomaa.hww.hardware;

import dev.cjomaa.hww.hardware.controllers.PID;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class ControlsSafetyTest {
    private final double[] position = {0};
    private final AtomicLong nanos = new AtomicLong();

    private PositionControl.Builder positionControl() {
        return new PositionControl.Builder(
                Collections.emptyList(), power -> {}, () -> position[0], ControlResolution.UNKNOWN, () -> {})
                .controller(PID.builder().kP(0.01).build())
                .tolerance(1)
                .clock(nanos::get);
    }

    private void advanceSeconds(double seconds) {
        nanos.addAndGet((long) (seconds * 1e9));
    }

    @Test
    void profileClockStartsOnTheFirstUpdate() {
        PositionControl control = positionControl().profile(100, 100).build();
        control.setTarget(200);
        advanceSeconds(5);   // the rest of onInitialize()
        assertEquals(0.0, control.getSetpoint().getPosition(), 1e-6);
        assertTrue(control.isBusy());

        position[0] = 20;   // moved by hand or gravity since then
        control.update();
        assertEquals(20.0, control.getSetpoint().getPosition(), 1e-6);
        advanceSeconds(0.5);
        control.update();
        assertEquals(32.5, control.getSetpoint().getPosition(), 1e-6);
    }

    @Test
    void profileKeepsItsSpeedWhenTheSensorWrapsAround() {
        position[0] = 310;
        PositionControl control = positionControl().travel(Travel.continuous()).profile(100, 100).build();
        control.setTarget(50);
        control.update();
        advanceSeconds(1);
        position[0] = 1;   // 361, read by a sensor that starts again at 0
        control.update();
        assertEquals(50.0, control.getTarget(), 1e-6);
        assertEquals(0.0, control.getSetpoint().getPosition(), 1e-6);
        assertEquals(100.0, control.getSetpoint().getVelocity(), 1e-6);
    }

    @Test
    void retargetingARunningProfileKeepsItsSpeedAndClock() {
        PositionControl control = positionControl().profile(100, 100).build();
        control.setTarget(200);
        control.update();
        advanceSeconds(0.5);
        control.setTarget(300);   // at 12.5, moving at 50
        advanceSeconds(0.1);
        control.update();
        assertEquals(18.0, control.getSetpoint().getPosition(), 1e-6);
    }

    @Test
    void profileReplansWhenContinuousTravelTurnsTheOtherWay() {
        PositionControl control = positionControl().travel(Travel.continuous()).profile(100, 100).build();
        control.setTarget(90);
        control.update();
        advanceSeconds(0.5);
        position[0] = -110;   // pushed more than half a turn away
        control.update();
        assertEquals(-270.0, control.getTarget(), 1e-6);
        assertEquals(-110.0, control.getSetpoint().getPosition(), 1e-6);

        advanceSeconds(10);
        position[0] = -70;   // and again once the profile has finished
        control.update();
        assertEquals(90.0, control.getTarget(), 1e-6);
        assertEquals(90.0, control.getSetpoint().getPosition(), 1e-6);
    }
}
