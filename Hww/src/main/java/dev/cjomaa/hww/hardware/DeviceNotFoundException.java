package dev.cjomaa.hww.hardware;

import com.qualcomm.robotcore.hardware.HardwareDevice;
import com.qualcomm.robotcore.hardware.HardwareMap;

import java.util.Set;
import java.util.TreeSet;

/**
 * Indicates that a hardware lookup found no matching device or hub.
 */
public class DeviceNotFoundException extends RuntimeException {
    public DeviceNotFoundException(String message) {
        super(message);
    }

    /**
     * Identifies a type mismatch for an existing name. For a missing name, lists the configured devices of
     * the requested type.
     */
    static DeviceNotFoundException forName(HardwareMap hardwareMap, Class<?> type, String name) {
        HardwareDevice other = hardwareMap.tryGet(HardwareDevice.class, name);
        if (other != null) {
            return new DeviceNotFoundException(String.format(
                    "\"%s\" is configured as a %s, not a %s.",
                    name, other.getClass().getSimpleName(), type.getSimpleName()));
        }

        Set<String> names = new TreeSet<>();
        for (Object device : hardwareMap.getAll(type)) {
            names.addAll(hardwareMap.getNamesOf((HardwareDevice) device));
        }
        return new DeviceNotFoundException(String.format(
                "No %s named \"%s\" in the active robot configuration. Configured %s devices: %s",
                type.getSimpleName(), name, type.getSimpleName(), names.isEmpty() ? "none" : names));
    }
}
