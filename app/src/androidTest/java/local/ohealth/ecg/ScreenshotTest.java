package local.ohealth.ecg;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.widget.ScrollView;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import org.junit.Test;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;
import static org.junit.Assert.*;

/** Screenshots render production views using synthetic signals on isolated emulators. */
public class ScreenshotTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final Context context = instrumentation.getTargetContext();
    private static final long FIXTURE_TIME = 1_791_580_000_000L;

    private Recording fixture(boolean variable, boolean noisy, long timestamp) {
        float[] signal = new float[Recording.SAMPLE_COUNT];
        Random random = new Random(108);
        for (int i = 0; i < signal.length; i++) {
            signal[i] = noisy ? random.nextFloat() * 400 : (float) (12 * Math.sin(i * 0.002));
        }
        if (!noisy) {
            int beat = 150;
            int index = 0;
            while (beat < signal.length - 100) {
                for (int j = -55; j <= 70; j++) {
                    signal[beat + j] += (float) (300 * Math.exp(-j * j / 16.0)
                            - 65 * Math.exp(-(j - 9) * (j - 9) / 14.0)
                            + 30 * Math.exp(-(j - 48) * (j - 48) / 160.0));
                }
                beat += variable ? new int[]{170, 240, 190, 220}[index++ % 4] : 200;
            }
        }
        return new Recording(timestamp, signal);
    }

    private void invoke(Activity activity, String name, Class<?>[] types, Object... arguments) {
        try {
            Method method = activity.getClass().getDeclaredMethod(name, types);
            method.setAccessible(true);
            method.invoke(activity, arguments);
        } catch (Exception error) {
            throw new AssertionError(error);
        }
    }

    private ScrollView scroll(MainActivity activity) {
        try {
            Field field = MainActivity.class.getDeclaredField("scroll");
            field.setAccessible(true);
            return (ScrollView) field.get(activity);
        } catch (Exception error) {
            throw new AssertionError(error);
        }
    }

    private void screenshot(String name) throws Exception {
        instrumentation.waitForIdleSync();
        SystemClock.sleep(500);
        Bitmap bitmap = instrumentation.getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        File directory = new File(context.getExternalFilesDir(null), "screenshots");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream file = new FileOutputStream(new File(directory, name + ".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, file));
        }
        bitmap.recycle();
    }

    @Test public void renderDocumentationScreens() throws Exception {
        assertEquals("Set ecgScreenshots=true only on an isolated emulator", "true",
                InstrumentationRegistry.getArguments().getString("ecgScreenshots"));
        File[] previous = Recording.files(context);
        assertEquals("Documentation capture requires empty app storage", 0, previous.length);
        MainActivity activity = (MainActivity) instrumentation.startActivitySync(
                new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        boolean watch = context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_WATCH);
        screenshot(watch ? "watch-ready" : "phone-empty");
        Recording stable = fixture(false, false, FIXTURE_TIME);
        if (watch) {
            instrumentation.runOnMainSync(() -> {
                invoke(activity, "showCapture", new Class<?>[]{boolean.class}, true);
                activity.onContactDetected();
                activity.onProgress(3750);
                activity.onTrace(stable.samples, 3750);
            });
            screenshot("watch-capture");
            instrumentation.runOnMainSync(() -> {
                scroll(activity).scrollTo(0, 200);
            });
            screenshot("watch-fixed-back");
            instrumentation.runOnMainSync(() -> activity.onFinished(null, "Medición cancelada. Se perdió el contacto."));
            screenshot("watch-cancelled");
        }
        fixture(false, true, FIXTURE_TIME - 120000).save(context);
        fixture(true, false, FIXTURE_TIME - 60000).save(context);
        stable.save(context);
        instrumentation.runOnMainSync(() -> invoke(activity, "refreshHistory", new Class<?>[]{}));
        if (watch) {
            instrumentation.runOnMainSync(() -> {
                activity.onFinished(stable, null);
                scroll(activity).fullScroll(ScrollView.FOCUS_DOWN);
            });
        }
        screenshot(watch ? "watch-result" : "phone-detail");
        if (!watch) {
            instrumentation.runOnMainSync(() -> invoke(activity, "changeSegment", new Class<?>[]{int.class}, 10));
            screenshot("phone-segment");
            instrumentation.runOnMainSync(() -> {
                try {
                    Field raw = MainActivity.class.getDeclaredField("rawTrace");
                    raw.setAccessible(true);
                    raw.setBoolean(activity, true);
                } catch (Exception error) { throw new AssertionError(error); }
                invoke(activity, "changeSegment", new Class<?>[]{int.class}, 0);
            });
            screenshot("phone-raw");
            instrumentation.runOnMainSync(() -> scroll(activity).scrollTo(0, 900));
            screenshot("phone-analysis");
            instrumentation.runOnMainSync(() -> scroll(activity).fullScroll(ScrollView.FOCUS_DOWN));
            screenshot("phone-guidance-history");
            instrumentation.runOnMainSync(() -> {
                invoke(activity, "select", new Class<?>[]{int.class}, 1);
                scroll(activity).scrollTo(0, 0);
            });
            screenshot("phone-variable");
            instrumentation.runOnMainSync(() -> invoke(activity, "select", new Class<?>[]{int.class}, 2));
            screenshot("phone-inconclusive");
            instrumentation.runOnMainSync(() -> invoke(activity, "select", new Class<?>[]{int.class}, 0));
            instrumentation.runOnMainSync(() -> invoke(activity, "openSheet", new Class<?>[]{}));
            screenshot("phone-full-sheet");
            instrumentation.getUiAutomation().performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
            SystemClock.sleep(400);
            instrumentation.runOnMainSync(() -> {
                // Returning from the landscape sheet can recreate the portrait activity.
                Activity resumed = ActivityLifecycleMonitorRegistry.getInstance()
                        .getActivitiesInStage(Stage.RESUMED).iterator().next();
                invoke(resumed, "startExport", new Class<?>[]{});
            });
            SystemClock.sleep(1500);
            screenshot("phone-export-csv");
        }
        instrumentation.runOnMainSync(activity::finish);
    }
}
