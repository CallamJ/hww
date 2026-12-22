package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.DistanceSensor;
import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ColorSensorTest {
    private interface ColorAndDistance extends NormalizedColorSensor, DistanceSensor {
    }

    @Test
    void hueAverageStaysRedAcrossZero() {
        HueAverage filter = new HueAverage(2);
        assertEquals(358.0, filter.compute(358.0), 1e-6);
        double average = filter.compute(2.0);
        assertTrue(average < 1.0 || average > 359.0, "Expected red near 0°, got " + average);
        assertEquals(6.0, filter.compute(10.0), 1e-6);
    }

    @Test
    void colorSensorReadsOnlyWhatIsUsed() {
        ColorAndDistance raw = mock(ColorAndDistance.class);
        when(raw.getNormalizedColors()).thenReturn(new NormalizedRGBA());

        SmartColorSensor sensor = new SmartColorSensor(raw, "color");
        for (Caching cache : sensor.getCaches()) {
            cache.invalidateCache();
        }
        verify(raw, never()).getNormalizedColors();

        sensor.getNormalizedColors();
        sensor.getNormalizedColors();
        verify(raw, times(1)).getNormalizedColors();
        verify(raw, never()).getDistance(any());
    }
}
