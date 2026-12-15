package dev.cjomaa.hww.hardware;

import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DigitalChannel;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.TouchSensor;
import com.qualcomm.robotcore.hardware.configuration.LynxConstants;
import com.qualcomm.robotcore.util.RobotLog;
import org.firstinspires.ftc.robotcore.internal.usb.EthernetOverUsbSerialNumber;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.navigation.VoltageUnit;
import dev.cjomaa.hww.utilities.Pose;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.UnknownHostException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The robot's hardware for one opmode run. Devices can be fetched two ways:
 * <ul>
 *   <li>By robot configuration name: {@code hardware.motor("intake")}. Throws
 *   {@link DeviceNotFoundException} if the name isn't configured as that type.</li>
 *   <li>By hub port, without configuring anything: {@code hardware.controlHub().motor(2)}.
 *   See {@link Hub}.</li>
 * </ul>
 * Asking for the same device twice, by either route, returns the same object, so encoder offsets
 * and caches are shared. The first call creates the device.
 * <p>
 * This class only hands out general device types. Sensor- or vendor-specific classes wrap one of
 * them, e.g. {@code GoBilda.ledIndicator(hardware.servo("led"))} or
 * {@code Rev.potentiometer(hub.analog(1))}. Wrappers read through the general
 * device's cache, so they need no registration here.
 */
public class Hardware {
    private static final String TAG = "Hardware";

    private final HardwareMap hardwareMap;
    private final ConfiguredPorts configuredPorts;
    private final List<Hub> hubs;
    private final Hub controlHub;
    private final List<Hub> expansionHubs = new ArrayList<>();
    private final Map<DeviceKey, Device> devices = new HashMap<>();
    private final List<Caching> caches = new ArrayList<>();
    private final List<Map.Entry<String, Runnable>> closeActions = new ArrayList<>();
    private final List<Updatable> controls = new ArrayList<>();
    private final BatteryMonitor battery = new BatteryMonitor(this::readBatteryVoltage, System::nanoTime);
    private long loop;
    /** Registry key for a Limelight that {@link #limelight()} is still looking for. */
    private static final Object USB_LIMELIGHT_SEARCH = new Object();
    private SmartLimelight3A usbLimelight;
    private volatile boolean warnedAboutSeveralLimelights;

