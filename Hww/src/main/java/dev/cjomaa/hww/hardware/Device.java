package dev.cjomaa.hww.hardware;

import org.firstinspires.ftc.robotcore.external.Supplier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for hardware wrappers. Subclasses register readings through {@link #cache(Supplier)}.
 * {@link Hardware} invalidates these caches at the start of each loop, and the cache strategy determines
 * when the supplier runs.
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
     * @return the robot configuration name or a port description such as {@code "Control Hub motor port 2"}.
     * The SDK's {@code getDeviceName()} identifies the product model.
     */
    public String getName() {
        return name;
    }

    /**
     * Changes how this device's cached readings refresh. The default,
     * {@link Caching.Strategy#UPDATE_WHEN_INVALIDATED}, reads once at the start of every loop. An I2C device
     * defaults to {@link Caching.Strategy#VALID_UNTIL_INVALIDATED}, which reads on the first use in a loop.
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

    /** Includes the existing caches of {@code part} in this device's refresh cycle. */
    protected final void include(Device part) {
        caches.addAll(part.caches);
    }

    List<HardwareCache<?>> getCaches() {
        return Collections.unmodifiableList(caches);
    }

    /** Records the first {@link Hardware} instance to register this device. It also updates the device's controls. */
    void setOwner(Hardware owner) {
        if (this.owner == null) {
            this.owner = owner;
        }
    }

    Hardware getOwner() {
        return owner;
    }

    /** @return the first non-null owner in {@code devices}, or {@code null} if all devices are unregistered */
    static Hardware ownerOf(List<? extends Device> devices) {
        for (Device device : devices) {
            if (device.owner != null) {
                return device.owner;
            }
        }
        return null;
    }

    /**
     * Reserves all devices for one control. Validation completes before any reservation changes.
     * @return the first registered owner, or {@code null} if all devices are unregistered
     * @throws IllegalStateException if another control already owns any listed device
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
