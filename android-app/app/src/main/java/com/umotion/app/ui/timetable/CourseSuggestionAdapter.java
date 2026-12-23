package com.umotion.app.ui.timetable;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;

import com.umotion.app.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Suggestions under the course field: what the user typed, matched by {@link CourseCatalog#search}
 * Filtering runs off the main thread, as AutoCompleteTextView does.
 * Owner: Member 2.
 */
final class CourseSuggestionAdapter extends ArrayAdapter<CourseCatalog.Course> {

    private static final int MAX_SUGGESTIONS = 20;

    private final CourseCatalog catalog;
    private final Filter filter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence typed) {
            // A picked course ("WIA1003 · COMPUTER ...") being edited: search by its code.
            String text = typed == null ? null : typed.toString();
            if (text != null && text.contains(" · ")) {
                text = CourseCatalog.codeOf(text);
            }
            List<CourseCatalog.Course> found = catalog.search(text, MAX_SUGGESTIONS);
            FilterResults results = new FilterResults();
            results.values = found;
            results.count = found.size();
            return results;
        }

        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence typed, FilterResults results) {
            clear();
            if (results.values != null) {
                addAll((List<CourseCatalog.Course>) results.values);
            }
            notifyDataSetChanged();
        }

        /**
         * Picking a suggestion writes it in full, e.g. "WIC2008 · INTERNET OF THINGS".
         * Only the code is saved (CourseCatalog.codeOf).
         */
        @Override
        public CharSequence convertResultToString(Object result) {
            return result instanceof CourseCatalog.Course ? result.toString() : "";
        }
    };

    CourseSuggestionAdapter(Context context, CourseCatalog catalog) {
        // Wrapping rows: long course names are shown in full, not cut with "...".
        super(context, R.layout.item_dropdown_wrap, new ArrayList<>());
        this.catalog = catalog;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return filter;
    }
}
