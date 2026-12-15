# Read Limelight results

Read a [Limelight 3A](reference/smart-limelight3-a.md) result once per loop. Check `isValid()` before using the target angles or area.

## Limelight

Select a pipeline at INIT. HWW starts polling automatically.

```java
SmartLimelight3A limelight = hardware.limelight("limelight");
limelight.switchPipeline(0);
```

<details markdown="1">
<summary>Connect by USB or address</summary>

| Lookup | Behavior |
| --- | --- |
| `hardware.limelight(name)` | Requires a matching entry in the active robot configuration. An unknown name throws. |
| `hardware.limelight()` | Discovers one USB camera. Multiple connected cameras at lookup cause an exception. A second camera discovered later produces a warning and empty results. |
| `hardware.limelightAt(address)` | Selects a specific camera by address. Use a separate address for each camera. |

Lookup returns without waiting for camera startup. An unavailable camera produces an empty result. [switchPipeline](reference/smart-limelight3-a.md#switchpipeline) runs in the background and retries after a camera reboot. Check `getPipelineIndex()` on the result to confirm the active pipeline.

</details>

## Results

Use the camera from your robot or opmode field in the active loop.

```java
LimelightResult result = limelight.getResult();
if (result.isValid()) {
    double tx = result.getTx();
    double ty = result.getTy();
    double area = result.getTa();                    // percent of the image
}
```

> **Stale frames retain numbers.** `getTx()`, `getTy()` and `getTa()` can still contain old values. `isValid()` requires a fresh frame and a detected target.

[getResult](reference/smart-limelight3-a.md#getresult) returns the same non-null result throughout a loop. The same camera frame can span several loops.

The default age limit is 250 ms. Change it with `setMaxResultAgeMs(...)`.

<details markdown="1">
<summary>Frame age, connection and blocking calls</summary>

| Check | Meaning |
| --- | --- |
| [isFresh()](reference/limelight-result.md#isfresh) | The estimated image age is within the limit, even if the pipeline found no target. |
| [isValid()](reference/limelight-result.md#isvalid) | The frame is fresh and the SDK reports a target. |
| `getAgeMs()` | Estimated milliseconds since image capture |

```java
if (limelight.isNewFrame()) { }
if (!limelight.isConnected()) { }
```

Use `isNewFrame()` to avoid processing an image twice. `isConnected()` checks receipt within 250 ms independently of the configured freshness limit.

[Network calls](reference/smart-limelight3-a.md#blocking-network-calls) such as `reloadPipeline()`, `captureSnapshot(...)`, uploads and `fetchStatus()` block for a response. Keep them out of loop code. `waitUntilConnected(timeout, unit)` also blocks and is intended for diagnostics.

</details>

[Targets and AprilTag poses](guides/limelight-targets.md) · [USB webcams](guides/webcam.md)
