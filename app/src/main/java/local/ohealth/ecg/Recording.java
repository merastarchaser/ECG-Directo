package local.ohealth.ecg;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collections;

final class Recording {
    static final int SAMPLE_RATE = 250;
    static final int SAMPLE_COUNT = 30 * SAMPLE_RATE;
    private static final int MAGIC = 0x45434731;
    private static final int PAYLOAD_BYTES = 4 + 8 + SAMPLE_COUNT * 4;
    final long startedAt;
    final float[] samples;

    Recording(long startedAt, float[] samples) {
        this.startedAt = startedAt;
        this.samples = samples;
    }

    byte[] encode() {
        ByteBuffer buffer = ByteBuffer.allocate(PAYLOAD_BYTES);
        buffer.putInt(MAGIC).putLong(startedAt);
        for (float sample : samples) buffer.putFloat(sample);
        return buffer.array();
    }

    static Recording decode(byte[] bytes) throws IOException {
        if (bytes.length != PAYLOAD_BYTES) throw new IOException("Longitud de registro incorrecta");
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        if (buffer.getInt() != MAGIC) throw new IOException("Formato de registro desconocido");
        long startedAt = buffer.getLong();
        if (startedAt <= 0) throw new IOException("Fecha de registro incorrecta");
        float[] samples = new float[SAMPLE_COUNT];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = buffer.getFloat();
            if (!Float.isFinite(samples[i])) throw new IOException("Muestra de ECG no válida");
        }
        return new Recording(startedAt, samples);
    }

    void save(Context context) throws IOException {
        File dir = new File(context.getFilesDir(), "ecg");
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("No se pudo crear el historial");
        }
        AtomicFile file = new AtomicFile(file(context, startedAt));
        FileOutputStream output = file.startWrite();
        try {
            output.write(encode());
            file.finishWrite(output);
        } catch (IOException error) {
            file.failWrite(output);
            throw error;
        }
    }

    static File file(Context context, long startedAt) {
        return new File(context.getFilesDir(), "ecg/" + startedAt + ".ecg");
    }

    static File[] files(Context context) {
        File dir = new File(context.getFilesDir(), "ecg");
        File[] files = dir.listFiles((parent, name) -> name.endsWith(".ecg"));
        if (files == null) return new File[0];
        Arrays.sort(files, Collections.reverseOrder());
        return files;
    }

    static Recording load(File file) throws IOException {
        return decode(new AtomicFile(file).readFully());
    }

    void exportCsv(Writer output) throws IOException {
        output.write("start_unix_ms,time_ms,ecg_raw\n");
        for (int i = 0; i < samples.length; i++) {
            output.write(startedAt + "," + i * (1000 / SAMPLE_RATE) + "," + samples[i] + "\n");
        }
    }
}
