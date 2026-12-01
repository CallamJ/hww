package org.firstinspires.ftc.teamcode.hardware;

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
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * The robot's hardware for one opmode run. Devices can be fetched two ways:
 * <ul>
 *   <li>By robot configuration name: {@code hardware.getMotor("intake")}. Throws
 *   {@link DeviceNotFoundException} if the name isn't configured as that type.</li>
 *   <li>By hub port, without configuring anything: {@code hardware.getControlHub().getMotor(2)}.
 *   See {@link Hub}.</li>
 * </ul>
 * Asking for the same device twice, by either route, returns the same object, so encoder offsets
 * and caches are shared. The first call creates the device; the external encoder flag passed on
 * later {@code getMotor} calls is ignored.
 * <p>
 * This class only hands out general device types. Sensor- or vendor-specific classes wrap one of
 * them, e.g. {@code new GoBildaLEDIndicator(hardware.getServo("led"))} or
 * {@code new RevPotentiometer(hub.getAnalogInput(1))}. Wrappers read through the general
 * device's cache, so they need no registration here.
 */
public class Hardware {
    private static final String TAG = "Hardware";

    private final HardwareMap hardwareMap;
    private final List<Hub> hubs;
    private final Hub controlHub;
    private final List<Hub> expansionHubs = new ArrayList<>();
    private final Map<DeviceKey, Device> devices = new HashMap<>();
    private final List<Caching> caches = new ArrayList<>();
    private final List<Map.Entry<String, Runnable>> closeActions = new ArrayList<>();
    private final List<Updatable> controls = new ArrayList<>();

    public Hardware(HardwareMap hardwareMap) {
        this.hardwareMap = hardwareMap;
        ConfiguredPorts configuredPorts = ConfiguredPorts.load();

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

    public Hub getControlHub() {
        if (controlHub == null) {
            throw new DeviceNotFoundException("No Control Hub found. Connected hubs: " + hubs);
        }
        return controlHub;
    }

    /**
     * @throws DeviceNotFoundException if no Expansion Hub is connected.
     * @throws IllegalStateException if more than one is; use {@link #getHubs()} then.
     */
    public Hub getExpansionHub() {
        if (expansionHubs.isEmpty()) {
            throw new DeviceNotFoundException("No Expansion Hub found. Connected hubs: " + hubs);
        }
        if (expansionHubs.size() > 1) {
            throw new IllegalStateException("More than one Expansion Hub is connected " + expansionHubs + "; use getHubs() to pick one.");
        }
        return expansionHubs.get(0);
    }

    public List<Hub> getHubs() {
        return hubs;
    }

    // ---------------------------------------------------------------------------------------------
    // Devices by robot configuration name
    // ---------------------------------------------------------------------------------------------

    public SmartMotor getMotor(String name) {
        return getMotor(name, false);
    }

    public SmartMotor getMotor(String name, boolean hasExternalEncoder) {
        return obtain(SmartMotor.class, name,
                () -> new SmartMotor(lookup(DcMotorEx.class, name), name, hasExternalEncoder));
    }

    /**
     * These configured motors as one {@link MotorGroup}, measured by the first one's encoder unless
     * {@link MotorGroup#averaged()}: {@code hardware.getMotorGroup("liftLeft", "liftRight")}.
     */
    public MotorGroup getMotorGroup(String firstName, String... otherNames) {
        SmartMotor[] others = new SmartMotor[otherNames.length];
        for (int i = 0; i < otherNames.length; i++) {
            others[i] = getMotor(otherNames[i]);
        }
        return MotorGroup.of(getMotor(firstName), others);
    }

    public SmartServo getServo(String name) {
        return obtain(SmartServo.class, name, () -> new SmartServo(lookup(Servo.class, name), name));
    }

    public SmartCRServo getCRServo(String name) {
        return obtain(SmartCRServo.class, name, () -> new SmartCRServo(lookup(CRServo.class, name), name));
    }

    /** These configured CR servos as one {@link CRServoGroup}. */
    public CRServoGroup getCRServoGroup(String firstName, String... otherNames) {
        SmartCRServo[] others = new SmartCRServo[otherNames.length];
        for (int i = 0; i < otherNames.length; i++) {
            others[i] = getCRServo(otherNames[i]);
        }
        return CRServoGroup.of(getCRServo(firstName), others);
    }

    public SmartAnalogInput getAnalogInput(String name) {
        return obtain(SmartAnalogInput.class, name, () -> new SmartAnalogInput(lookup(AnalogInput.class, name), name));
    }

    public SmartDigitalChannel getDigitalChannel(String name) {
        return obtain(SmartDigitalChannel.class, name,
                () -> new SmartDigitalChannel(lookup(DigitalChannel.class, name), name));
    }

    public SmartTouchSensor getTouchSensor(String name) {
        return obtain(SmartTouchSensor.class, name, () -> new SmartTouchSensor(lookup(TouchSensor.class, name), name));
    }

    public SmartColorSensor getColorSensor(String name) {
        return obtain(SmartColorSensor.class, name,
                () -> new SmartColorSensor(lookup(NormalizedColorSensor.class, name), name));
    }

    public SmartCamera getCamera(String name, Pose pose) {
        return obtain(SmartCamera.class, name, () -> new SmartCamera(lookup(CameraName.class, name), name, pose, this::onClose));
    }

    public SmartLimelight3A getLimelight(String name) {
        return obtain(SmartLimelight3A.class, name, () -> {
            SmartLimelight3A limelight = new SmartLimelight3A(name, lookup(Limelight3A.class, name));
            onClose(name, limelight::stopBackgroundWork);
            return limelight;
        });
    }

    /**
     * Fetches an SDK device with no wrapper, for anything the getters above don't cover.
     *
     * @throws DeviceNotFoundException if the name isn't configured as that type.
     */
    public <T> T getRaw(Class<T> type, String name) {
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
        hubs.forEach(hub -> hub.getModule().clearBulkCache());
        caches.forEach(Caching::invalidateCache);
    }

    /**
     * Runs every {@link PositionControl} and {@link VelocityControl}, in the order they were built.
     * {@code OpModeCore} calls this at the end of each loop, after {@code onTick()}, so targets set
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
