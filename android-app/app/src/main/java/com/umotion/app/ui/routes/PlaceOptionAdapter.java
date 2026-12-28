package com.umotion.app.ui.routes;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umotion.app.data.model.Place;
import com.umotion.app.databinding.ItemPlaceOptionBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Suggestions under the From and To boxes: every place, or the ones matching what the user typed
 * ({@link RoutesViewModel#filterPlaces}).
 */
final class PlaceOptionAdapter extends ArrayAdapter<Place> {

    /** Replaced, never changed: the filter reads it off the main thread. */
    private volatile List<Place> allPlaces = Collections.emptyList();

    private final Filter filter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence typed) {
            List<Place> found = RoutesViewModel.filterPlaces(
                    allPlaces, typed == null ? null : typed.toString());
            FilterResults results = new FilterResults();
            results.values = found;
            results.count = found.size();
            return results;
        }

        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence typed, FilterResults results) {
            show(results.values == null ? Collections.emptyList() : (List<Place>) results.values);
        }

        /** What picking a suggestion writes in the box. */
        @Override
        public CharSequence convertResultToString(Object result) {
            return result instanceof Place ? RoutesViewModel.displayName((Place) result) : "";
        }
    };

    PlaceOptionAdapter(Context context) {
        super(context, 0, new ArrayList<>());
    }

    void setPlaces(List<Place> places) {
        allPlaces = new ArrayList<>(places);
        showAll();
    }

    /** Undoes the filtering, so opening the list after a choice offers every place again. */
    void showAll() {
        show(allPlaces);
    }

    private void show(List<Place> places) {
        setNotifyOnChange(false);
        clear();
        addAll(places);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return filter;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ItemPlaceOptionBinding row = convertView == null
                ? ItemPlaceOptionBinding.inflate(LayoutInflater.from(getContext()), parent, false)
                : ItemPlaceOptionBinding.bind(convertView);
        Place place = getItem(position);
        boolean hasAliases = place != null && place.aliases != null && !place.aliases.isEmpty();
        row.tvPlaceName.setText(RoutesViewModel.displayName(place));
        row.tvPlaceAliases.setVisibility(hasAliases ? View.VISIBLE : View.GONE);
        row.tvPlaceAliases.setText(hasAliases ? TextUtils.join(", ", place.aliases) : null);
        return row.getRoot();
    }
}
