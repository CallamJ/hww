package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.configuration.typecontainers.MotorConfigurationType;
import org.firstinspires.ftc.robotcore.external.navigation.Rotation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HardwareAndHubTest {
    @Test
    void analogEncoderResetHandlesSmallDownwardNoiseWithout360Jump() {
        AnalogInput raw = mock(AnalogInput.class);
        when(raw.getMaxVoltage()).thenReturn(3.3);
        double[] volts = {1.65}; // 180 deg
        when(raw.getVoltage()).thenAnswer(inv -> volts[0]);

        SmartAnalogInput input = new SmartAnalogInput(raw, "enc");
        input.setCachingStrategy(Caching.Strategy.ALWAYS_UPDATE);
        AnalogEncoder encoder = new AnalogEncoder(input);

        encoder.reset();
        // Tiny downward noise (equivalent to -0.5 deg) wraps getAngle() to ~359.5 deg
        volts[0] = 1.65 - (0.5 / 360.0) * 3.3;
        assertEquals(-0.5, encoder.getTotalAngle(), 1e-3);
    }

    @Test
    void hubVelocityControlResumesAfterHubReset() {
        DcMotorEx raw = mockMotor();
        when(raw.getMode()).thenReturn(DcMotor.RunMode.RUN_USING_ENCODER);
        SmartMotor motor = new SmartMotor(raw, "shooter", () -> 1L);
        HubVelocityControl control = motor.hubVelocityControl().tolerance(20).build();

        control.setTarget(1000);
        control.update();
        control.update();
        verify(raw, times(1)).setVelocity(1000);

        motor.resetHubCount();
        control.update();
        verify(raw, times(2)).setVelocity(1000);
    }

    private static DcMotorEx mockMotor() {
        DcMotorEx raw = mock(DcMotorEx.class);
        MotorConfigurationType type = mock(MotorConfigurationType.class);
        when(type.getOrientation()).thenReturn(Rotation.CW);
        when(raw.getMotorType()).thenReturn(type);
        when(raw.getDirection()).thenReturn(DcMotorSimple.Direction.FORWARD);
        return raw;
    }
}
