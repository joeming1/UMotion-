package com.umotion.app.ui.timetable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.umotion.app.R;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.databinding.ItemTimetableDayBinding;
import com.umotion.app.databinding.ItemTimetableSlotBinding;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Timetable screen: today's classes, then the weekly list. Owner: Member 2. */
public class TimetableAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /** Called when the user taps a slot (used by the add/edit form). */
    public interface OnSlotClickListener {
        void onSlotClick(TimetableSlot slot);
    }

    private final List<TimetableRow> rows = new ArrayList<>();
    @Nullable private final OnSlotClickListener listener;

    public TimetableAdapter(@Nullable OnSlotClickListener listener) {
        this.listener = listener;
    }

    /** Replaces the list. Get the rows from {@link TimetableRow#buildScreen}. */
    public void submitRows(List<TimetableRow> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();   // the list is small (a week of lectures), so a full refresh is fine
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TimetableRow.TYPE_DAY) {
            return new DayHolder(ItemTimetableDayBinding.inflate(inflater, parent, false));
        }
        if (viewType == TimetableRow.TYPE_TODAY || viewType == TimetableRow.TYPE_WEEK) {
            return new TextHolder(inflater.inflate(R.layout.item_timetable_section, parent, false));
        }
        if (viewType == TimetableRow.TYPE_WALK || viewType == TimetableRow.TYPE_TODAY_NONE) {
            return new TextHolder(inflater.inflate(R.layout.item_timetable_note, parent, false));
        }
        return new SlotHolder(ItemTimetableSlotBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        TimetableRow row = rows.get(position);
        if (holder instanceof DayHolder) {
            ((DayHolder) holder).bind(row.dayOfWeek);
        } else if (holder instanceof SlotHolder && row.slot != null) {
            ((SlotHolder) holder).bind(row.slot);
        } else if (holder instanceof TextHolder) {
            ((TextHolder) holder).bind(row);
        }
    }

    /** "Monday", "Isnin", ... in the phone's language. */
    static String dayName(int dayOfWeek) {
        if (dayOfWeek < 1 || dayOfWeek > 7) {
            return "";
        }
        return DayOfWeek.of(dayOfWeek).getDisplayName(TextStyle.FULL, Locale.getDefault());
    }

    static class DayHolder extends RecyclerView.ViewHolder {
        private final ItemTimetableDayBinding binding;

        DayHolder(ItemTimetableDayBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(int dayOfWeek) {
            binding.textDay.setText(dayName(dayOfWeek));
        }
    }

    /** Section headings and the small notes under Today: one line of text each. */
    static class TextHolder extends RecyclerView.ViewHolder {
        private final TextView text;

        TextHolder(View view) {
            super(view);
            text = (TextView) view;
        }

        void bind(TimetableRow row) {
            switch (row.type) {
                case TimetableRow.TYPE_TODAY:
                    text.setText(text.getContext().getString(
                            R.string.timetable_today, dayName(row.dayOfWeek)));
                    break;
                case TimetableRow.TYPE_WEEK:
                    text.setText(R.string.timetable_every_week);
                    break;
                case TimetableRow.TYPE_TODAY_NONE:
                    text.setText(R.string.timetable_today_none);
                    break;
                case TimetableRow.TYPE_WALK:
                    text.setText(row.walkMinutes == 0
                            ? text.getContext().getString(R.string.timetable_walk_same_place)
                            : text.getContext().getString(R.string.timetable_walk_minutes, row.walkMinutes));
                    break;
            }
            if (row.type == TimetableRow.TYPE_WALK || row.type == TimetableRow.TYPE_TODAY_NONE) {
                int icon = row.type == TimetableRow.TYPE_WALK ? R.drawable.ic_routes : 0;
                text.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
            }
        }
    }

    class SlotHolder extends RecyclerView.ViewHolder {
        private final ItemTimetableSlotBinding binding;

        SlotHolder(ItemTimetableSlotBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(TimetableSlot slot) {
            binding.textCourse.setText(slot.courseCode);
            binding.textTime.setText(binding.getRoot().getContext().getString(
                    R.string.timetable_time_range, slot.startTime, slot.endTime));
            // TODO (Member 2): use PlaceRepository.getPlaces() once Member 3 has built it.
            binding.textPlace.setText(TempPlaces.nameOf(slot.placeId));

            binding.getRoot().setOnClickListener(listener == null ? null
                    : v -> listener.onSlotClick(slot));
            binding.getRoot().setClickable(listener != null);
        }
    }
}
