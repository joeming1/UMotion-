package com.umotion.app.ui.routes;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umotion.app.R;

/** Places in the From / To dialog. The row under a mouse pointer is highlighted. */
final class PlaceOptionAdapter extends ArrayAdapter<String> {

    PlaceOptionAdapter(Context context, String[] labels) {
        super(context, R.layout.item_place_option, labels);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View row = super.getView(position, convertView, parent);
        row.setHovered(false);   // a reused row may still be highlighted
        // The list handles the clicks, so Android doesn't mark its rows as hovered by itself.
        row.setOnHoverListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                v.setHovered(true);
            } else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
                v.setHovered(false);
            }
            return true;
        });
        return row;
    }
}
