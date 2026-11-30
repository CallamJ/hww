package org.firstinspires.ftc.teamcode.hardware;

import com.qualcomm.hardware.limelightvision.LLFieldMap;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.LLStatus;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import org.firstinspires.ftc.teamcode.hardware.limelight.LimelightResult;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * A Limelight 3A. Polling starts as soon as you get it from {@link Hardware}; results are cached
 * once per loop.
 * <p>
 * The per-loop inputs, {@link #setRobotYaw(double)} and {@link #setPythonInputs(double...)}, never
 * block: a background thread sends the latest values. Other methods that talk to the Limelight
 * say "Network call" and block until it answers, so keep them out of the loop.
 */
public class SmartLimelight3A extends Device implements WrappedDevice<Limelight3A> {
    private static final String YAW = "robot yaw";
    private static final String PYTHON = "python inputs";
    private static final int MAX_PYTHON_INPUTS = 32;

    private final Limelight3A limelight;
    private final HardwareCache<LimelightResult> resultCache;
    private final BackgroundSender sender;
    private LimelightResult lastResult;
    private double maxResultAgeMs = LimelightResult.DEFAULT_MAX_AGE_MS;
    private double previousFrameTimestamp = Double.NaN;
    private boolean newFrame;

    SmartLimelight3A(String name, Limelight3A limelight) {
        super(name);
        this.limelight = limelight;
        this.resultCache = cache(this::readResult);
        this.sender = new BackgroundSender(name);
        limelight.start();
    }

    @Override
    public Limelight3A getRaw() {
        return limelight;
    }

    // ---------------------------------------------------------------------------------------------
    // Polling
    // ---------------------------------------------------------------------------------------------

    /** Resumes polling after {@link #pause()} or {@link #stop()}. Polling starts on its own otherwise. */
    public void start() {
        limelight.start();
    }

    /** Pauses polling; {@link #start()} resumes it. */
    public void pause() {
        limelight.pause();
    }

    public void stop() {
        limelight.stop();
    }

    public boolean isRunning() {
        return limelight.isRunning();
    }

    /** @return whether a result arrived in the last 250 ms. */
    public boolean isConnected() {
        return limelight.isConnected();
    }

    /** @return milliseconds since the SDK last received a result. */
    public long getTimeSinceLastResultMs() {
        return limelight.getTimeSinceLastUpdate();
    }

    /** Sets how often results are polled, clamped to 1-250 Hz (default 100). Restarts polling if it's running. */
    public void setPollRateHz(int rateHz) {
        if (limelight.isRunning()) {
            // The SDK only applies a new rate when polling starts from scratch.
            limelight.stop();
            limelight.setPollRateHz(rateHz);
            limelight.start();
        } else {
            limelight.setPollRateHz(rateHz);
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
        LLResult raw = limelight.getLatestResult();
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
        sender.submit(YAW, () -> limelight.updateRobotOrientation(yawDegrees));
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
        sender.submit(PYTHON, () -> limelight.updatePythonInputs(copy));
    }

    /** @return milliseconds since Python inputs were last delivered, or {@code Long.MAX_VALUE} if never. */
    public long getTimeSincePythonInputsSentMs() {
        return sender.timeSinceSuccessMs(PYTHON);
    }

    // ---------------------------------------------------------------------------------------------
    // Pipelines
    // ---------------------------------------------------------------------------------------------

    /** Switches pipelines. <b>Network call.</b> @return whether the Limelight accepted it. */
    public boolean switchPipeline(int index) {
        return limelight.pipelineSwitch(index);
    }

    /** Reloads the current pipeline. <b>Network call.</b> @return whether the Limelight accepted it. */
    public boolean reloadPipeline() {
        return limelight.reloadPipeline();
    }

    // ---------------------------------------------------------------------------------------------
    // Snapshots
    // ---------------------------------------------------------------------------------------------

    /** Saves the current camera image on the Limelight. <b>Network call.</b> */
    public boolean captureSnapshot(String snapshotName) {
        return limelight.captureSnapshot(snapshotName);
    }

    /** <b>Network call.</b> */
    public boolean deleteSnapshot(String snapshotName) {
        return limelight.deleteSnapshot(snapshotName);
    }

    /** <b>Network call.</b> */
    public boolean deleteAllSnapshots() {
        return limelight.deleteSnapshots();
    }

    // ---------------------------------------------------------------------------------------------
    // Uploads. Without an index the Limelight picks the slot. All are network calls.
    // ---------------------------------------------------------------------------------------------

    /** Uploads a pipeline exported from the Limelight web UI, as JSON. <b>Network call.</b> */
    public boolean uploadPipeline(String pipelineJson) {
        return limelight.uploadPipeline(pipelineJson, null);
    }

    /** Uploads a pipeline into slot {@code index}. <b>Network call.</b> */
    public boolean uploadPipeline(String pipelineJson, int index) {
        return limelight.uploadPipeline(pipelineJson, index);
    }

    /** Uploads an AprilTag field map. Returns false without sending if the map is invalid. <b>Network call.</b> */
    public boolean uploadFieldMap(LLFieldMap fieldMap) {
        return limelight.uploadFieldmap(fieldMap, null);
    }

    /** Uploads an AprilTag field map into slot {@code index}. <b>Network call.</b> */
    public boolean uploadFieldMap(LLFieldMap fieldMap, int index) {
        return limelight.uploadFieldmap(fieldMap, index);
    }

    /** Uploads SnapScript Python code. <b>Network call.</b> */
    public boolean uploadPython(String pythonCode) {
        return limelight.uploadPython(pythonCode, null);
    }

    /** Uploads SnapScript Python code into slot {@code index}. <b>Network call.</b> */
    public boolean uploadPython(String pythonCode, int index) {
        return limelight.uploadPython(pythonCode, index);
    }

    // ---------------------------------------------------------------------------------------------
    // Diagnostics. Network calls (up to ~200 ms if the Limelight is unreachable), so they are never
    // cached or refreshed automatically.
    // ---------------------------------------------------------------------------------------------

    /** Fetches fps, CPU, temperature, and the active pipeline. <b>Network call.</b> */
    public LLStatus fetchStatus() {
        return limelight.getStatus();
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
        switch (source) {
            case DEFAULT:
                return limelight.getCalDefault();
            case FILE:
                return limelight.getCalFile();
            case EEPROM:
                return limelight.getCalEEPROM();
            case LATEST:
                return limelight.getCalLatest();
            default:
                throw new IllegalArgumentException("Unknown calibration source " + source);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------------------------

    /** Stops the background sender. {@link Hardware} calls this when the opmode ends. */
    void stopBackgroundWork() {
        sender.stop();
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
