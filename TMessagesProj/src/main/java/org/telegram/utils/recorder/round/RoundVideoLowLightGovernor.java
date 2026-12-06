package org.telegram.utils.recorder.round;

import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.os.SystemClock;
import android.util.Range;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Keeps the camera from slowing down further than a chosen frame rate in dim light.
 *
 * Camera2 offers no way to ask for "30 fps, but no slower than 24": phones usually advertise only
 * a pinned range such as [30, 30] and a wide one such as [10, 30]. The governor starts on the
 * wide range, so auto exposure decides when light runs out, and pins the camera to the floor rate
 * once the sensor is observed running below it. It hands control back when the exposure the pinned
 * camera reports would also fit a 30 fps frame.
 *
 * Changing the range stalls the camera for a few frames, so the last decision is remembered for a
 * while: a second recording in the same dim room starts pinned instead of stalling again.
 *
 * All methods run on the camera handler thread.
 */
final class RoundVideoLowLightGovernor {

    /** Frames below the floor before the camera is pinned to it, about a quarter of a second. */
    private static final int SLOW_FRAMES_TO_PIN = 6;
    /** Frames with spare exposure before the wide range is restored, about a second. */
    private static final int BRIGHT_FRAMES_TO_RELEASE = 24;
    /** A fall below the floor this soon after a release means the release was premature. */
    private static final long RELAPSE_WINDOW_NS = 4_000_000_000L;
    private static final long NOMINAL_INTERVAL_NS = 1_000_000_000L / 30;
    /** How long a pinned camera is assumed to still be in the same light. */
    private static final long MEMORY_NS = 10L * 60 * 1_000_000_000L;

    private static String rememberedCameraId;
    private static int rememberedFloorFps;
    private static long rememberedAtNs;

    private final int floorFps;

    private String cameraId;
    private Range<Integer> pinnedRange;
    private boolean unavailable;
    private boolean locked;
    private int slowFrames;
    private int brightFrames;
    private long releasedAtNs;

    RoundVideoLowLightGovernor(@NonNull RoundVideoSession.LowLight mode) {
        floorFps = mode.getFloorFps();
    }

    /** Range that must replace the selected one for {@code id}, or null to leave it alone. */
    @Nullable
    Range<Integer> rangeFor(
            @Nullable String id,
            @Nullable CameraCharacteristics characteristics,
            @Nullable Range<Integer> selectedRange
    ) {
        if (!governs(id, characteristics, selectedRange)) return null;
        select(id, characteristics);
        return pinnedRange;
    }

    private boolean governs(
            @Nullable String id,
            @Nullable CameraCharacteristics characteristics,
            @Nullable Range<Integer> selectedRange
    ) {
        // Nothing to govern unless the selected range reaches below the floor.
        return id != null && characteristics != null && selectedRange != null
                && floorFps > 0
                && selectedRange.getLower() < floorFps
                && selectedRange.getUpper() >= floorFps;
    }

    private void select(@NonNull String id, @NonNull CameraCharacteristics characteristics) {
        if (id.equals(cameraId)) return;
        cameraId = id;
        pinnedRange = null;
        unavailable = false;
        locked = false;
        slowFrames = 0;
        brightFrames = 0;
        releasedAtNs = 0L;
        synchronized (RoundVideoLowLightGovernor.class) {
            if (id.equals(rememberedCameraId)
                    && rememberedFloorFps == floorFps
                    && SystemClock.elapsedRealtimeNanos() - rememberedAtNs < MEMORY_NS) {
                pinnedRange = findPinnedRange(characteristics);
            }
        }
    }

    private void remember(boolean pinned) {
        synchronized (RoundVideoLowLightGovernor.class) {
            if (pinned) {
                rememberedCameraId = cameraId;
                rememberedFloorFps = floorFps;
                rememberedAtNs = SystemClock.elapsedRealtimeNanos();
            } else if (cameraId != null && cameraId.equals(rememberedCameraId)) {
                rememberedCameraId = null;
            }
        }
    }

    /**
     * Feeds one captured frame. Returns true when the repeating request must be submitted again
     * because {@link #rangeFor} changed.
     */
    boolean onFrame(
            @Nullable String id,
            @Nullable CameraCharacteristics characteristics,
            @Nullable Range<Integer> selectedRange,
            long sensorIntervalNs,
            @NonNull TotalCaptureResult result
    ) {
        if (!governs(id, characteristics, selectedRange)) return false;
        select(id, characteristics);
        if (unavailable) return false;
        return pinnedRange == null
                ? pinIfTooSlow(characteristics, sensorIntervalNs)
                : releaseIfBright(characteristics, result);
    }

    private boolean pinIfTooSlow(@NonNull CameraCharacteristics characteristics, long sensorIntervalNs) {
        long floorIntervalNs = 1_000_000_000L / floorFps;
        // 6% tolerance: a sensor asked for a frame rate often runs a little under it. Intervals
        // several times too long are dropped frames rather than auto exposure.
        boolean slow = sensorIntervalNs > floorIntervalNs * 106 / 100
                && sensorIntervalNs < floorIntervalNs * 4;
        slowFrames = slow ? slowFrames + 1 : 0;
        if (slowFrames < SLOW_FRAMES_TO_PIN) return false;
        Range<Integer> range = findPinnedRange(characteristics);
        if (range == null) {
            unavailable = true;
            return false;
        }
        pinnedRange = range;
        remember(true);
        slowFrames = 0;
        brightFrames = 0;
        if (releasedAtNs != 0L && SystemClock.elapsedRealtimeNanos() - releasedAtNs < RELAPSE_WINDOW_NS) {
            locked = true;
        }
        return true;
    }

    private boolean releaseIfBright(
            @NonNull CameraCharacteristics characteristics,
            @NonNull TotalCaptureResult result
    ) {
        remember(true);
        if (locked) return false;
        Long exposureNs = result.get(CaptureResult.SENSOR_EXPOSURE_TIME);
        if (exposureNs == null) return false;
        Integer sensitivity = result.get(CaptureResult.SENSOR_SENSITIVITY);
        Range<Integer> sensitivityRange = characteristics.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
        // Exposure time times gain is the light the scene needs. At 30 fps the camera can supply
        // one frame time at full gain; ask for a quarter less than that before letting go, so the
        // camera does not drop below the floor again straight away.
        double needed = (double) exposureNs
                * (sensitivity == null || sensitivityRange == null ? 1d : (double) sensitivity / sensitivityRange.getUpper());
        brightFrames = needed <= NOMINAL_INTERVAL_NS * 0.75d ? brightFrames + 1 : 0;
        if (brightFrames < BRIGHT_FRAMES_TO_RELEASE) return false;
        remember(false);
        pinnedRange = null;
        slowFrames = 0;
        brightFrames = 0;
        releasedAtNs = SystemClock.elapsedRealtimeNanos();
        return true;
    }

    /** The tightest advertised range that tops out at the floor rate, such as [24, 24]. */
    @Nullable
    private Range<Integer> findPinnedRange(@NonNull CameraCharacteristics characteristics) {
        Range<Integer>[] ranges = characteristics.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
        if (ranges == null) return null;
        Range<Integer> best = null;
        for (Range<Integer> range : ranges) {
            if (range.getUpper() != floorFps) continue;
            if (best == null || range.getLower() > best.getLower()) best = range;
        }
        return best;
    }

    @NonNull
    String describe() {
        return "floor=" + floorFps + ", pinned=" + pinnedRange + ", locked=" + locked;
    }
}
