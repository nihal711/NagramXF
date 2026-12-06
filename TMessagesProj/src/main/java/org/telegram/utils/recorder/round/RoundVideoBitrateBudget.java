package org.telegram.utils.recorder.round;

/**
 * Keeps a recording small enough to be delivered as a round video message.
 *
 * <p>Telegram's servers turn a video message into a regular video once its file is too large.
 * The exact limit is not published: a 10.5 MB recording was converted, and the official clients
 * record at most about 8.3 MB (one minute at roughly 1 Mbps). This budget stays below that.
 *
 * <p>Short messages are the common case, so the budget is spent early: recording starts at the
 * configured bitrate and eases toward a floor that a full length message can still afford. The
 * decision is made from the bytes actually written, so a scene that compresses well keeps the
 * higher bitrate for longer.
 */
final class RoundVideoBitrateBudget {
    static final long MAX_FILE_BYTES = 8_000_000L;
    /** Room for the MP4 index written when the recording is finished. */
    private static final long CONTAINER_RESERVE_BYTES = 150_000L;
    /**
     * The length the budget is planned for. It is a little longer than the longest message so the
     * bitrate does not collapse in the last seconds, when almost no time is left to divide by.
     */
    private static final long PLAN_DURATION_MS = 63_000L;
    private static final long MIN_REMAINING_MS = 1_000L;
    private static final int MIN_BITRATE = 200_000;
    /** Share of the evenly spread bitrate that is kept for the end of a full length message. */
    private static final double FLOOR_SHARE = 0.8;

    private final int peakBitrate;
    private final int floorBitrate;
    private final int audioBitrate;
    private final double spendSeconds;

    RoundVideoBitrateBudget(int peakBitrate, int audioBitrate) {
        this.peakBitrate = Math.max(MIN_BITRATE, peakBitrate);
        this.audioBitrate = Math.max(0, audioBitrate);
        long evenBitrate = usableBits(0L) * 1000L / PLAN_DURATION_MS - this.audioBitrate;
        if (this.peakBitrate <= evenBitrate) {
            floorBitrate = this.peakBitrate;
            spendSeconds = 1.0;
        } else {
            floorBitrate = (int) Math.max(MIN_BITRATE, evenBitrate * FLOOR_SHARE);
            // Spending the surplus over this long starts the recording exactly at the peak.
            spendSeconds = (evenBitrate - floorBitrate) * (PLAN_DURATION_MS / 1000.0)
                    / (this.peakBitrate - floorBitrate);
        }
    }

    /** Returns the video bitrate to use after {@code elapsedMs} with {@code writtenBytes} on disk. */
    int bitrateAt(long elapsedMs, long writtenBytes) {
        double remainingSeconds = Math.max(MIN_REMAINING_MS, PLAN_DURATION_MS - elapsedMs) / 1000.0;
        double remainingBits = usableBits(writtenBytes);
        double surplusBits = remainingBits - (floorBitrate + audioBitrate) * remainingSeconds;
        double bitrate = surplusBits > 0
                ? Math.min(peakBitrate, floorBitrate + surplusBits / spendSeconds)
                : remainingBits / remainingSeconds - audioBitrate;
        return (int) Math.max(MIN_BITRATE, Math.min(peakBitrate, bitrate));
    }

    int getFloorBitrate() {
        return floorBitrate;
    }

    private static long usableBits(long writtenBytes) {
        return (MAX_FILE_BYTES - CONTAINER_RESERVE_BYTES - Math.max(0L, writtenBytes)) * 8L;
    }
}
