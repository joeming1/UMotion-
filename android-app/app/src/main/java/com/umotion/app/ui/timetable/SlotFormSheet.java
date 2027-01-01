package com.umotion.app.ui.timetable;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.databinding.SheetSlotFormBinding;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * FR-04 form to add, edit or delete a class. Owner: Member 2.
 * Show it with TimetableFragment's getChildFragmentManager(): it shares that screen's ViewModel,
 * so the list reloads by itself after a save or delete.
 */
public class SlotFormSheet extends BottomSheetDialogFragment {

    private static final String ARG_ID = "id";
    private static final String ARG_COURSE = "course";
    private static final String ARG_DAY = "day";
    private static final String ARG_START = "start";
    private static final String ARG_END = "end";
    private static final String ARG_PLACE = "place";

    private static final String TAG_START_PICKER = "startPicker";
    private static final String TAG_END_PICKER = "endPicker";

    private SheetSlotFormBinding binding;
    private TimetableViewModel viewModel;
    /** Null until it is read; then never null (maybe empty). */
    @Nullable private CourseCatalog catalog;
    /** Empty until the campus places are loaded: the place box then holds the saved id. */
    private CampusPlaces places = CampusPlaces.EMPTY;
    /** The course whose classes the "Class" list shows, or null if the list is hidden. */
    @Nullable private CourseCatalog.Course shownCourse;

    /** slot == null opens an empty form (add); otherwise the form is filled in (edit). */
    public static SlotFormSheet newInstance(@Nullable TimetableSlot slot) {
        Bundle args = new Bundle();
        if (slot != null) {
            args.putString(ARG_ID, slot.id);
            args.putString(ARG_COURSE, slot.courseCode);
            args.putInt(ARG_DAY, slot.dayOfWeek);
            args.putString(ARG_START, slot.startTime);
            args.putString(ARG_END, slot.endTime);
            args.putString(ARG_PLACE, slot.placeId);
        }
        SlotFormSheet sheet = new SlotFormSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetSlotFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireParentFragment()).get(TimetableViewModel.class);

        Bundle args = requireArguments();
        String slotId = args.getString(ARG_ID);
        boolean editing = slotId != null;
        binding.textFormTitle.setText(editing ? R.string.timetable_edit : R.string.timetable_add);
        binding.buttonDelete.setVisibility(editing ? View.VISIBLE : View.GONE);

        // Only the first time: after a rotation Android restores what the user typed.
        if (savedInstanceState == null) {
            fillIn(args);
            viewModel.clearSaveResult();
        }

