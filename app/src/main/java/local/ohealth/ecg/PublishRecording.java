package local.ohealth.ecg;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.wearable.PutDataRequest;
import com.google.android.gms.wearable.Wearable;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class PublishRecording extends Worker {
    static final String PREFIX = "/ecg-directo/v2/recordings/";
    private static final String STARTED_AT = "startedAt";

    public PublishRecording(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    static void queue(Context context, long startedAt) {
        String id = Long.toString(startedAt);
        if (published(context).getBoolean(id, false)) return;
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(PublishRecording.class)
                .setInputData(new Data.Builder().putLong(STARTED_AT, startedAt).build())
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork("ecg-publish-" + id, ExistingWorkPolicy.KEEP, request);
    }

    static void queueHistory(Context context) {
        for (File file : Recording.files(context)) {
            try {
                queue(context, Long.parseLong(file.getName().replace(".ecg", "")));
            } catch (NumberFormatException ignored) {
                // Ignore unrecognized files in the recording directory.
            }
        }
    }

    private static SharedPreferences published(Context context) {
        return context.getSharedPreferences("ecg-published", Context.MODE_PRIVATE);
    }

    @Override @NonNull public Result doWork() {
        Context context = getApplicationContext();
        long startedAt = getInputData().getLong(STARTED_AT, 0);
        String id = Long.toString(startedAt);
        if (published(context).getBoolean(id, false)) return Result.success();
        Recording recording;
        try {
            recording = Recording.load(Recording.file(context, startedAt));
        } catch (IOException error) {
            Log.w("ECGDirecto", "Could not read recording for sync", error);
            return Result.failure();
        }
        try {
            Tasks.await(Wearable.getDataClient(context).putDataItem(
                    PutDataRequest.create(PREFIX + id).setData(recording.encode()).setUrgent()),
                    30, TimeUnit.SECONDS);
            return published(context).edit().putBoolean(id, true).commit()
                    ? Result.success() : Result.retry();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return Result.retry();
        } catch (Exception error) {
            Log.w("ECGDirecto", "Will retry ECG sync", error);
            return Result.retry();
        }
    }
}
