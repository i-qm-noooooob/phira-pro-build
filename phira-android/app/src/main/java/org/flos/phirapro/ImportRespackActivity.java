package org.flos.phirapro;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import quad_native.QuadNative;

/** Receives resource-pack archives (skins) from Android file managers and sharing apps. */
public class ImportRespackActivity extends AppCompatActivity {

    private static final String TAG = "SAPP";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Uri data = getIncomingUri(getIntent());
        if (data == null) {
            Log.w(TAG, "ImportRespackActivity started without a readable URI");
            finish();
            return;
        }
        try {
            String path = UriFiles.materialize(this, data);
            if (path == null) throw new IllegalStateException("Cannot read external resource pack: " + data);
            QuadNative.setChosenFile(path);
            QuadNative.markImportRespack();
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        } catch (Throwable e) {
            Log.e(TAG, "Failed to import resource pack from " + data, e);
        } finally {
            finish();
        }
    }

    private static Uri getIncomingUri(Intent intent) {
        if (intent == null) return null;
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {
            Object stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (stream instanceof Uri) return (Uri) stream;
        }
        return intent.getData();
    }
}
