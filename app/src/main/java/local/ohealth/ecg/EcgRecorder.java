package local.ohealth.ecg;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

final class EcgRecorder implements SensorEventListener {
    private static final int ECG_RAW_PRO = 69812;
    private static final String SENSOR_TYPE = "com.google.wear.sensor.ECG_RAW_PRO";
    private static final int EVENT_PERIOD_US = 4000;
    private static final int WARMUP_SAMPLES = 200;
    private static final long MAX_FRAME_GAP_NS = 160_000_000;
    private static final long CONTACT_LOSS_MS = 250;
    private static final long SENSOR_SILENCE_MS = 750;
    private static final long CAPTURE_TIMEOUT_MS = 85_000;

    interface Listener {
        void onContactDetected();
        void onProgress(int samples);
        void onTrace(float[] samples, int count);
        void onFinished(Recording recording, String error);
    }

    private final SensorManager sensors;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> finish(null, "No se completó la lectura. Intenta de nuevo.");
    private final Runnable contactLost = () -> finish(null, "Medición cancelada. Se perdió el contacto.");
    private final Runnable checkSensorSilence = new Runnable() {
        @Override public void run() {
            long remaining = SENSOR_SILENCE_MS - (SystemClock.uptimeMillis() - lastContactAt);
            if (remaining <= 0) contactLost.run();
            else handler.postDelayed(this, remaining);
        }
    };
    private final float[] samples = new float[Recording.SAMPLE_COUNT];
    private boolean active;
    private boolean contactDetected;
    private boolean contactLossPending;
    private long lastContactAt;
    private int count;
    private int warmup;
    private long startTime;
    private long previousFrame;
    private int reportedProgress;
    private int lastDrawn;

    EcgRecorder(SensorManager sensors, Listener listener) {
        this.sensors = sensors;
        this.listener = listener;
    }

    boolean isActive() {
        return active;
    }

    String start() {
        Sensor ecg = sensors.getDefaultSensor(ECG_RAW_PRO);
        if (ecg == null || !SENSOR_TYPE.equals(ecg.getStringType())) {
            return "Este reloj no expone el sensor ECG compatible.";
        }
        try {
            if (!sensors.registerListener(this, ecg, EVENT_PERIOD_US, handler)) {
                return "Android rechazó el sensor. Revisa el permiso e intenta de nuevo.";
            }
        } catch (SecurityException error) {
            return "Autoriza la frecuencia cardíaca para usar el electrodo.";
        }
        active = true;
        contactDetected = false;
        contactLossPending = false;
        reportedProgress = -1;
        resetContact();
        handler.postDelayed(timeout, CAPTURE_TIMEOUT_MS);
        return null;
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (!active) return;
        float[] values = event.values;
        if (values.length < 8) {
            resetContact();
            return;
        }
        if (values[0] != 1) {
            if (contactDetected && !contactLossPending) {
                contactLossPending = true;
                resetContact();
                handler.postDelayed(contactLost, CONTACT_LOSS_MS);
            }
            return;
        }
        lastContactAt = SystemClock.uptimeMillis();
        if (!contactDetected) {
            contactDetected = true;
            handler.postDelayed(checkSensorSilence, SENSOR_SILENCE_MS);
            listener.onContactDetected();
        }
        if (contactLossPending) {
            contactLossPending = false;
            handler.removeCallbacks(contactLost);
        }
        int frameSamples = (int) values[2];
        if (frameSamples < 1 || frameSamples > 4 || frameSamples != values[2]) {
            resetContact();
            return;
        }
        for (int i = 0; i < frameSamples; i++) {
            if (!Float.isFinite(values[3 + i])) {
                resetContact();
                return;
            }
        }
        if (previousFrame != 0 && (event.timestamp - previousFrame > MAX_FRAME_GAP_NS
                || event.timestamp < previousFrame)) {
            resetContact();
        }
        previousFrame = event.timestamp;
        for (int i = 0; i < frameSamples && count < samples.length; i++) {
            if (warmup < WARMUP_SAMPLES) {
                warmup++;
            } else {
                if (count == 0) startTime = System.currentTimeMillis();
                samples[count++] = values[3 + i];
            }
        }
        reportProgress(count);
        if (count - lastDrawn >= 30) {
            lastDrawn = count;
            listener.onTrace(samples, count);
        }
        if (count == samples.length) finish(new Recording(startTime, samples.clone()), null);
    }

    private void resetContact() {
        previousFrame = 0;
        warmup = 0;
        count = 0;
        if (lastDrawn > 0) listener.onTrace(samples, 0);
        lastDrawn = 0;
        reportProgress(0);
    }

    private void reportProgress(int samples) {
        int seconds = (samples + Recording.SAMPLE_RATE - 1) / Recording.SAMPLE_RATE;
        if (seconds != reportedProgress) {
            reportedProgress = seconds;
            listener.onProgress(samples);
        }
    }

    private void finish(Recording recording, String error) {
        cancel();
        listener.onFinished(recording, error);
    }

    void cancel() {
        active = false;
        sensors.unregisterListener(this);
        handler.removeCallbacks(timeout);
        handler.removeCallbacks(contactLost);
        handler.removeCallbacks(checkSensorSilence);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
