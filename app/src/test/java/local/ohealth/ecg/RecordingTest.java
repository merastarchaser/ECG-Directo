package local.ohealth.ecg;

import org.junit.Test;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.util.Arrays;
import static org.junit.Assert.*;

public class RecordingTest {
    private Recording recording() {
        float[] samples = new float[Recording.SAMPLE_COUNT];
        for (int i = 0; i < samples.length; i++) samples[i] = (i % 127 - 63) * 0.25f;
        return new Recording(1_791_580_000_000L, samples);
    }

    @Test public void preservesEveryRawSampleAndTimestamp() throws IOException {
        Recording source = recording();
        byte[] bytes = source.encode();
        assertEquals(30012, bytes.length);
        Recording restored = Recording.decode(bytes);
        assertEquals(source.startedAt, restored.startedAt);
        assertArrayEquals(source.samples, restored.samples, 0);
    }

    @Test public void rejectsTruncatedOrOversizedTransfers() {
        byte[] data = recording().encode();
        assertThrows(IOException.class, () -> Recording.decode(Arrays.copyOf(data, data.length - 1)));
        assertThrows(IOException.class, () -> Recording.decode(Arrays.copyOf(data, data.length + 1)));
    }

    @Test public void rejectsUnknownFormatsAndInvalidDates() {
        byte[] data = recording().encode();
        ByteBuffer.wrap(data).putInt(0);
        assertThrows(IOException.class, () -> Recording.decode(data));
        byte[] invalidDate = recording().encode();
        ByteBuffer.wrap(invalidDate).putLong(4, 0);
        assertThrows(IOException.class, () -> Recording.decode(invalidDate));
    }

    @Test public void rejectsNonfiniteSamples() {
        for (float invalid : new float[]{Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            byte[] data = recording().encode();
            ByteBuffer.wrap(data).putFloat(12, invalid);
            assertThrows(IOException.class, () -> Recording.decode(data));
        }
    }

    @Test public void exportsAllSamplesAtFourMillisecondIntervals() throws IOException {
        Recording source = recording();
        StringWriter csv = new StringWriter();
        source.exportCsv(csv);
        String[] lines = csv.toString().split("\n");
        assertEquals(7501, lines.length);
        assertEquals("start_unix_ms,time_ms,ecg_raw", lines[0]);
        for (int i = 0; i < source.samples.length; i++) {
            assertEquals(source.startedAt + "," + i * 4 + "," + source.samples[i], lines[i + 1]);
        }
    }
}
