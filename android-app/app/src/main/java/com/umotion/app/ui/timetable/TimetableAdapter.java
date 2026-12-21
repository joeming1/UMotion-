package com.umotion.app.ui.timetable;

import android.view.LayoutInflater;
import android.view.ViewGroup;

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

/** Weekly timetable list: day headings and slot cards. Owner: Member 2. */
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

    /** Replaces the list. Slots must already be sorted by week (the repository does this). */
    public void submitSlots(@Nullable List<TimetableSlot> sortedSlots) {
        rows.clear();
        rows.addAll(TimetableRow.build(sortedSlots));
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
        return new SlotHolder(ItemTimetableSlotBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        TimetableRow row = rows.get(position);
        if (holder instanceof DayHolder) {
            ((DayHolder) holder).bind(row.dayOfWeek);
        } else if (holder instanceof SlotHolder && row.slot != null) {
            ((SlotHolder) holder).bind(row.slot);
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
