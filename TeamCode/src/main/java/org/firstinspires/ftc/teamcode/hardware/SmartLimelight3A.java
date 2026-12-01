package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.hardware.limelightvision.LLFieldMap;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.LLStatus;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import org.firstinspires.ftc.teamcode.hardware.limelight.LimelightResult;
import org.firstinspires.ftc.teamcode.utilities.Pose;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A Limelight 3A. Polling starts as soon as you get it from {@link Hardware}; results are cached
 * once per loop.
 * <p>
 * Getting one never waits for the camera. Until it answers (still booting, unplugged, or not found
 * yet over USB) it reports no results and {@link #isConnected()} is false, and it starts working
 * when the camera does; {@link #switchPipeline} is applied then too. Use {@link #waitUntilConnected}
 * where you'd rather wait, e.g. in a test opmode.
 * <p>
 * The per-loop inputs, {@link #setRobotYaw(double)} and {@link #setPythonInputs(double...)}, never
 * block: a background thread sends the latest values. Other methods that talk to the Limelight
 * say "Network call" and block until it answers, so keep them out of the loop.
 */
public class SmartLimelight3A extends Device implements WrappedDevice<Limelight3A> {
    private static final String YAW = "robot yaw";
    private static final String PYTHON = "python inputs";
    private static final int MAX_PYTHON_INPUTS = 32;

    private final Object lock = new Object();
    /** Null until a Limelight found over USB appears; see {@link #SmartLimelight3A(String, Supplier)}. */
    private volatile Limelight3A limelight;
    private final HardwareCache<LimelightResult> resultCache;
    private final BackgroundSender sender;
    private Thread finder;
    private Thread pipelineKeeper;
    private volatile int requestedPipeline = -1;
    private boolean closed;
    private boolean polling = true;
    private int pollRateHz;
    private LLResult noResult;
    private LimelightResult lastResult;
    private double maxResultAgeMs = LimelightResult.DEFAULT_MAX_AGE_MS;
    private double previousFrameTimestamp = Double.NaN;
    private boolean newFrame;

    SmartLimelight3A(String name, Limelight3A limelight) {
        super(name);
        this.resultCache = cache(this::readResult);
        this.sender = new BackgroundSender(name);
        connect(limelight);
    }

    /**
     * A Limelight that isn't there yet: {@code find} is tried on a background thread until it
     * returns one, which is then used as if it had been passed in from the start.
     */
    SmartLimelight3A(String name, Supplier<Limelight3A> find) {
        super(name);
        this.resultCache = cache(this::readResult);
        this.sender = new BackgroundSender(name);
        finder = new Thread(() -> {
            while (true) {
                synchronized (lock) {
                    if (closed) {
                        return;
                    }
                }
                Limelight3A found = find.get();
                if (found != null) {
                    connect(found);
                    return;
                }
                try {
                    Thread.sleep(FIND_INTERVAL_MS);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, name + " finder");
        finder.setDaemon(true);
        finder.start();
    }

    private static final long FIND_INTERVAL_MS = 250;

    /** Starts using {@code found}, with the polling settings asked for so far. */
    private void connect(Limelight3A found) {
        synchronized (lock) {
            if (closed) {
                return;
            }
            if (pollRateHz != 0) {
                found.setPollRateHz(pollRateHz);
            }
            if (polling) {
                found.start();
            }
            limelight = found;
        }
    }

    /** @return the SDK device, or null if this Limelight hasn't been found over USB yet. */
    @Override
    public Limelight3A getRaw() {
        return limelight;
    }

    /**
     * Blocks until results are arriving, for up to {@code timeout}. Pressing stop while this waits
     * ends the opmode normally: it throws {@link CancellationException}, which the SDK treats as a stop.
     *
     * @return whether the Limelight is answering.
     */
    public boolean waitUntilConnected(long timeout, TimeUnit unit) {
        long deadline = System.nanoTime() + unit.toNanos(timeout);
        while (!isConnected()) {
            if (System.nanoTime() - deadline >= 0) {
                return false;
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                // The SDK interrupts the opmode thread when stop is pressed.
                Thread.currentThread().interrupt();
                throw new CancellationException("Stopped while waiting for " + getName());
            }
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // Polling
    // ---------------------------------------------------------------------------------------------

    /** Resumes polling after {@link #pause()} or {@link #stop()}. Polling starts on its own otherwise. */
    public void start() {
        synchronized (lock) {
            polling = true;
            if (limelight != null) {
                limelight.start();
            }
        }
    }

    /** Pauses polling; {@link #start()} resumes it. */
    public void pause() {
        synchronized (lock) {
            polling = false;
            if (limelight != null) {
                limelight.pause();
            }
        }
    }

    public void stop() {
        synchronized (lock) {
            polling = false;
            if (limelight != null) {
                limelight.stop();
            }
        }
    }

    public boolean isRunning() {
        Limelight3A current = limelight;
        return current != null && current.isRunning();
    }

    /** @return whether a result arrived in the last 250 ms. */
    public boolean isConnected() {
        Limelight3A current = limelight;
        return current != null && current.isConnected();
    }

    /** @return milliseconds since the SDK last received a result, or {@code Long.MAX_VALUE} if not found yet. */
    public long getTimeSinceLastResultMs() {
        Limelight3A current = limelight;
        return current == null ? Long.MAX_VALUE : current.getTimeSinceLastUpdate();
    }

    /** Sets how often results are polled, clamped to 1-250 Hz (default 100). Restarts polling if it's running. */
    public void setPollRateHz(int rateHz) {
        synchronized (lock) {
            pollRateHz = rateHz;
            if (limelight == null) {
                return;
            }
            if (limelight.isRunning()) {
                // The SDK only applies a new rate when polling starts from scratch.
                limelight.stop();
                limelight.setPollRateHz(rateHz);
                limelight.start();
            } else {
                limelight.setPollRateHz(rateHz);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Results
    // ---------------------------------------------------------------------------------------------

    /**
     * @return the latest result, the same object for the rest of this loop and for as long as the
     * SDK hasn't polled a newer one. Never null. Reports nothing once it's older than
     * {@link #setMaxResultAgeMs(double) the age limit}.
     */
    public LimelightResult getResult() {
        return resultCache.read();
    }

    /**
     * @return whether this loop's result is a camera frame the previous loop didn't have. Useful to
     * avoid feeding the same measurement to a filter twice. Assumes the default caching strategy,
     * which reads the result once per loop.
     */
    public boolean isNewFrame() {
        resultCache.read();
        return newFrame;
    }

    /**
     * Sets how old a result can get before it reports nothing, in milliseconds (default
     * {@link LimelightResult#DEFAULT_MAX_AGE_MS}). Takes effect from the next loop.
     */
    public void setMaxResultAgeMs(double maxAgeMs) {
        if (!(maxAgeMs > 0)) {
            throw new IllegalArgumentException("maxAgeMs must be positive");
        }
        maxResultAgeMs = maxAgeMs;
        lastResult = null;
    }

    private LimelightResult readResult() {
        Limelight3A current = limelight;
        LLResult raw = current != null ? current.getLatestResult() : noResult();
        if (lastResult == null || lastResult.getRaw() != raw) {
            lastResult = new LimelightResult(raw, maxResultAgeMs);
        }
        // The SDK can poll the same camera frame more than once; the Limelight's timestamp tells them
        // apart. It is 0 on the placeholder result the SDK returns before any real one arrives.
        double frameTimestamp = lastResult.getFrameTimestamp();
        newFrame = lastResult.isFresh() && frameTimestamp != 0 && frameTimestamp != previousFrameTimestamp;
        previousFrameTimestamp = frameTimestamp;
        return lastResult;
    }

    // ---------------------------------------------------------------------------------------------
    // Per-loop inputs. These never block; only the latest value is sent.
    // ---------------------------------------------------------------------------------------------

    /**
     * Sends the robot's field-relative yaw, which MegaTag2 needs every loop.
     *
     * @param yawDegrees robot heading in degrees, in the same field frame as the Limelight's field map.
     */
    public void setRobotYaw(double yawDegrees) {
        sender.submit(YAW, () -> {
            Limelight3A current = limelight;
            return current != null && current.updateRobotOrientation(yawDegrees);
        });
    }

    /** Sends {@code robotPose}'s yaw; see {@link #setRobotYaw(double)}. */
    public void setRobotYaw(Pose robotPose) {
        setRobotYaw(robotPose.yaw());
    }

    /** @return milliseconds since a yaw was last delivered, or {@code Long.MAX_VALUE} if never. */
    public long getTimeSinceRobotYawSentMs() {
        return sender.timeSinceSuccessMs(YAW);
    }

    /**
     * Sends 1-32 numbers to a Python SnapScript pipeline.
     *
     * @throws IllegalArgumentException if there are none or more than 32.
     */
    public void setPythonInputs(double... inputs) {
        if (inputs == null || inputs.length == 0 || inputs.length > MAX_PYTHON_INPUTS) {
            throw new IllegalArgumentException("Python inputs must have 1-" + MAX_PYTHON_INPUTS + " values");
        }
        double[] copy = inputs.clone();
        sender.submit(PYTHON, () -> {
            Limelight3A current = limelight;
            return current != null && current.updatePythonInputs(copy);
        });
    }

    /** @return milliseconds since Python inputs were last delivered, or {@code Long.MAX_VALUE} if never. */
    public long getTimeSincePythonInputsSentMs() {
        return sender.timeSinceSuccessMs(PYTHON);
    }

    // ---------------------------------------------------------------------------------------------
    // Pipelines
    // ---------------------------------------------------------------------------------------------

    /**
     * Runs pipeline {@code index} (0-9). Never blocks: a background thread sends the switch whenever
     * the Limelight is answering with a different pipeline, and sends it again if the switch doesn't
     * show up in its results. So it can be called in init before the Limelight has booted, and the
     * pipeline comes back if the Limelight reboots. {@code getResult().getPipelineIndex()} shows when
     * it's active.
     */
    public void switchPipeline(int index) {
        if (index < 0 || index > MAX_PIPELINE) {
            throw new IllegalArgumentException("Limelight pipelines are 0-" + MAX_PIPELINE + ", not " + index);
        }
        requestedPipeline = index;
        synchronized (lock) {
            if (pipelineKeeper == null && !closed) {
                pipelineKeeper = new Thread(this::keepPipeline, getName() + " pipeline");
                pipelineKeeper.setDaemon(true);
                pipelineKeeper.start();
            }
        }
    }

    /** @return the pipeline last passed to {@link #switchPipeline}, or -1 if none. */
    public int getRequestedPipeline() {
        return requestedPipeline;
    }

    private static final int MAX_PIPELINE = 9;
    private static final long PIPELINE_CHECK_MS = 100;
    private static final long PIPELINE_RESEND_MS = 500;

    private void keepPipeline() {
        int lastSent = -1;
        long lastSentMs = 0;
        while (true) {
            synchronized (lock) {
                if (closed) {
                    return;
                }
            }
            int wanted = requestedPipeline;
            Limelight3A current = limelight;
            if (current != null && current.isConnected() && current.getLatestResult().getPipelineIndex() != wanted) {
                long now = System.currentTimeMillis();
                // A switch takes a few frames to show up in results, so don't resend the same one at once.
                if (wanted != lastSent || now - lastSentMs >= PIPELINE_RESEND_MS) {
                    current.pipelineSwitch(wanted);
                    lastSent = wanted;
                    lastSentMs = now;
                }
            }
            try {
                Thread.sleep(PIPELINE_CHECK_MS);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    /** Reloads the current pipeline. <b>Network call.</b> @return whether the Limelight accepted it. */
    public boolean reloadPipeline() {
        Limelight3A current = limelight;
        return current != null && current.reloadPipeline();
    }

    // ---------------------------------------------------------------------------------------------
    // Snapshots
    // ---------------------------------------------------------------------------------------------

    /** Saves the current camera image on the Limelight. <b>Network call.</b> */
    public boolean captureSnapshot(String snapshotName) {
        Limelight3A current = limelight;
        return current != null && current.captureSnapshot(snapshotName);
    }

    /** <b>Network call.</b> */
    public boolean deleteSnapshot(String snapshotName) {
        Limelight3A current = limelight;
        return current != null && current.deleteSnapshot(snapshotName);
    }

    /** <b>Network call.</b> */
    public boolean deleteAllSnapshots() {
        Limelight3A current = limelight;
        return current != null && current.deleteSnapshots();
    }

    // ---------------------------------------------------------------------------------------------
    // Uploads. Without an index the Limelight picks the slot. All are network calls.
    // ---------------------------------------------------------------------------------------------

    /** Uploads a pipeline exported from the Limelight web UI, as JSON. <b>Network call.</b> */
    public boolean uploadPipeline(String pipelineJson) {
        Limelight3A current = limelight;
        return current != null && current.uploadPipeline(pipelineJson, null);
    }

    /** Uploads a pipeline into slot {@code index}. <b>Network call.</b> */
    public boolean uploadPipeline(String pipelineJson, int index) {
        Limelight3A current = limelight;
        return current != null && current.uploadPipeline(pipelineJson, index);
    }

    /** Uploads an AprilTag field map. Returns false without sending if the map is invalid. <b>Network call.</b> */
    public boolean uploadFieldMap(LLFieldMap fieldMap) {
        Limelight3A current = limelight;
        return current != null && current.uploadFieldmap(fieldMap, null);
    }

    /** Uploads an AprilTag field map into slot {@code index}. <b>Network call.</b> */
    public boolean uploadFieldMap(LLFieldMap fieldMap, int index) {
        Limelight3A current = limelight;
        return current != null && current.uploadFieldmap(fieldMap, index);
    }

    /** Uploads SnapScript Python code. <b>Network call.</b> */
    public boolean uploadPython(String pythonCode) {
        Limelight3A current = limelight;
        return current != null && current.uploadPython(pythonCode, null);
    }

    /** Uploads SnapScript Python code into slot {@code index}. <b>Network call.</b> */
    public boolean uploadPython(String pythonCode, int index) {
        Limelight3A current = limelight;
        return current != null && current.uploadPython(pythonCode, index);
    }

    // ---------------------------------------------------------------------------------------------
    // Diagnostics. Network calls (up to ~200 ms if the Limelight is unreachable), so they are never
    // cached or refreshed automatically.
    // ---------------------------------------------------------------------------------------------

    /** Fetches fps, CPU, temperature, and the active pipeline. <b>Network call.</b> */
    public LLStatus fetchStatus() {
        Limelight3A current = limelight;
        return current != null ? current.getStatus() : new LLStatus();
    }

    public enum CalibrationSource {
        /** The factory default calibration. */
        DEFAULT,
        /** The calibration file created from the web UI. */
        FILE,
        /** The calibration stored on the camera. */
        EEPROM,
        /** The most recent calibration run, which the camera isn't necessarily using. */
        LATEST
    }

    /** Fetches camera calibration (resolution, intrinsics, distortion, reprojection error). <b>Network call.</b> */
    public LLResultTypes.CalibrationResult fetchCalibration(CalibrationSource source) {
        Limelight3A current = limelight;
        if (current == null) {
            return new LLResultTypes.CalibrationResult();
        }
        switch (source) {
            case DEFAULT:
                return current.getCalDefault();
            case FILE:
                return current.getCalFile();
            case EEPROM:
                return current.getCalEEPROM();
            case LATEST:
                return current.getCalLatest();
            default:
                throw new IllegalArgumentException("Unknown calibration source " + source);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------------------------

    /**
     * Stops the background sender and the USB search, and means a Limelight found from now on is
     * never used. {@link Hardware} calls this when the opmode ends.
     */
    void stopBackgroundWork() {
        sender.stop();
        synchronized (lock) {
            closed = true;
        }
        if (finder != null) {
            finder.interrupt();
        }
        if (pipelineKeeper != null) {
            pipelineKeeper.interrupt();
        }
    }

    /** The SDK's own placeholder for "no result yet", which it only builds internally. */
    private LLResult noResult() {
        if (noResult == null) {
            noResult = NoResult.create();
        }
        return noResult;
    }

    private static final class NoResult extends LLResult {
        private NoResult() throws JSONException {
            super(new JSONObject());
        }

        static LLResult create() {
            try {
                return new NoResult();
            } catch (JSONException e) {
                throw new IllegalStateException("Couldn't build an empty Limelight result", e);
            }
        }
    }

    /**
     * Sends the latest value of each per-loop input on its own thread, so a slow Limelight can't
     * stall the loop. A newer value replaces an unsent one; a hung request only delays later ones.
     */
    private static final class BackgroundSender {
        private final String name;
        private final Object lock = new Object();
        private final Map<String, BooleanSupplier> pending = new LinkedHashMap<>();
        private final Map<String, Long> lastSuccessMs = new ConcurrentHashMap<>();
        private boolean stopped;
        private Thread thread;

        BackgroundSender(String name) {
            this.name = name;
        }

        void submit(String key, BooleanSupplier request) {
            synchronized (lock) {
                if (stopped) {
                    return;
                }
                pending.put(key, request);
                if (thread == null) {
                    thread = new Thread(this::run, name + " input sender");
                    thread.setDaemon(true);
                    thread.start();
                }
                lock.notifyAll();
            }
        }

        long timeSinceSuccessMs(String key) {
            Long last = lastSuccessMs.get(key);
            return last == null ? Long.MAX_VALUE : System.currentTimeMillis() - last;
        }

        void stop() {
            synchronized (lock) {
                stopped = true;
                pending.clear();
                lock.notifyAll();
            }
        }

        private void run() {
            while (true) {
                List<Map.Entry<String, BooleanSupplier>> batch;
                synchronized (lock) {
                    while (pending.isEmpty() && !stopped) {
                        try {
                            lock.wait();
                        } catch (InterruptedException e) {
                            return;
                        }
                    }
                    if (stopped) {
                        return;
                    }
                    batch = new ArrayList<>();
                    for (Map.Entry<String, BooleanSupplier> entry : pending.entrySet()) {
                        batch.add(new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), entry.getValue()));
                    }
                    pending.clear();
                }
                for (Map.Entry<String, BooleanSupplier> request : batch) {
                    if (request.getValue().getAsBoolean()) {
                        lastSuccessMs.put(request.getKey(), System.currentTimeMillis());
                    }
                }
            }
        }
    }
}
