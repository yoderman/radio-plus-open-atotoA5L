package fi.radioplus.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class RemoteTuningTest {
    @Test public void endsWhenTheRadioStopsSearching() {
        RemoteTuning scan = new RemoteTuning(RemoteTuning.SCAN, 0);
        assertFalse(scan.finished(true, 530, 500));
        assertFalse(scan.finished(true, 540, 20_000));
        assertTrue(scan.finished(false, 530, 20_500));
    }

    @Test public void seekWithoutASearchingFlagEndsOnceTheDialRests() {
        RemoteTuning seek = new RemoteTuning(RemoteTuning.SEEK, 0);
        assertFalse(seek.finished(false, 88_100, 100));
        assertFalse(seek.finished(false, 88_500, 600));
        assertFalse(seek.finished(false, 88_500, 1_100));
        assertTrue(seek.finished(false, 88_500, 2_100));
    }

    @Test public void seekEndsIfTheSearchingFlagSticks() {
        RemoteTuning seek = new RemoteTuning(RemoteTuning.SEEK, 0);
        assertFalse(seek.finished(true, 88_100, 100));
        assertFalse(seek.finished(true, 88_500, 600));
        assertTrue(seek.finished(true, 88_500, 3_600));
    }

    @Test public void givesUpOnARadioThatNeverStops() {
        RemoteTuning seek = new RemoteTuning(RemoteTuning.SEEK, 0);
        assertFalse(seek.finished(true, 88_100, 29_000));
        assertTrue(seek.finished(true, 88_100, 30_000));
    }
}
