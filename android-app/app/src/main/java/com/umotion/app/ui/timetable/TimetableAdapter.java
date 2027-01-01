package com.umotion.app.ui.timetable;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.umotion.app.R;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.databinding.ItemTimetableDayBinding;
import com.umotion.app.databinding.ItemTimetableNextBinding;
import com.umotion.app.databinding.ItemTimetableSlotBinding;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Timetable screen: the next class, today's classes, then the weekly list. Owner: Member 2. */
public class TimetableAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /** Called when the user taps a slot (add/edit form) or "Plan trip" on the next class. */
    public interface OnSlotClickListener {
        void onSlotClick(TimetableSlot slot);
    }

    private final List<TimetableRow> rows = new ArrayList<>();
    /** For course names under the codes. Null until it is read: the cards show codes only. */
    @Nullable private CourseCatalog catalog;
    /** For place names. Null while they load: the cards leave the place blank. */
    @Nullable private CampusPlaces places;
    @Nullable private final OnSlotClickListener listener;
    private final OnSlotClickListener planTripListener;

    public TimetableAdapter(@Nullable OnSlotClickListener listener,
                            OnSlotClickListener planTripListener) {
        this.listener = listener;
        this.planTripListener = planTripListener;
    }

    /** Replaces the list. Get the rows from {@link TimetableRow#buildScreen}. */
    public void submitRows(List<TimetableRow> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();   // the list is small (a week of lectures), so a full refresh is fine
    }

    /** Shows course names on the cards, e.g. "Introduction to Data Science" under "WIA1007". */
    public void setCatalog(@Nullable CourseCatalog catalog) {
        this.catalog = catalog;
        notifyDataSetChanged();
    }

    /** Shows place names on the cards. With CampusPlaces.EMPTY they show the saved place id. */
    void setPlaces(@Nullable CampusPlaces places) {
        this.places = places;
        notifyDataSetChanged();
    }

    @Nullable
    private String placeName(Context context, TimetableSlot slot) {
        if (TimetableSlot.isOnline(slot)) {
            return context.getString(R.string.timetable_place_online);
        }
        return places == null ? null : places.nameOf(slot.placeId);
    }

    /** The course name for a saved code, or hides the line if the code isn't in the catalogue. */
    private void showCourseName(TextView view, @Nullable String courseCode) {
        CourseCatalog.Course course = catalog == null ? null : catalog.find(courseCode);
        view.setText(course == null ? null : course.displayName());
        view.setVisibility(course == null ? View.GONE : View.VISIBLE);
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
        if (viewType == TimetableRow.TYPE_NEXT) {
            return new NextHolder(ItemTimetableNextBinding.inflate(inflater, parent, false));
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
        } else if (holder instanceof NextHolder && row.slot != null) {
            ((NextHolder) holder).bind(row.slot);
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

    /** FR-06 next class card. */
    class NextHolder extends RecyclerView.ViewHolder {
        private final ItemTimetableNextBinding binding;

        NextHolder(ItemTimetableNextBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(TimetableSlot slot) {
            Context context = binding.getRoot().getContext();
            String startsIn = startsIn(context, slot.startTime);
            binding.textNextLabel.setText(startsIn == null
                    ? context.getString(R.string.timetable_next_class)
                    : context.getString(R.string.timetable_next_class_soon, startsIn));
            binding.textNextCourse.setText(slot.courseCode);
            showCourseName(binding.textNextCourseName, slot.courseCode);
            binding.textNextTime.setText(context.getString(
                    R.string.timetable_time_range, slot.startTime, slot.endTime));
            binding.textNextPlace.setText(placeName(context, slot));
            binding.buttonPlanTrip.setVisibility(TimetableSlot.isOnline(slot) ? View.GONE : View.VISIBLE);
            binding.buttonPlanTrip.setOnClickListener(v -> planTripListener.onSlotClick(slot));
        }
    }

    /** "Starts in 45 min", in campus time. Same wording as Home. Null if it can't be worked out. */
    @Nullable
    private static String startsIn(Context context, @Nullable String startTime) {
        String start = TimetableRepository.normalizeTime(startTime);
        if (start == null) {
            return null;
        }
        LocalTime now = LocalTime.now(TimetableRepository.CAMPUS_ZONE).truncatedTo(ChronoUnit.MINUTES);
        int minutes = (int) ChronoUnit.MINUTES.between(now, LocalTime.parse(start));
        if (minutes < 0) {
            return null;
        }
        return minutes < 60 ? context.getString(R.string.home_starts_in_min, minutes)
                : context.getString(R.string.home_starts_in_hours, minutes / 60, minutes % 60);
    }

    class SlotHolder extends RecyclerView.ViewHolder {
        private final ItemTimetableSlotBinding binding;

        SlotHolder(ItemTimetableSlotBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(TimetableSlot slot) {
            binding.textCourse.setText(slot.courseCode);
            showCourseName(binding.textCourseName, slot.courseCode);
            binding.textTime.setText(binding.getRoot().getContext().getString(
                    R.string.timetable_time_range, slot.startTime, slot.endTime));
            binding.textPlace.setText(placeName(binding.getRoot().getContext(), slot));

            binding.getRoot().setOnClickListener(listener == null ? null
                    : v -> listener.onSlotClick(slot));
            binding.getRoot().setClickable(listener != null);
        }
    }
}
