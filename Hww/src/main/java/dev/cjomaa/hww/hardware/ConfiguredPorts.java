package dev.cjomaa.hww.hardware;

import com.qualcomm.ftccommon.configuration.RobotConfigFile;
import com.qualcomm.ftccommon.configuration.RobotConfigFileManager;
import com.qualcomm.robotcore.hardware.configuration.ControllerConfiguration;
import com.qualcomm.robotcore.hardware.configuration.DeviceConfiguration;
import com.qualcomm.robotcore.hardware.configuration.EthernetOverUsbConfiguration;
import com.qualcomm.robotcore.hardware.configuration.LynxConstants;
import com.qualcomm.robotcore.hardware.configuration.LynxI2cDeviceConfiguration;
import com.qualcomm.robotcore.hardware.configuration.LynxModuleConfiguration;
import com.qualcomm.robotcore.hardware.configuration.LynxUsbDeviceConfiguration;
import com.qualcomm.robotcore.hardware.configuration.ReadXMLFileHandler;
import com.qualcomm.robotcore.hardware.configuration.RhspModuleConfiguration;
import com.qualcomm.robotcore.util.RobotLog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which device names the active robot configuration puts on each hub port, and which configured
 * Limelight is at each address.
 * <p>
 * The SDK builds the {@code HardwareMap} from this same configuration file but doesn't expose the
 * port each name was assigned to, so it is re-read here. If the file can't be read, every port
 * looks unconfigured and a warning is logged.
 */
final class ConfiguredPorts {
    private static final String TAG = "ConfiguredPorts";

    enum Kind {
        MOTOR("motor port", LynxConstants.NUMBER_OF_MOTORS),
        SERVO("servo port", LynxConstants.NUMBER_OF_SERVO_CHANNELS),
        ANALOG("analog port", LynxConstants.NUMBER_OF_ANALOG_INPUTS),
        DIGITAL("digital port", LynxConstants.NUMBER_OF_DIGITAL_IOS),
        I2C("I2C bus", LynxConstants.NUMBER_OF_I2C_BUSSES);

        final String label;
        final int count;

        Kind(String label, int count) {
            this.label = label;
            this.count = count;
        }
    }

    private final Map<String, List<String>> names;
    private final Map<String, String> limelights;

    private ConfiguredPorts(Map<String, List<String>> names, Map<String, String> limelights) {
        this.names = names;
        this.limelights = limelights;
    }

    static ConfiguredPorts load() {
        Map<String, List<String>> names = new HashMap<>();
        Map<String, String> limelights = new HashMap<>();
        try {
            RobotConfigFile file = new RobotConfigFileManager().getActiveConfig();
            List<ControllerConfiguration> controllers = new ReadXMLFileHandler().parse(file.getXml());
            for (ControllerConfiguration<?> controller : controllers) {
                if (controller instanceof EthernetOverUsbConfiguration) {
                    EthernetOverUsbConfiguration ethernet = (EthernetOverUsbConfiguration) controller;
                    if (ethernet.isEnabled() && ethernet.getIpAddress() != null) {
                        limelights.put(ethernet.getIpAddress().getHostAddress(), ethernet.getName());
                    }
                    continue;
                }
                if (!(controller instanceof LynxUsbDeviceConfiguration)) {
                    continue;
                }
                for (RhspModuleConfiguration module : ((LynxUsbDeviceConfiguration) controller).getModules()) {
                    if (!(module instanceof LynxModuleConfiguration)) {
                        continue;
                    }
                    LynxModuleConfiguration hub = (LynxModuleConfiguration) module;
                    addPorts(names, hub.getName(), Kind.MOTOR, hub.getMotors());
                    addPorts(names, hub.getName(), Kind.SERVO, hub.getServos());
                    addPorts(names, hub.getName(), Kind.ANALOG, hub.getAnalogInputs());
                    addPorts(names, hub.getName(), Kind.DIGITAL, hub.getDigitalDevices());
                    for (LynxI2cDeviceConfiguration device : hub.getI2cDevices()) {
                        add(names, hub.getName(), Kind.I2C, device.getBus(), device);
                    }
                }
            }
        } catch (Exception e) {
            RobotLog.ww(TAG, e,
                    "Could not read the active robot configuration; hub port lookups will treat every port as unconfigured");
            names.clear();
            limelights.clear();
        }
        return new ConfiguredPorts(names, limelights);
    }

    /**
     * @return the configured device names on the given port, or an empty list if nothing is configured there.
     * Only I2C buses can hold more than one device.
     */
    List<String> namesAt(String hubName, Kind kind, int port) {
        List<String> found = names.get(key(hubName, kind, port));
        return found == null ? Collections.<String>emptyList() : found;
    }

    /** @return the configured name of the Limelight at {@code address}, or null if none is configured there. */
    String limelightAt(String address) {
        return limelights.get(address);
    }

    private static void addPorts(Map<String, List<String>> names, String hubName, Kind kind,
                                 List<DeviceConfiguration> devices) {
        for (DeviceConfiguration device : devices) {
            add(names, hubName, kind, device.getPort(), device);
        }
    }

    private static void add(Map<String, List<String>> names, String hubName, Kind kind, int port,
                            DeviceConfiguration device) {
        if (!device.isEnabled()) {
            return;
        }
        String key = key(hubName, kind, port);
        List<String> list = names.get(key);
        if (list == null) {
            list = new ArrayList<>();
            names.put(key, list);
        }
        list.add(device.getName());
    }

    private static String key(String hubName, Kind kind, int port) {
        return hubName + '\u0000' + kind + '\u0000' + port;
    }
}
