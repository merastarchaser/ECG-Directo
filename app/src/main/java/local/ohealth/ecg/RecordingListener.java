package local.ohealth.ecg;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.util.Log;
import com.google.android.gms.wearable.DataClient;
import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.DataItem;
import com.google.android.gms.wearable.Wearable;
import com.google.android.gms.wearable.WearableListenerService;
import java.io.IOException;
import java.util.Arrays;

public final class RecordingListener extends WearableListenerService {
    static final String UPDATED = "local.ecgdirecto.RECORDINGS_UPDATED";

    @Override public void onDataChanged(DataEventBuffer events) {
        if (getPackageManager().hasSystemFeature(PackageManager.FEATURE_WATCH)) return;
        for (DataEvent event : events) {
            if (event.getType() == DataEvent.TYPE_CHANGED) importItem(this, event.getDataItem());
        }
    }

    static void catchUp(Context context) {
        Context app = context.getApplicationContext();
        Wearable.getDataClient(app).getDataItems(Uri.parse("wear://*" + PublishRecording.PREFIX), DataClient.FILTER_PREFIX)
                .addOnSuccessListener(items -> {
                    try {
                        for (DataItem item : items) importItem(app, item);
                    } finally {
                        items.release();
                    }
                });
    }

    private static synchronized void importItem(Context context, DataItem item) {
        Uri uri = item.getUri();
        String path = uri.getPath();
        byte[] bytes = item.getData();
        if (path == null || !path.startsWith(PublishRecording.PREFIX) || bytes == null) return;
        try {
            Recording received = Recording.decode(bytes);
            if (!path.equals(PublishRecording.PREFIX + received.startedAt)) return;
            var file = Recording.file(context, received.startedAt);
            if (file.exists()) {
                try {
                    if (!Arrays.equals(Recording.load(file).samples, received.samples)) {
                        Log.w("ECGDirecto", "Conflicting ECG sync item");
                        return;
                    }
                } catch (IOException unreadable) {
                    received.save(context);
                }
            } else {
                received.save(context);
            }
            Wearable.getDataClient(context).deleteDataItems(uri);
            context.sendBroadcast(new Intent(UPDATED).setPackage(context.getPackageName()));
            Log.i("ECGDirecto", "ECG sincronizado y guardado");
        } catch (IOException error) {
            Log.w("ECGDirecto", "Could not store received ECG", error);
        }
    }
}
