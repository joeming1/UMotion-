package com.umotion.app.ui.timetable;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;

import com.umotion.app.R;

import java.util.Arrays;

/**
 * Fixed list for a dropdown box (inputType="none"): every row is shown in full, wrapping onto more
 * lines (item_dropdown_wrap), and the list is never filtered by the box's text. Owner: Member 2.
 */
final class WrapListAdapter extends ArrayAdapter<String> {

    private final String[] items;

    WrapListAdapter(Context context, String[] items) {
        super(context, R.layout.item_dropdown_wrap, Arrays.asList(items));
        this.items = items.clone();
    }

    /** Always every item: picking one (or restoring the box after a rotation) must not shrink the list. */
    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = items;
                results.count = items.length;
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }
        };
    }
}
