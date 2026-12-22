package dev.cjomaa.hww.utilities;

import android.content.Context;
import android.content.SharedPreferences;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PersistentStorageTest {
    private static final Map<String, String> STORE = new HashMap<>();

    @BeforeAll
    static void useAMapAsStorage() {
        SharedPreferences prefs = mock(SharedPreferences.class);
        when(prefs.getString(anyString(), any())).thenAnswer(
                call -> STORE.getOrDefault(call.<String>getArgument(0), call.getArgument(1)));
        Context context = mock(Context.class);
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(prefs);
        PersistentStorage.init(new HardwareMap(context, null));
    }

    @Test
    void anObjectThatNoLongerFitsReadsAsNull() {
        STORE.put("settings", "{\"height\":\"tall\"}");
        assertNull(PersistentStorage.getObject("settings", Settings.class));

        STORE.put("settings", "{\"height\":4.5}");
        Settings settings = PersistentStorage.getObject("settings", Settings.class);
        assertEquals(4.5, settings.height, 1e-9);
    }

    private static class Settings {
        double height;
    }
}
