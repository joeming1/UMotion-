package com.umotion.app.ui.timetable;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * Loads assets/catalogue.tsv once, off the main thread, and keeps it for the rest of the app's life
 * (about 0.5 MB of text, so the class form opens instantly the second time). Owner: Member 2.
 */
public final class CourseCatalogStore {

    private static final String TAG = "CourseCatalogStore";
    private static final String FILE = "catalogue.tsv";

    private static final MutableLiveData<CourseCatalog> CATALOG = new MutableLiveData<>();
    private static boolean started;

    private CourseCatalogStore() { }

    /**
     * The catalogue, once it is read. If the file is missing or broken it holds an empty catalogue,
     * and the form works by hand as before. Call from the main thread.
     */
    public static LiveData<CourseCatalog> get(Context context) {
        if (!started) {
            started = true;
            Context app = context.getApplicationContext();
            new Thread(() -> CATALOG.postValue(read(app)), "course-catalog").start();
        }
        return CATALOG;
    }

    private static CourseCatalog read(Context app) {
        try (Reader reader = new InputStreamReader(app.getAssets().open(FILE), StandardCharsets.UTF_8)) {
            return CourseCatalog.parse(reader);
        } catch (Exception e) {
            Log.w(TAG, "Could not read " + FILE + "; the class form works without it.", e);
            return CourseCatalog.empty();
        }
    }
}
