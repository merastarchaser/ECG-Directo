package local.ohealth.ecg;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.IOException;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public final class SheetActivity extends Activity {
    static final String STARTED_AT = "startedAt";
    static final String RAW_TRACE = "rawTrace";
    private boolean rawTrace;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Recording recording;
        try {
            recording = Recording.load(Recording.file(this, getIntent().getLongExtra(STARTED_AT, 0)));
        } catch (IOException error) {
            finish();
            return;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xfffff8f6);
        EcgUi.insets(scroll);
        LinearLayout sheet = EcgUi.column(this);
        int padding = EcgUi.dp(this, 18);
        int vertical = EcgUi.dp(this, 8);
        sheet.setPadding(padding, vertical, padding, vertical);
        scroll.addView(sheet);
        setContentView(scroll);
        rawTrace = state != null ? state.getBoolean(RAW_TRACE) : getIntent().getBooleanExtra(RAW_TRACE, false);
        WindowInsetsController systemBars = getWindow().getInsetsController();
        if (systemBars != null) {
            int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            systemBars.setSystemBarsAppearance(light, light);
        }
        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView back = EcgUi.text(this, "‹  Volver", 15, 0xff98213f, true);
        back.setMinHeight(EcgUi.dp(this, 44));
        back.setGravity(android.view.Gravity.CENTER_VERTICAL);
        back.setOnClickListener(view -> finish());
        header.addView(back, new LinearLayout.LayoutParams(EcgUi.dp(this, 90), -2));
        header.addView(EcgUi.text(this, "Electrocardiograma · 30 s", 23, 0xff3c1925, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView toggle = EcgUi.text(this, "", 14, 0xff98213f, true);
        toggle.setMinHeight(EcgUi.dp(this, 44));
        toggle.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.addView(toggle);
        EcgUi.add(sheet, header, 0);
        String date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("es"))
                .format(new Date(recording.startedAt));
        EcgUi.add(sheet, EcgUi.text(this, date + "   ·   Una derivación   ·   250 Hz nominales", 13, 0xff6e4653, false), 0);
        TextView scale = EcgUi.text(this, "", 13, 0xff6e4653, false);
        EcgUi.add(sheet, scale, 4);
        TraceView[] strips = new TraceView[3];
        for (int start = 0; start < 30; start += 10) {
            EcgUi.add(sheet, EcgUi.text(this, start + "–" + (start + 10) + " s", 13, 0xff7b2440, true), 6);
            TraceView trace = new TraceView(this, true);
            strips[start / 10] = trace;
            sheet.addView(trace, new LinearLayout.LayoutParams(-1, EcgUi.dp(this, 75)));
        }
        float[] centered = TraceView.centered(recording.samples);
        Runnable redraw = () -> {
            float[] signal = rawTrace ? recording.samples : centered;
            scale.setText((rawTrace ? "Señal bruta" : "Deriva reducida")
                    + " · Amplitud sin calibrar · Escala común en las tres tiras");
            toggle.setText(rawTrace ? "Reducir deriva" : "Ver señal bruta");
            for (int i = 0; i < strips.length; i++) strips[i].show(signal, i * 10, 10);
        };
        toggle.setOnClickListener(view -> {
            rawTrace = !rawTrace;
            redraw.run();
        });
        redraw.run();
        scroll.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int available = scroll.getHeight() - scroll.getPaddingTop() - scroll.getPaddingBottom();
            int stripHeight = Math.max(EcgUi.dp(this, 48),
                    Math.min(EcgUi.dp(this, 125), (available - EcgUi.dp(this, 164)) / 3));
            for (TraceView strip : strips) {
                if (strip.getLayoutParams().height != stripHeight) {
                    strip.setLayoutParams(new LinearLayout.LayoutParams(-1, stripHeight));
                }
            }
        });
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean(RAW_TRACE, rawTrace);
    }
}
