package com.umotion.app.ui.timetable;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.databinding.FragmentTimetableBinding;

import java.time.LocalDate;
import java.util.List;

/**
 * FR-04 to FR-06 timetable, today's schedule, plan trip to next class. Owner: Member 2.
 * Done: the weekly list and the add/edit/delete form (FR-04, see SlotFormSheet),
 * today's schedule with walking times (FR-05).
 * TODO (Member 2): next-class card, "Plan trip" button.
 */
public class TimetableFragment extends Fragment {

    private static final String TAG_FORM = "slotForm";

    private FragmentTimetableBinding binding;
    private TimetableViewModel viewModel;
    private TimetableAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTimetableBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TimetableViewModel.class);

        adapter = new TimetableAdapter(this::openForm);   // tap a class to edit it
        binding.listSlots.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.listSlots.setAdapter(adapter);

        binding.fabAdd.setOnClickListener(v -> openForm(null));
        binding.buttonRetry.setOnClickListener(v -> viewModel.loadAll());
        viewModel.getSlots().observe(getViewLifecycleOwner(), this::showSlots);
        viewModel.getTodaySchedule().observe(getViewLifecycleOwner(), today -> showRows());
        viewModel.getWalkMinutes().observe(getViewLifecycleOwner(), walks -> showRows());

        // Load once. After a rotation the ViewModel still has the data, so don't reload.
        if (viewModel.getSlots().getValue() == null) {
            viewModel.loadAll();
        }
    }

    /** Opens the class form: empty for null, otherwise filled in for editing. */
    private void openForm(@Nullable TimetableSlot slot) {
        if (getChildFragmentManager().findFragmentByTag(TAG_FORM) == null) {   // ignore double taps
            SlotFormSheet.newInstance(slot).show(getChildFragmentManager(), TAG_FORM);
        }
    }

    private void showSlots(@Nullable Resource<List<TimetableSlot>> result) {
        if (result == null) {
            return;
        }
        switch (result.status) {
            case LOADING:
                show(binding.progress);
                break;
            case SUCCESS:
                if (result.data == null || result.data.isEmpty()) {
                    showMessage(getString(R.string.timetable_empty), false);
                } else {
                    showRows();
                    show(binding.listSlots);
                }
                break;
            case ERROR:
                showMessage(result.message, true);
                break;
        }
    }

    /** Fills the list with today's classes and the weekly timetable, once both are loaded. */
    private void showRows() {
        Resource<List<TimetableSlot>> week = viewModel.getSlots().getValue();
        Resource<List<TimetableSlot>> today = viewModel.getTodaySchedule().getValue();
        if (week == null || week.status != Resource.Status.SUCCESS
                || today == null || today.status != Resource.Status.SUCCESS) {
            return;
        }
        int dayOfWeek = LocalDate.now(TimetableRepository.CAMPUS_ZONE).getDayOfWeek().getValue();
        adapter.submitRows(TimetableRow.buildScreen(
                dayOfWeek, today.data, week.data, viewModel.getWalkMinutes().getValue()));
    }

    private void showMessage(@Nullable String message, boolean canRetry) {
        binding.textMessage.setText(message);
        binding.buttonRetry.setVisibility(canRetry ? View.VISIBLE : View.GONE);
        show(binding.groupMessage);
    }

    /** Shows one of list / progress / message and hides the other two. */
    private void show(View visible) {
        binding.listSlots.setVisibility(visible == binding.listSlots ? View.VISIBLE : View.GONE);
        binding.progress.setVisibility(visible == binding.progress ? View.VISIBLE : View.GONE);
        binding.groupMessage.setVisibility(visible == binding.groupMessage ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.refreshToday();   // the day may have changed while the app was in the background
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
