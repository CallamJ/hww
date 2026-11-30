package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.robotcore.hardware.HardwareDevice;
import com.qualcomm.robotcore.hardware.HardwareMap;

import java.util.Set;
import java.util.TreeSet;

/**
 * Thrown when a device or hub that was asked for does not exist on this robot.
 */
public class DeviceNotFoundException extends RuntimeException {
    public DeviceNotFoundException(String message) {
        super(message);
    }

    /**
     * Builds the exception for a failed name lookup. The message says whether the name exists under
     * a different type, or else lists the names that are configured for the requested type.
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
