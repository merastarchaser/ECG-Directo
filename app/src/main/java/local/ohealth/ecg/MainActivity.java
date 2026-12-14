package local.ohealth.ecg;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity implements EcgRecorder.Listener {
    private static final String HEART_RATE = "android.permission.health.READ_HEART_RATE";
    private static final int ASK_HEART_RATE = 1;
    private static final int EXPORT = 2;
    private static final int PREVIEW_SECONDS = 5;
    private boolean watch;
    private EcgRecorder recorder;
    private Recording recording;
    private File[] files = new File[0];
    private int selected;
    private int second;
    private boolean rawTrace;
    private float[] centeredTrace;
    private long exportingAt;
    private ScrollView scroll;
    private LinearLayout page;
    private LinearLayout details;
    private LinearLayout capture;
    private LinearLayout guide;
    private TextView status;
    private TextView countdown;
    private TextView contactTip;
    private ImageButton measurementBack;
    private TextView date;
    private TextView headline;
    private TextView pulse;
    private TextView notes;
    private TextView metrics;
    private TextView guidance;
    private TextView position;
    private TextView segment;
    private TraceView live;
    private TraceView preview;
    private Button measure;
    private Button newer;
    private Button older;
    private Button previousSegment;
    private Button nextSegment;
    private Button traceMode;

    private final BroadcastReceiver historyUpdates = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            refreshHistory();
            status.setText("Sincronizado desde el reloj");
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        watch = getPackageManager().hasSystemFeature(PackageManager.FEATURE_WATCH);
        if (watch) recorder = new EcgRecorder(getSystemService(SensorManager.class), this);
        buildScreen();
        files = Recording.files(this);
        if (state == null) {
            select(0);
        } else {
            exportingAt = state.getLong("exportingAt");
            rawTrace = state.getBoolean("rawTrace");
            long startedAt = state.getLong("selectedAt");
            int index = 0;
            while (index < files.length && !files[index].equals(Recording.file(this, startedAt))) index++;
            select(index < files.length ? index : 0);
            changeSegment(state.getInt("second"));
        }
        if (watch) PublishRecording.queueHistory(this);
    }

    @Override protected void onStart() {
        super.onStart();
        if (!watch) {
            ContextCompat.registerReceiver(this, historyUpdates, new IntentFilter(RecordingListener.UPDATED),
                    ContextCompat.RECEIVER_NOT_EXPORTED);
            refreshHistory();
            RecordingListener.catchUp(this);
        }
    }

    @Override protected void onStop() {
        if (watch) {
            if (recorder.isActive()) cancelMeasurement();
        } else {
            unregisterReceiver(historyUpdates);
        }
        super.onStop();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong("exportingAt", exportingAt);
        state.putLong("selectedAt", recording == null ? 0 : recording.startedAt);
        state.putInt("second", second);
        state.putBoolean("rawTrace", rawTrace);
    }

    private void buildScreen() {
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                watch ? new int[]{0xff120a0e, 0xff080608} : new int[]{0xff3c1423, 0xff120e12, 0xff100c0f});
        page = EcgUi.column(this);
        page.setPadding(dp(watch ? 26 : 20), dp(watch ? 20 : 16), dp(watch ? 26 : 20), dp(watch ? 30 : 28));
        scroll.addView(page);
        if (watch) {
            LinearLayout viewport = EcgUi.column(this);
            viewport.setBackground(background);
            EcgUi.insets(viewport);
            viewport.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            addMeasurementBack(viewport);
            setContentView(viewport);
        } else {
            scroll.setBackground(background);
            EcgUi.insets(scroll);
            setContentView(scroll);
        }

        TextView eyebrow = label(watch ? "ECG DIRECTO" : "CORAZÓN  /  ELECTROCARDIOGRAMA", 11, EcgUi.ACCENT, true);
        eyebrow.setLetterSpacing(0.12f);
        if (watch) eyebrow.setGravity(Gravity.CENTER);
        EcgUi.add(page, eyebrow, 0);
        if (watch) buildWatch();
        else buildPhone();
    }

    private void addMeasurementBack(LinearLayout viewport) {
        measurementBack = new ImageButton(this);
        measurementBack.setImageResource(R.drawable.ic_measurement_back);
        measurementBack.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        measurementBack.setContentDescription("Volver a la pantalla del ECG");
        measurementBack.setBackground(new InsetDrawable(new RippleDrawable(
                ColorStateList.valueOf(0x33ffffff), EcgUi.panel(this, 0xff38242e, 24), null), dp(5)));
        measurementBack.setOnClickListener(view -> cancelMeasurement());
        LinearLayout.LayoutParams footer = new LinearLayout.LayoutParams(dp(48), dp(48));
        footer.gravity = Gravity.CENTER_HORIZONTAL;
        footer.bottomMargin = dp(6);
        viewport.addView(measurementBack, footer);
        measurementBack.setVisibility(View.GONE);
    }

    private void buildWatch() {
        guide = EcgUi.column(this);
        EcgUi.add(guide, center("♥︎", 34, EcgUi.ACCENT, true), 0);
        EcgUi.add(guide, center("Mide tu ECG", 21, EcgUi.TEXT, true), 2);
        EcgUi.add(guide, center("Siéntate en reposo y apoya los brazos.", 13, EcgUi.MUTED, false), 5);
        EcgUi.add(page, guide, 6);

        capture = EcgUi.column(this);
        countdown = center("30 s", 34, EcgUi.TEXT, true);
        EcgUi.add(capture, countdown, 0);
        live = new TraceView(this, false);
        live.setContentDescription("Señal ECG en vivo");
        live.setBackground(EcgUi.panel(this, 0xff160f14, 12));
        live.setClipToOutline(true);
        LinearLayout.LayoutParams liveLayout = new LinearLayout.LayoutParams(-1, dp(40));
        liveLayout.topMargin = dp(4);
        capture.addView(live, liveLayout);
        LinearLayout tips = EcgUi.card(this, EcgUi.CARD, 14, 6);
        contactTip = center("Toca el electrodo", 13, EcgUi.ACCENT, true);
        EcgUi.add(tips, contactTip, 0);
        EcgUi.add(tips, center("Apoya los brazos.\nRelájate y quédate quieto.", 12, EcgUi.MUTED, false), 4);
        EcgUi.add(capture, tips, 7);
        EcgUi.add(page, capture, 5);
        capture.setVisibility(View.GONE);
        status = center("Sincronización automática", 11, EcgUi.MUTED, false);
        EcgUi.add(page, status, 7);
        measure = button("Medir", true, this::beginMeasurement);
        EcgUi.add(page, measure, 7);

        details = EcgUi.card(this, EcgUi.CARD, 18, 10);
        headline = center("", 15, EcgUi.TEXT, true);
        pulse = center("", 18, EcgUi.ACCENT, true);
        EcgUi.add(details, headline, 0);
        EcgUi.add(details, pulse, 4);
        EcgUi.add(details, center("Consulta el trazado y el análisis orientativo en el teléfono.", 11, EcgUi.MUTED, false), 6);
        EcgUi.add(page, details, 10);
    }

    private void buildPhone() {
        EcgUi.add(page, label("ECG Directo", 36, EcgUi.TEXT, true), 6);
        status = label("Sincronización automática · Wear OS", 13, EcgUi.MUTED, false);
        EcgUi.add(page, status, 6);
        guide = EcgUi.card(this, EcgUi.CARD, 22, 20);
        EcgUi.add(guide, label("Tu próxima lectura aparecerá aquí", 22, EcgUi.TEXT, true), 0);
        EcgUi.add(guide, label("Mide en el reloj vinculado. El teléfono recibe el registro en segundo plano.",
                15, EcgUi.MUTED, false), 9);
        EcgUi.add(page, guide, 20);
        details = EcgUi.column(this);
        EcgUi.add(page, details, 18);

        LinearLayout result = EcgUi.card(this, 0xff38212b, 22, 16);
        date = label("", 13, EcgUi.MUTED, false);
        headline = label("", 26, EcgUi.TEXT, true);
        pulse = label("", 22, EcgUi.ACCENT, true);
        notes = label("", 14, EcgUi.MUTED, false);
        EcgUi.add(result, date, 0);
        EcgUi.add(result, headline, 8);
        EcgUi.add(result, pulse, 8);
        EcgUi.add(result, notes, 9);
        EcgUi.add(details, result, 0);

        LinearLayout waveform = EcgUi.card(this, EcgUi.CARD, 22, 14);
        EcgUi.add(waveform, label("Trazado", 22, EcgUi.TEXT, true), 0);
        segment = label("", 13, EcgUi.MUTED, false);
        EcgUi.add(waveform, segment, 6);
        preview = new TraceView(this, false);
        LinearLayout.LayoutParams chart = new LinearLayout.LayoutParams(-1, dp(158));
        chart.topMargin = dp(10);
        waveform.addView(preview, chart);
        previousSegment = button("‹ 5 s", false, () -> changeSegment(second - PREVIEW_SECONDS));
        nextSegment = button("5 s ›", false, () -> changeSegment(second + PREVIEW_SECONDS));
        EcgUi.add(waveform, EcgUi.row(this, previousSegment, nextSegment), 9);
        traceMode = button("Ver señal bruta", false, () -> {
            rawTrace = !rawTrace;
            changeSegment(second);
        });
        EcgUi.add(waveform, traceMode, 7);
        EcgUi.add(waveform, button("Ver hoja completa", true, this::openSheet), 10);
        EcgUi.add(waveform, button("Exportar CSV", false, this::startExport), 7);
        EcgUi.add(details, waveform, 12);

        LinearLayout analysis = EcgUi.card(this, EcgUi.CARD, 22, 16);
        EcgUi.add(analysis, label("Análisis de la señal", 22, EcgUi.TEXT, true), 0);
        metrics = label("", 15, EcgUi.TEXT, false);
        metrics.setLineSpacing(dp(3), 1f);
        EcgUi.add(analysis, metrics, 8);
        EcgUi.add(analysis, label("R–R es el tiempo entre dos latidos detectados. Su variación describe el registro y puede cambiar con la respiración, el movimiento o el contacto.",
                14, EcgUi.MUTED, false), 10);
        EcgUi.add(details, analysis, 12);

        LinearLayout advice = EcgUi.card(this, EcgUi.CARD, 22, 16);
        EcgUi.add(advice, label("Cuándo consultar", 22, EcgUi.TEXT, true), 0);
        guidance = label("", 15, EcgUi.TEXT, false);
        EcgUi.add(advice, guidance, 9);
        EcgUi.add(advice, label("Busca atención urgente si tienes dolor en el pecho, falta de aire o desmayo. Guíate por tus síntomas aunque el trazado parezca estable.",
                14, EcgUi.MUTED, false), 10);
        EcgUi.add(advice, label("Análisis orientativo de una derivación. Evita autodiagnosticarte o tomar decisiones de tratamiento con esta lectura.",
                14, EcgUi.ACCENT, true), 10);
        EcgUi.add(details, advice, 12);

        position = label("", 15, EcgUi.MUTED, false);
        EcgUi.add(details, position, 16);
        newer = button("‹ Más reciente", false, () -> select(selected - 1));
        older = button("Anterior ›", false, () -> select(selected + 1));
        EcgUi.add(details, EcgUi.row(this, newer, older), 8);
    }

    private int dp(int value) { return EcgUi.dp(this, value); }

    private TextView label(String text, int size, int color, boolean bold) {
        return EcgUi.text(this, text, size, color, bold);
    }

    private TextView center(String text, int size, int color, boolean bold) {
        TextView view = label(text, size, color, bold);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private Button button(String text, boolean primary, Runnable action) {
        return EcgUi.button(this, text, watch, primary, action);
    }

    private void beginMeasurement() {
        if (checkSelfPermission(HEART_RATE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{HEART_RATE}, ASK_HEART_RATE);
            return;
        }
        String error = recorder.start();
        if (error != null) status.setText(error);
        else {
            contactTip.setText("Toca el electrodo");
            live.showLive(null, 0);
            showCapture(true);
        }
    }

    private void cancelMeasurement() {
        recorder.cancel();
        showCapture(false);
        status.setText("Medición cancelada");
    }

    private void showCapture(boolean active) {
        page.setPadding(dp(26), dp(active ? 12 : 20), dp(26), dp(active ? 8 : 30));
        capture.setVisibility(active ? View.VISIBLE : View.GONE);
        guide.setVisibility(active || recording != null ? View.GONE : View.VISIBLE);
        details.setVisibility(!active && recording != null ? View.VISIBLE : View.GONE);
        measure.setVisibility(active ? View.GONE : View.VISIBLE);
        status.setVisibility(active ? View.GONE : View.VISIBLE);
        measurementBack.setVisibility(active ? View.VISIBLE : View.GONE);
        measure.setText(recording == null ? "Medir" : "Medir de nuevo");
        if (active) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        scroll.scrollTo(0, 0);
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != ASK_HEART_RATE) return;
        boolean granted = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        status.setText(granted ? "Permiso concedido. Pulsa Medir." : "Autoriza la frecuencia cardíaca en Ajustes para medir.");
    }

    @Override public void onContactDetected() {
        contactTip.setText("Mantén el contacto");
    }

    @Override public void onProgress(int samples) {
        countdown.setText((30 - samples / Recording.SAMPLE_RATE) + " s");
    }

    @Override public void onTrace(float[] samples, int count) { live.showLive(samples, count); }

    @Override public void onFinished(Recording completed, String error) {
        if (completed == null) {
            showCapture(false);
            status.setText(error);
            return;
        }
        try {
            completed.save(this);
            PublishRecording.queue(this, completed.startedAt);
            files = Recording.files(this);
            select(0);
            status.setText("Guardado · Envío automático");
            android.util.Log.i("ECGDirecto", "ECG capturado y guardado");
        } catch (IOException failure) {
            status.setText("No se pudo guardar el ECG");
        }
        showCapture(false);
    }

    private void refreshHistory() {
        File previouslySelected = recording == null ? null : Recording.file(this, recording.startedAt);
        files = Recording.files(this);
        if (selected == 0) {
            if (previouslySelected == null || files.length == 0 || !previouslySelected.equals(files[0])) select(0);
        } else {
            for (int i = 0; i < files.length; i++) {
                if (files[i].equals(previouslySelected)) {
                    selected = i;
                    updateHistoryPosition();
                    return;
                }
            }
            select(0);
        }
    }

    private void select(int index) {
        recording = null;
        if (files.length != 0) {
            selected = Math.max(0, Math.min(index, files.length - 1));
            try {
                recording = Recording.load(files[selected]);
            } catch (IOException error) {
                status.setText("No se pudo abrir este registro");
            }
        }
        details.setVisibility(recording == null ? View.GONE : View.VISIBLE);
        guide.setVisibility(recording == null ? View.VISIBLE : View.GONE);
        if (recording == null) return;
        RhythmAnalysis analysis = RhythmAnalysis.analyze(recording.samples);
        boolean usable = analysis.pattern != RhythmAnalysis.Pattern.INCONCLUSIVE;
        String heading = switch (analysis.pattern) {
            case STEADY -> "Intervalos estables";
            case VARIABLE -> "Intervalos variables";
            case INCONCLUSIVE -> "Lectura no concluyente";
        };
        headline.setText(heading);
        pulse.setText(usable ? "♥︎  " + analysis.bpm + " lpm estimados" : "Frecuencia sin estimar");
        if (watch) {
            measure.setText("Medir de nuevo");
            return;
        }
        date.setText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("es"))
                .format(new Date(recording.startedAt)));
        notes.setText(usable ? "Estimación orientativa · 30 s · Una derivación" : "El algoritmo no pudo separar los latidos con suficiente consistencia.");
        metrics.setText(usable ? analysis.beats + " latidos detectados\nR–R mediano  " + analysis.medianIntervalMs
                + " ms\nVariación entre intervalos  " + analysis.variationPercent + " %"
                : "Calidad para estimar intervalos: insuficiente. El trazado completo sigue disponible.");
        guidance.setText(switch (analysis.pattern) {
            case STEADY -> "Si tienes palpitaciones que vuelven o empeoran, comparte el trazado con un profesional de salud.";
            case VARIABLE -> "Repite la lectura en reposo. Si la variación vuelve a aparecer o tienes palpitaciones recurrentes, comparte los trazados con un profesional de salud.";
            case INCONCLUSIVE -> "Repite la medición con el brazo apoyado, el reloj ajustado y el dedo quieto. Consulta si tienes palpitaciones recurrentes o te preocupa lo que sientes.";
        });
        centeredTrace = TraceView.centered(recording.samples);
        updateHistoryPosition();
        changeSegment(0);
    }

    private void updateHistoryPosition() {
        position.setText("Registro " + (selected + 1) + " de " + files.length);
        newer.setEnabled(selected > 0);
        older.setEnabled(selected + 1 < files.length);
    }

    private void changeSegment(int start) {
        if (watch || recording == null) return;
        second = Math.max(0, Math.min(30 - PREVIEW_SECONDS, start));
        preview.show(rawTrace ? recording.samples : centeredTrace, second, PREVIEW_SECONDS);
        segment.setText(second + "–" + (second + PREVIEW_SECONDS) + " s  ·  "
                + (rawTrace ? "Señal bruta" : "Deriva reducida") + "  ·  Amplitud sin calibrar");
        traceMode.setText(rawTrace ? "Reducir deriva" : "Ver señal bruta");
        previousSegment.setEnabled(second > 0);
        nextSegment.setEnabled(second + PREVIEW_SECONDS < 30);
    }

    private void openSheet() {
        if (recording != null) {
            startActivity(new Intent(this, SheetActivity.class).putExtra(SheetActivity.STARTED_AT, recording.startedAt)
                    .putExtra(SheetActivity.RAW_TRACE, rawTrace));
        }
    }

    private void startExport() {
        if (recording == null) return;
        exportingAt = recording.startedAt;
        Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv")
                .addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_TITLE, "ecg-" + exportingAt + ".csv");
        startActivityForResult(save, EXPORT);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != EXPORT || result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Recording toExport = Recording.load(Recording.file(this, exportingAt));
            try (OutputStream stream = getContentResolver().openOutputStream(data.getData())) {
                if (stream == null) throw new IOException("Archivo de destino no disponible");
                try (Writer output = new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
                    toExport.exportCsv(output);
                }
            }
            status.setText("CSV exportado");
        } catch (IOException error) {
            status.setText("No se pudo exportar el CSV");
        }
    }
}
