package com.umotion.app.ui.timetable;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
        binding.buttonSave.setOnClickListener(v -> save(readForm(slotId)));
        binding.buttonDelete.setOnClickListener(v -> confirmDelete(slotId));
        viewModel.getSaveResult().observe(getViewLifecycleOwner(), this::showSaveResult);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Set here, not in onViewCreated: restoring the text after a rotation would filter the lists.
        binding.dropdownDay.setSimpleItems(dayNames());
        binding.dropdownPlace.setSimpleItems(TempPlaces.names());
    }

    private void fillIn(Bundle args) {
        binding.etCourse.setText(args.getString(ARG_COURSE));
        binding.dropdownDay.setText(TimetableAdapter.dayName(args.getInt(ARG_DAY)), false);
        binding.etStart.setText(args.getString(ARG_START));
        binding.etEnd.setText(args.getString(ARG_END));
        binding.dropdownPlace.setText(TempPlaces.nameOf(args.getString(ARG_PLACE)), false);
    }

    /** What the user entered. The repository checks it (validateSlot) before saving. */
    private TimetableSlot readForm(@Nullable String slotId) {
        TimetableSlot slot = new TimetableSlot();
        slot.id = slotId;
        slot.courseCode = textOf(binding.etCourse);
        slot.dayOfWeek = Arrays.asList(dayNames()).indexOf(textOf(binding.dropdownDay)) + 1; // 0 = none
        slot.startTime = textOf(binding.etStart);
        slot.endTime = textOf(binding.etEnd);
        slot.placeId = TempPlaces.idOf(textOf(binding.dropdownPlace));
        return slot;
    }

    /** Saves the class, but asks first if it overlaps another one. */
    private void save(TimetableSlot slot) {
        Resource<List<TimetableSlot>> loaded = viewModel.getSlots().getValue();
        TimetableSlot clash = null;
        // Form mistakes come first: saveSlot() reports those.
        if (loaded != null && TimetableRepository.validateSlot(slot) == null) {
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

    // ---- helpers ----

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
                return;   // already open (double tap)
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
