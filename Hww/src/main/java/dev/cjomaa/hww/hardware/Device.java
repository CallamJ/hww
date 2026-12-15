package dev.cjomaa.hww.hardware;

import org.firstinspires.ftc.robotcore.external.Supplier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for everything {@link Hardware} hands out and the wrappers built on top of them.
 * <p>
 * Devices create their per-loop caches with {@link #cache(Supplier)}; {@link Hardware} refreshes
 * them at the start of every loop, so subclasses never manage cache invalidation themselves.
 */
public abstract class Device {
    private final String name;
    private final List<HardwareCache<?>> caches = new ArrayList<>();
    private Hardware owner;
    private boolean controlled;

    protected Device(String name) {
        this.name = name;
    }

    /**
     * @return the robot configuration name, or a description of the hub port such as
     * "Control Hub motor port 2" for devices on unconfigured ports. Not to be confused with the
     * SDK's {@code getDeviceName()}, which several devices also have and which returns the
     * product name (e.g. "REV Color Sensor V3").
     */
    public String getName() {
        return name;
    }

    /**
     * Changes how this device's cached readings refresh. The default,
     * {@link Caching.Strategy#UPDATE_WHEN_INVALIDATED}, reads once at the start of every loop.
     */
    public void setCachingStrategy(Caching.Strategy strategy) {
        for (HardwareCache<?> cache : caches) {
            cache.setStrategy(strategy);
        }
    }

    /**
     * Creates a cache that {@link Hardware} refreshes every loop. Caches refresh in the order they
     * were created, so create a cache before any cache whose supplier reads it.
     */
    protected final <T> HardwareCache<T> cache(Supplier<T> supplier) {
        HardwareCache<T> cache = new HardwareCache<>(supplier);
        caches.add(cache);
        return cache;
    }

    /** Has {@link Hardware} refresh {@code part}'s caches along with this device's. */
    protected final void include(Device part) {
        caches.addAll(part.caches);
    }

    List<HardwareCache<?>> getCaches() {
        return Collections.unmodifiableList(caches);
    }

    /** Remembers the {@link Hardware} that handed this device out, so controls built on it get updated. */
    void setOwner(Hardware owner) {
        if (this.owner == null) {
            this.owner = owner;
        }
    }

    Hardware getOwner() {
        return owner;
    }

    /** @return the {@link Hardware} the first of {@code devices} came from, or null if none came from one. */
    static Hardware ownerOf(List<? extends Device> devices) {
        for (Device device : devices) {
            if (device.owner != null) {
                return device.owner;
            }
        }
        return null;
    }

    /**
     * Marks {@code devices} as driven by one control, since a second control on any of them would
     * fight the first. Checks them all before claiming any, so a refusal leaves none claimed.
     *
     * @return the {@link Hardware} that should update the control, or null if none came from one
     */
    static Hardware claimForControl(List<? extends Device> devices) {
        for (Device device : devices) {
            if (device.controlled) {
                throw new IllegalStateException(device.name
                        + " already has a control (position, velocity, or a hub control); a device can only have one.");
            }
        }
        Hardware owner = null;
        for (Device device : devices) {
            device.controlled = true;
            if (owner == null) {
                owner = device.owner;
            }
        }
        return owner;
    }
}
