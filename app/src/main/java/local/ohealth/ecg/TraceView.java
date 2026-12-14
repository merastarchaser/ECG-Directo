package local.ohealth.ecg;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class TraceView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final boolean paper;
    private float[] samples;
    private int first;
    private int count;
    private double low;
    private double high;

    TraceView(Context context, boolean paper) {
        super(context);
        this.paper = paper;
    }

    void show(float[] signal, int startSecond, int seconds) {
        samples = signal;
        first = startSecond * Recording.SAMPLE_RATE;
        count = seconds * Recording.SAMPLE_RATE;
        setScale(0, samples.length);
        setContentDescription("Trazado del segundo " + startSecond + " al " + (startSecond + seconds));
        invalidate();
    }

    static float[] centered(float[] raw) {
        int radius = Recording.SAMPLE_RATE / 2;
        double[] cumulative = new double[raw.length + 1];
        for (int i = 0; i < raw.length; i++) cumulative[i + 1] = cumulative[i] + raw[i];
        float[] result = new float[raw.length];
        for (int i = 0; i < result.length; i++) {
            // Keep the baseline window centered so linear drift cancels at the edges too.
            int half = Math.min(radius, Math.min(i, raw.length - 1 - i));
            double baseline = (cumulative[i + half + 1] - cumulative[i - half]) / (2 * half + 1);
            result[i] = (float) (raw[i] - baseline);
        }
        return result;
    }

    void showLive(float[] incoming, int received) {
        samples = incoming;
        count = Math.min(received, 3 * Recording.SAMPLE_RATE);
        first = received - count;
        if (count > 0) setScale(first, count);
        invalidate();
    }

    private void setScale(int start, int length) {
        low = high = samples[start];
        for (int i = start + 1; i < start + length; i++) {
            low = Math.min(low, samples[i]);
            high = Math.max(high, samples[i]);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(paper ? 0xfffff8f6 : 0xff160f14);
        float width = getWidth();
        float height = getHeight();
        int span = paper ? count : Math.max(count, 3 * Recording.SAMPLE_RATE);
        if (width <= 0 || height <= 0 || span < 2) return;
        float small = width * 10 / span; // 40 ms at the nominal 250 Hz.
        paint.setStrokeWidth(1f);
        for (int i = 0; i * small < width; i++) {
            if (i % 5 != 0 && small < 3) continue;
            gridColor(i % 5 == 0);
            canvas.drawLine(i * small, 0, i * small, height, paint);
        }
        float step = Math.max(3, small);
        for (int i = 0; i * step < height; i++) {
            gridColor(i % 5 == 0);
            canvas.drawLine(0, i * step, width, i * step, paint);
        }
        if (count < 2) return;
        double scale = Math.max(1, high - low);
        double center = (high + low) / 2;
        line.reset();
        for (int i = 0; i < count; i++) {
            float x = width * i / (span - 1);
            float y = (float) (height * (0.5 - 0.82 * (samples[first + i] - center) / scale));
            if (i == 0) line.moveTo(x, y);
            else line.lineTo(x, y);
        }
        paint.setColor(paper ? 0xffa21c41 : 0xffff647f);
        paint.setStrokeWidth(getResources().getDisplayMetrics().density * (paper ? 1.1f : 1.55f));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        canvas.drawPath(line, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void gridColor(boolean major) {
        paint.setColor(paper ? (major ? 0xffe7a6b2 : 0xfff6dae0)
                : (major ? 0xff54303d : 0xff301c26));
    }
}
