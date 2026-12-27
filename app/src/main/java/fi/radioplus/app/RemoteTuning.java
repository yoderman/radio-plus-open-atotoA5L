package fi.radioplus.app;

/**
 * A seek or scan that another app asked for through the media session, and when
 * to call it over. The stock radio does the searching; this only watches it.
 */
final class RemoteTuning {
    // Custom actions and the playback state extra are Yoder Launcher's side of the contract.
    static final String SEEK_UP = "fi.radioplus.app.action.SEEK_UP";
    static final String SEEK_DOWN = "fi.radioplus.app.action.SEEK_DOWN";
    static final String SCAN_AM = "fi.radioplus.app.action.SCAN_AM";
    static final String SCAN_FM = "fi.radioplus.app.action.SCAN_FM";
    static final String SCAN_STOP = "fi.radioplus.app.action.SCAN_STOP";
    static final String EXTRA_TUNING = "fi.radioplus.app.extra.TUNING";

    static final String SEEK = "seek";
    static final String SCAN = "scan";

    static final long POLL_MS = 500L;
    private static final long START_GRACE_MS = 5_000L;
    private static final long SETTLED_MS = 1_500L;
    private static final long SEEK_STUCK_MS = 3_000L;
    private static final long SEEK_MAX_MS = 30_000L;
    private static final long SCAN_MAX_MS = 90_000L;

    final String kind;
    // Where a seek set out from. Set on the radio's thread before the first reading.
    volatile int fromBand = -1;
    volatile int fromFrequency = -1;
    private final long startedAt;
    private boolean sawBusy;
    private int firstFrequency = -1;
    private int frequency = -1;
    private long changedAt;

    RemoteTuning(String kind, long now) {
        this.kind = kind;
        startedAt = changedAt = now;
    }

    /** Takes one reading of the tuner and says whether the search has ended. */
    boolean finished(boolean busy, int khz, long now) {
        if (firstFrequency < 0) firstFrequency = khz;
        if (khz != frequency) {
            frequency = khz;
            changedAt = now;
        }
        if (now - startedAt >= (SCAN.equals(kind) ? SCAN_MAX_MS : SEEK_MAX_MS)) return true;
        // The A5L can go on saying it is searching after the dial has stopped.
        if (SEEK.equals(kind) && khz != firstFrequency && now - changedAt >= SEEK_STUCK_MS) return true;
        if (busy) {
            sawBusy = true;
            return false;
        }
        if (sawBusy) return true;
        // Some radios never report that they are searching. A seek is then over
        // once the dial has moved and rested.
        if (SEEK.equals(kind) && khz != firstFrequency) return now - changedAt >= SETTLED_MS;
        return now - startedAt >= START_GRACE_MS && now - changedAt >= START_GRACE_MS;
    }
}