    public Hardware(HardwareMap hardwareMap) {
        this.hardwareMap = hardwareMap;
        this.configuredPorts = ConfiguredPorts.load();

        List<LynxModule> modules = hardwareMap.getAll(LynxModule.class);
        LynxModule controlModule = findControlHubModule(modules);

        List<Hub> hubs = new ArrayList<>();
        Hub controlHub = null;
        for (LynxModule module : modules) {
            module.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);
            Hub hub = new Hub(this, hardwareMap, configuredPorts, module, module == controlModule);
            hubs.add(hub);
            if (hub.isControlHub()) {
                controlHub = hub;
            } else {
                expansionHubs.add(hub);
            }
        }
        this.hubs = Collections.unmodifiableList(hubs);
        this.controlHub = controlHub;
    }

    // ---------------------------------------------------------------------------------------------
    // Hubs
    // ---------------------------------------------------------------------------------------------

    /** @return the SDK hardware map, for libraries that need one, e.g. Pedro's {@code Constants.create(hardware.getHardwareMap())}. */
    public HardwareMap getHardwareMap() {
        return hardwareMap;
    }

    public Hub controlHub() {
        if (controlHub == null) {
            throw new DeviceNotFoundException("No Control Hub found. Connected hubs: " + hubs);
        }
        return controlHub;
    }

    /**
     * @throws DeviceNotFoundException if no Expansion Hub is connected.
     * @throws IllegalStateException if more than one is; use {@link #hubs()} then.
     */
    public Hub expansionHub() {
        if (expansionHubs.isEmpty()) {
            throw new DeviceNotFoundException("No Expansion Hub found. Connected hubs: " + hubs);
        }
        if (expansionHubs.size() > 1) {
            throw new IllegalStateException(
                    "More than one Expansion Hub is connected " + expansionHubs + "; use hubs() to pick one.");
        }
        return expansionHubs.get(0);
    }

    public List<Hub> hubs() {
        return hubs;
    }

    // ---------------------------------------------------------------------------------------------
    // Devices by robot configuration name
    // ---------------------------------------------------------------------------------------------

    public SmartMotor motor(String name) {
        return obtain(SmartMotor.class, name, () -> new SmartMotor(lookup(DcMotorEx.class, name), name));
    }

    /**
     * The encoder on the port of the motor configured as {@code name}, standing alone: it counts the
     * way the hub does, and nothing done to that port's motor changes it (see {@link SmartEncoder}).
     * For an encoder that borrows a motor's port, such as a dead wheel. The same object every time;
     * for the motor's own encoder, use {@code motor(name).getEncoder()}.
     */
    public SmartEncoder encoder(String name) {
        return motor(name).separateEncoder();
    }

    /**
     * These configured motors as one {@link MotorGroup}, measured by the first one's encoder unless
     * {@link MotorGroup#averaged()}: {@code hardware.motors("liftLeft", "liftRight")}.
     */
    public MotorGroup motors(String firstName, String... otherNames) {
        SmartMotor[] others = new SmartMotor[otherNames.length];
        for (int i = 0; i < otherNames.length; i++) {
            others[i] = motor(otherNames[i]);
        }
        return MotorGroup.of(motor(firstName), others);
    }

    public SmartServo servo(String name) {
        return obtain(SmartServo.class, name, () -> new SmartServo(lookup(Servo.class, name), name));
    }

    public SmartCRServo crServo(String name) {
        return obtain(SmartCRServo.class, name, () -> new SmartCRServo(lookup(CRServo.class, name), name));
    }

    /** These configured CR servos as one {@link CRServoGroup}. */
    public CRServoGroup crServos(String firstName, String... otherNames) {
        SmartCRServo[] others = new SmartCRServo[otherNames.length];
        for (int i = 0; i < otherNames.length; i++) {
            others[i] = crServo(otherNames[i]);
        }
        return CRServoGroup.of(crServo(firstName), others);
    }

    public SmartAnalogInput analog(String name) {
        return obtain(SmartAnalogInput.class, name, () -> new SmartAnalogInput(lookup(AnalogInput.class, name), name));
    }

    public SmartDigitalChannel digital(String name) {
        return obtain(SmartDigitalChannel.class, name,
                () -> new SmartDigitalChannel(lookup(DigitalChannel.class, name), name));
    }

    public SmartTouchSensor touchSensor(String name) {
        return obtain(SmartTouchSensor.class, name, () -> new SmartTouchSensor(lookup(TouchSensor.class, name), name));
    }

    public SmartColorSensor colorSensor(String name) {
        return obtain(SmartColorSensor.class, name,
                () -> new SmartColorSensor(lookup(NormalizedColorSensor.class, name), name));
    }

    public SmartCamera camera(String name, Pose pose) {
        return obtain(SmartCamera.class, name,
                () -> new SmartCamera(lookup(CameraName.class, name), name, pose, this::onClose));
    }

    public SmartLimelight3A limelight(String name) {
        return obtain(SmartLimelight3A.class, name, () -> {
            SmartLimelight3A limelight = new SmartLimelight3A(name, lookup(Limelight3A.class, name));
            onClose(name, () -> closeLimelight(limelight));
            return limelight;
        });
    }

    /**
     * The Limelight plugged in over USB, without configuring it. It is found the same way the
     * configuration screen's scan finds it, and if it is configured, this returns the same object as
     * {@link #limelight(String)}.
     * <p>
     * This never waits. A Limelight takes a while to boot after the robot powers on; until it shows up,
     * this one keeps looking in the background and reports no results, then starts working by itself.
     * Call {@link SmartLimelight3A#waitUntilConnected} if you'd rather wait.
     *
     * @throws IllegalStateException if more than one is connected; use {@link #limelightAt(String)} then.
     */
    public SmartLimelight3A limelight() {
        if (usbLimelight != null) {
            return usbLimelight;
        }
        List<String> addresses = findLimelightAddresses();
        if (addresses.size() > 1) {
            throw new IllegalStateException(
                    "More than one Limelight is connected " + addresses + "; use limelightAt(address) to pick one.");
        }
        if (addresses.size() == 1) {
            usbLimelight = limelightAt(addresses.get(0));
        } else {
            usbLimelight = obtain(SmartLimelight3A.class, USB_LIMELIGHT_SEARCH, () -> {
                SmartLimelight3A limelight = new SmartLimelight3A("Limelight", this::findUsbLimelight);
                onClose("Limelight", () -> closeLimelight(limelight));
                return limelight;
            });
        }
        return usbLimelight;
    }

    /**
     * The Limelight at {@code address}, e.g. {@code "172.29.0.1"}, without configuring it. If one is
     * configured at that address, this returns the same object as {@link #limelight(String)}. Like
     * the others, it never waits: results start whenever the Limelight answers.
     *
     * @param address an IPv4 address in dotted form; host names aren't looked up.
     */
    public SmartLimelight3A limelightAt(String address) {
        InetAddress ip = parseIpv4(address);
        String configured = configuredPorts.limelightAt(ip.getHostAddress());
        if (configured != null) {
            return limelight(configured);
        }
        String label = "Limelight at " + ip.getHostAddress();
        return obtain(SmartLimelight3A.class, ip, () -> {
            SmartLimelight3A limelight = new SmartLimelight3A(label, newLimelight(ip, label));
            onClose(label, () -> closeLimelight(limelight));
            return limelight;
        });
    }

    /**
     * Runs on the USB search thread: the configured SDK device at the Limelight's address if there
     * is one, otherwise a new one, or null while there isn't exactly one Limelight to be found.
     */
    private Limelight3A findUsbLimelight() {
        List<String> addresses = findLimelightAddresses();
        if (addresses.size() != 1) {
            if (addresses.size() > 1 && !warnedAboutSeveralLimelights) {
                warnedAboutSeveralLimelights = true;
                RobotLog.ww(TAG,
                        "More than one Limelight appeared %s; hardware.limelight() can't pick one, use limelightAt(address)",
                        addresses);
            }
            return null;
        }
        InetAddress ip = parseIpv4(addresses.get(0));
        String configured = configuredPorts.limelightAt(ip.getHostAddress());
        if (configured != null) {
            Limelight3A device = hardwareMap.tryGet(Limelight3A.class, configured);
            if (device != null) {
                return device;
            }
        }
        return newLimelight(ip, "Limelight");
    }

    private static Limelight3A newLimelight(InetAddress ip, String label) {
        return new Limelight3A(
                EthernetOverUsbSerialNumber.fromIpAddress(ip.getHostAddress(), "unconfigured"), label, ip);
    }

    /** The SDK never closes a Limelight it didn't create from the configuration, so stop its polling thread here. */
    private void closeLimelight(SmartLimelight3A limelight) {
        limelight.stopBackgroundWork();
        Limelight3A device = limelight.getRaw();
        if (device != null && hardwareMap.getNamesOf(device).isEmpty()) {
            device.stop();
        }
    }

    /**
     * Fetches an SDK device with no wrapper, for anything the getters above don't cover.
     *
     * @throws DeviceNotFoundException if the name isn't configured as that type.
     */
    public <T> T raw(Class<T> type, String name) {
        return lookup(type, name);
    }

    // ---------------------------------------------------------------------------------------------
    // Caching and lifecycle
    // ---------------------------------------------------------------------------------------------

    /**
     * Clears every hub's bulk cache, then invalidates every device cache. Bulk caches must be
     * cleared first so devices that refresh on invalidation read new data.
     */
    public void invalidateCaches() {
        battery.update();
        hubs.forEach(hub -> hub.getModule().clearBulkCache());
        loop++;
        caches.forEach(Caching::invalidateCache);
    }

    /**
     * Counts cache refreshes (init loops and loops). Readings taken in a later loop than something
     * sent to a hub are known to show it, since the bulk caches were cleared in between.
     */
    long getLoop() {
        return loop;
    }

    /**
     * @return the battery voltage, smoothed, or NaN if no reading has come in. The first call reads
     * it, and from then on it is re-read at the start of a loop every
     * {@link #setBatteryReadIntervalMs interval} (100 ms by default). A battery read is its own
     * request to the hub, so it costs a few milliseconds; nothing reads it unless asked.
     */
    public double getBatteryVoltage() {
        return battery.getVoltage();
    }

    /**
     * How often {@link #getBatteryVoltage()} is re-read once in use. Longer costs less loop time but
     * follows the battery's sag under load less closely; a very long interval effectively reads it
     * once at the start.
     */
    public void setBatteryReadIntervalMs(long intervalMs) {
        battery.setIntervalMs(intervalMs);
    }

    private double readBatteryVoltage() {
        Hub hub = controlHub != null ? controlHub : hubs.isEmpty() ? null : hubs.get(0);
        return hub == null ? Double.NaN : hub.getModule().getInputVoltage(VoltageUnit.VOLTS);
    }

    /**
     * Runs every control ({@link PositionControl}, {@link VelocityControl}, {@link HubPositionControl},
     * {@link HubVelocityControl}), in the order they were built.
     * {@code OpModeCore} calls this after scheduled commands in both init and active loops, so targets set
     * anywhere in the loop take effect in the same loop.
     */
    public void updateControls() {
        for (Updatable control : controls) {
            control.update();
        }
    }

    public void setCachingStrategy(Caching.Strategy strategy) {
        caches.forEach(caching -> caching.setStrategy(strategy));
    }

    /**
     * Releases what this class started for the opmode: drivers it created on unconfigured I2C
     * buses, and background threads such as the Limelight's yaw sender. The SDK cleans up
     * configured devices itself. {@code OpModeCore} calls this when the opmode ends.
     */
    public void close() {
        for (Map.Entry<String, Runnable> action : closeActions) {
            try {
                action.getValue().run();
            } catch (RuntimeException e) {
                RobotLog.ww(TAG, e, "Failed to clean up %s", action.getKey());
            }
        }
        closeActions.clear();
    }

    // ---------------------------------------------------------------------------------------------
    // Internals shared with Hub
    // ---------------------------------------------------------------------------------------------

    /**
     * Returns the device registered under {@code type} and {@code id}, creating and registering it
     * with {@code factory} if it doesn't exist yet. {@code id} is a configuration name for
     * configured devices, or a hub port for unconfigured ones.
     */
    <T extends Device> T obtain(Class<T> type, Object id, Supplier<? extends T> factory) {
        DeviceKey key = new DeviceKey(type, id);
        Device existing = devices.get(key);
        if (existing != null) {
            return type.cast(existing);
        }
        T device = factory.get();
        device.setOwner(this);
        devices.put(key, device);
        caches.addAll(device.getCaches());
        return device;
    }

    /** Updates {@code control} every loop from {@link #updateControls()}. */
    void register(Updatable control) {
        controls.add(control);
    }

    /** Runs {@code action} from {@link #close()}; {@code label} names it in the log if it fails. */
    void onClose(String label, Runnable action) {
        closeActions.add(new AbstractMap.SimpleImmutableEntry<>(label, action));
    }

    private <T> T lookup(Class<T> type, String name) {
        Objects.requireNonNull(name, "device name");
        T device = hardwareMap.tryGet(type, name);
        if (device == null) {
            throw DeviceNotFoundException.forName(hardwareMap, type, name);
        }
        return device;
    }

    /**
     * A Limelight appears as a USB network adapter. Like the SDK's configuration scan, this takes
     * every IPv4 address on an "eth" interface and swaps the last number for 1, where the Limelight
     * itself sits.
     */
    private static List<String> findLimelightAddresses() {
        Set<String> found = new LinkedHashSet<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return new ArrayList<>();
            }
            for (NetworkInterface networkInterface : Collections.list(interfaces)) {
                if (!networkInterface.getName().startsWith("eth")) {
                    continue;
                }
                for (InetAddress address : Collections.list(networkInterface.getInetAddresses())) {
                    byte[] bytes = address.getAddress();
                    if (bytes.length == 4) {
                        bytes[3] = 1;
                        found.add(InetAddress.getByAddress(bytes).getHostAddress());
                    }
                }
            }
        } catch (Exception e) {
            RobotLog.ww(TAG, e, "Couldn't list network interfaces while looking for a Limelight");
        }
        return new ArrayList<>(found);
    }

    private static InetAddress parseIpv4(String address) {
        String[] parts = address == null ? new String[0] : address.trim().split("\\.", -1);
        if (parts.length == 4) {
            byte[] bytes = new byte[4];
            try {
                for (int i = 0; i < 4; i++) {
                    int value = Integer.parseInt(parts[i]);
                    if (value < 0 || value > 255) {
                        throw new NumberFormatException();
                    }
                    bytes[i] = (byte) value;
                }
                return InetAddress.getByAddress(bytes);
            } catch (NumberFormatException | UnknownHostException ignored) {
                // fall through to the error below
            }
        }
        throw new IllegalArgumentException("\"" + address + "\" isn't an IPv4 address like \"172.29.0.1\"");
    }

    /**
     * The Control Hub's built-in module sits on the embedded serial port. If there isn't one (an
     * Expansion Hub driven over USB from a phone), fall back to the first parent module.
     */
    private static LynxModule findControlHubModule(List<LynxModule> modules) {
        for (LynxModule module : modules) {
            if (LynxConstants.isEmbeddedSerialNumber(module.getSerialNumber())) {
                return module;
            }
        }
        for (LynxModule module : modules) {
            if (module.isParent()) {
                return module;
            }
        }
        return null;
    }

    private static final class DeviceKey {
        private final Class<?> type;
        private final Object id;

        private DeviceKey(Class<?> type, Object id) {
            this.type = type;
            this.id = id;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof DeviceKey)) {
                return false;
            }
            DeviceKey other = (DeviceKey) obj;
            return type.equals(other.type) && id.equals(other.id);
        }

        @Override
        public int hashCode() {
            return Objects.hash(type, id);
        }
    }
}