        setUpTimeField(binding.etStart, R.string.hint_start_time, TAG_START_PICKER);
        setUpTimeField(binding.etEnd, R.string.hint_end_time, TAG_END_PICKER);
        setUpCatalog();
        // Delivered after a rotation has restored the fields, so restoring doesn't filter the list.
        viewModel.getPlaces().observe(getViewLifecycleOwner(), this::showPlaces);
        viewModel.loadPlaces();   // tries again if they couldn't be loaded before
        binding.buttonRetryPlaces.setOnClickListener(v -> viewModel.loadPlaces());
        binding.buttonSave.setOnClickListener(v -> save(readForm(slotId)));
        binding.buttonDelete.setOnClickListener(v -> confirmDelete(slotId));
        viewModel.getSaveResult().observe(getViewLifecycleOwner(), this::showSaveResult);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Set here, not in onViewCreated: restoring the text after a rotation would filter the lists.
        binding.dropdownDay.setSimpleItems(dayNames());
        showPlaceList();   // "Online" can be picked even if the places can't be loaded
    }

    /** Fills the place list, and shows the chosen place's name instead of its id. */
    private void showPlaces(Resource<CampusPlaces> result) {
        binding.layoutPlace.setHelperText(result.status == Resource.Status.LOADING
                ? getString(R.string.timetable_places_loading) : null);
        binding.layoutPlace.setError(result.status == Resource.Status.ERROR
                ? getString(R.string.timetable_places_error) : null);
        binding.buttonRetryPlaces.setVisibility(result.status == Resource.Status.ERROR
                ? View.VISIBLE : View.GONE);
        if (result.data == null) {
            return;
        }
        binding.textError.setVisibility(View.GONE);   // it may say that the places aren't loaded
        places = result.data;
        showPlaceList();
        binding.dropdownPlace.setText(placeText(pickedPlaceId()), false);
    }

    /** "Online" first, then the campus places. */
    private void showPlaceList() {
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.timetable_place_online));
        names.addAll(Arrays.asList(places.names()));
        binding.dropdownPlace.setAdapter(
                new WrapListAdapter(requireContext(), names.toArray(new String[0])));
    }

    /** What the place box shows for a saved place id. */
    @Nullable
    private String placeText(@Nullable String placeId) {
        return TimetableSlot.ONLINE_PLACE_ID.equals(placeId)
                ? getString(R.string.timetable_place_online) : places.nameOf(placeId);
    }

    /** The reverse of {@link #placeText}, for what the place box shows now. */
    @Nullable
    private String pickedPlaceId() {
        String text = textOf(binding.dropdownPlace);
        return getString(R.string.timetable_place_online).equals(text)
                ? TimetableSlot.ONLINE_PLACE_ID : places.idOf(text);
    }

    private void fillIn(Bundle args) {
        binding.etCourse.setText(args.getString(ARG_COURSE));
        binding.dropdownDay.setText(TimetableAdapter.dayName(args.getInt(ARG_DAY)), false);
        binding.etStart.setText(args.getString(ARG_START));
        binding.etEnd.setText(args.getString(ARG_END));
        binding.dropdownPlace.setText(placeText(args.getString(ARG_PLACE)), false);
    }

    /** What the user entered. The repository checks it (validateSlot) before saving. */
    private TimetableSlot readForm(@Nullable String slotId) {
        TimetableSlot slot = new TimetableSlot();
        slot.id = slotId;
        // The box may show "WIA1003 · COMPUTER SYSTEM ARCHITECTURE": only the code is saved.
        slot.courseCode = CourseCatalog.codeOf(textOf(binding.etCourse));
        slot.dayOfWeek = Arrays.asList(dayNames()).indexOf(textOf(binding.dropdownDay)) + 1; // 0 = none
        slot.startTime = textOf(binding.etStart);
        slot.endTime = textOf(binding.etEnd);
        slot.placeId = pickedPlaceId();
        return slot;
    }

    /** Saves the class, but asks first if it overlaps another one. */
    private void save(TimetableSlot slot) {
        // Form mistakes come first: saveSlot() reports those.
        boolean valid = TimetableRepository.validateSlot(slot) == null;
        // Without a known id (e.g. the places aren't loaded yet) the box's text would be saved as
        // the place id, and walking times and Plan trip would not work for this class.
        if (valid && !TimetableSlot.isOnline(slot) && !places.hasId(slot.placeId)) {
            showUnknownPlace();
            return;
        }
        Resource<List<TimetableSlot>> loaded = viewModel.getSlots().getValue();
        TimetableSlot clash = null;
        if (loaded != null && valid) {
            clash = TimetableRepository.findClash(loaded.data, slot);
        }
        if (clash == null) {
            viewModel.saveSlot(slot);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.timetable_clash_title)
                .setMessage(getString(R.string.timetable_clash_message,
                        clash.courseCode, clash.startTime, clash.endTime))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save_anyway, (dialog, which) -> viewModel.saveSlot(slot))
                .show();
    }

    /** Says why the class can't be saved: the places aren't loaded, or this isn't one of them. */
    private void showUnknownPlace() {
        binding.textError.setText(places.isEmpty()
                ? R.string.timetable_place_not_loaded : R.string.timetable_place_unknown);
        binding.textError.setVisibility(View.VISIBLE);
    }

    private void confirmDelete(String slotId) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.timetable_delete_title)
                .setMessage(R.string.timetable_delete_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> viewModel.deleteSlot(slotId))
                .show();
    }

    private void showSaveResult(@Nullable Resource<Void> result) {
        boolean busy = result != null && result.status == Resource.Status.LOADING;
        binding.buttonSave.setEnabled(!busy);
        binding.buttonDelete.setEnabled(!busy);

        boolean failed = result != null && result.status == Resource.Status.ERROR;
        binding.textError.setVisibility(failed ? View.VISIBLE : View.GONE);
        binding.textError.setText(failed ? result.message : null);

        if (result != null && result.status == Resource.Status.SUCCESS) {
            viewModel.clearSaveResult();
            dismiss();
        }
    }

    // ---- UM course catalogue: pick a course, then one of its classes, to fill in the form ----

    /**
     * Suggests courses in the course field and, for a course in the catalogue, shows its classes.
     * Until the catalogue is read (or if it can't be), the form works by hand as before.
     */
    private void setUpCatalog() {
        // inputType="none" makes the box one line; let a long class wrap onto a second line instead.
        binding.dropdownSession.setSingleLine(false);
        binding.dropdownSession.setMaxLines(3);
        // A picked course is shown in full ("WIA1003 · COMPUTER SYSTEM ARCHITECTURE"), so let it wrap
        // too. The keyboard's Enter still moves to the next box (no new lines can be typed).
        binding.etCourse.setHorizontallyScrolling(false);
        binding.etCourse.setMaxLines(3);
        keepListAsWideAsBox(binding.etCourse);
        keepListAsWideAsBox(binding.dropdownSession);
        keepListAsWideAsBox(binding.dropdownDay);
        keepListAsWideAsBox(binding.dropdownPlace);

        binding.etCourse.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                showSessionsOf(catalog == null ? null : catalog.find(s.toString()));
            }
        });
        // A course picked from the suggestions: nothing more to type, so close the keyboard,
        // and open its list of classes straight away.
        binding.etCourse.setOnItemClickListener((parent, v, position, id) -> {
            InputMethodManager keyboard = requireContext().getSystemService(InputMethodManager.class);
            if (keyboard != null) {
                keyboard.hideSoftInputFromWindow(binding.etCourse.getWindowToken(), 0);
            }
            if (binding.layoutSession.getVisibility() == View.VISIBLE) {
                binding.dropdownSession.requestFocus();
                binding.dropdownSession.post(() -> {
                    if (binding != null) {
                        binding.dropdownSession.showDropDown();
                    }
                });
            }
        });
        binding.dropdownSession.setOnItemClickListener((parent, v, position, id) -> {
            if (shownCourse != null && position < shownCourse.sessions.size()) {
                applySession(shownCourse, shownCourse.sessions.get(position));
            }
        });

        // Delivered after a rotation has restored the fields, so restoring doesn't open the list.
        CourseCatalogStore.get(requireContext()).observe(getViewLifecycleOwner(), loaded -> {
            catalog = loaded;
            if (loaded.size() > 0) {
                binding.layoutCourse.setHint(R.string.hint_course_code_catalogue);
                binding.etCourse.setAdapter(new CourseSuggestionAdapter(requireContext(), loaded));
            }
            CourseCatalog.Course course = loaded.find(textOf(binding.etCourse));
            if (course != null && textOf(binding.etCourse).equalsIgnoreCase(course.code)) {
                // Editing a saved class: show its name too, like a picked suggestion.
                binding.etCourse.setText(course.toString(), false);
            }
            showSessionsOf(course);
        });
    }

    /** Shows the "Class" list for this course, or hides it (null = not in the catalogue). */
    private void showSessionsOf(@Nullable CourseCatalog.Course course) {
        if (course == shownCourse) {
            return;   // same course: keep what the user picked
        }
        shownCourse = course;
        binding.dropdownSession.setText(null, false);
        binding.layoutSession.setHelperText(null);
        if (course == null || course.sessions.isEmpty()) {
            binding.layoutSession.setVisibility(View.GONE);
            return;
        }
        String[] labels = new String[course.sessions.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = sessionLabel(course.sessions.get(i));
        }
        binding.dropdownSession.setAdapter(new WrapListAdapter(requireContext(), labels));
        binding.layoutSession.setVisibility(View.VISIBLE);
    }

    /** Fills in day, times and (if it can tell) the place from a class in the catalogue. */
    private void applySession(CourseCatalog.Course course, CourseCatalog.Session session) {
        binding.dropdownDay.setText(TimetableAdapter.dayName(session.dayOfWeek), false);
        binding.etStart.setText(session.startTime);
        binding.etEnd.setText(session.endTime);

        String placeId = session.isOnline() ? null : places.idForFaculty(course.faculty);
        if (placeId != null) {
            binding.dropdownPlace.setText(places.nameOf(placeId), false);
            binding.layoutSession.setHelperText(getString(R.string.catalogue_room, session.room));
        } else if (session.isOnline()) {
            binding.dropdownPlace.setText(placeText(TimetableSlot.ONLINE_PLACE_ID), false);
            binding.layoutSession.setHelperText(getString(R.string.catalogue_online));
        } else {
            if (TimetableSlot.ONLINE_PLACE_ID.equals(pickedPlaceId())) {
                binding.dropdownPlace.setText(null, false);   // left from an online class picked before
            }
            binding.layoutSession.setHelperText(getString(R.string.catalogue_room_pick_place, session.room));
        }
        binding.textError.setVisibility(View.GONE);
    }

    /** e.g. "Tutorial · group 2 · Monday 08:00 – 09:00 · MM3". */
    private String sessionLabel(CourseCatalog.Session session) {
        String what = getString(sessionTypeName(session.type));
        if (!session.groups.isEmpty()) {
            int count = session.groups.split(",").length;
            if (count == 1) {
                what = getString(R.string.catalogue_session_group, what, session.groups);
            } else if (count <= 3) {
                what = getString(R.string.catalogue_session_groups, what, session.groups.replace(",", ", "));
            }
            // More groups (usually a lecture everyone attends): leave them out, it's just noise.
        }
        return getString(R.string.catalogue_session, what, TimetableAdapter.dayName(session.dayOfWeek),
                session.startTime, session.endTime, session.room);
    }

    private static int sessionTypeName(String type) {
        switch (type) {
            case "LEC": return R.string.catalogue_type_lec;
            case "TUT": return R.string.catalogue_type_tut;
            case "LAB": return R.string.catalogue_type_lab;
            case "PRA": return R.string.catalogue_type_pra;
            case "SEM": return R.string.catalogue_type_sem;
            case "ONL": return R.string.catalogue_type_onl;
            default:    return R.string.catalogue_type_project;
        }
    }

    // ---- helpers ----

    /**
     * Otherwise the list is as wide as its longest line, and long lines run off the screen.
     * With a fixed width, long lines wrap instead (rows use item_dropdown_wrap).
     */
    private static void keepListAsWideAsBox(AutoCompleteTextView field) {
        field.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                field.setDropDownWidth(right - left);
            }
        });
    }

    /** Monday to Sunday, so position 0 is day 1. */
    private static String[] dayNames() {
        String[] names = new String[7];
        for (int i = 0; i < 7; i++) {
            names[i] = TimetableAdapter.dayName(i + 1);
        }
        return names;
    }

    private static String textOf(TextView field) {
        return field.getText().toString().trim();
    }

    /** Tapping the field opens a clock; the chosen time is written into it as "HH:mm". */
    private void setUpTimeField(TextView field, int titleRes, String tag) {
        field.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(tag) != null) {
                return;   // already open (double tap )
            }
            int[] time = hourAndMinute(textOf(field));
            MaterialTimePicker picker = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(time[0])
                    .setMinute(time[1])
                    .setTitleText(titleRes)
                    .build();
            writeTimeInto(picker, field);
            picker.show(getChildFragmentManager(), tag);
        });

        // If the phone was rotated while the clock was open, connect it to the new field.
        Fragment open = getChildFragmentManager().findFragmentByTag(tag);
        if (open instanceof MaterialTimePicker) {
            writeTimeInto((MaterialTimePicker) open, field);
        }
    }

    private static void writeTimeInto(MaterialTimePicker picker, TextView field) {
        picker.addOnPositiveButtonClickListener(v -> field.setText(
                String.format(Locale.ROOT, "%02d:%02d", picker.getHour(), picker.getMinute())));
    }

    /** Where the clock starts: the field's current time, or 09:00 if it is empty. */
    private static int[] hourAndMinute(String text) {
        if (text.matches("\\d{1,2}:\\d{2}")) {
            String[] parts = text.split(":");
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        }
        return new int[]{9, 0};
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
