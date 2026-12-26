package com.umotion.app.ui.timetable;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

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
 * today's schedule with walking times (FR-05), next-class card with "Plan trip" (FR-06).
 */
public class TimetableFragment extends Fragment {

    private static final String TAG_FORM = "slotForm";

    private FragmentTimetableBinding binding;
    private TimetableViewModel viewModel;
    private TimetableAdapter adapter;

    /** Keeps "Starts in 45 min", the next class and today's date right while the screen is open. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable everyMinute = new Runnable() {
        @Override
        public void run() {
            viewModel.refreshToday();
            handler.postDelayed(this, 60_000);
        }
    };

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

        adapter = new TimetableAdapter(this::openForm, this::planTrip);   // tap a class to edit it
        binding.listSlots.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.listSlots.setAdapter(adapter);

        binding.fabAdd.setOnClickListener(v -> openForm(null));
        binding.buttonRetry.setOnClickListener(v -> viewModel.loadAll());
        viewModel.getSlots().observe(getViewLifecycleOwner(), this::showSlots);
        viewModel.getTodaySchedule().observe(getViewLifecycleOwner(), today -> showRows());
        viewModel.getNextClass().observe(getViewLifecycleOwner(), next -> showRows());
        viewModel.getWalkMinutes().observe(getViewLifecycleOwner(), walks -> showRows());
        viewModel.getPlaces().observe(getViewLifecycleOwner(), this::showPlaceNames);
        // Course names under the codes on the cards, once the UM catalogue is read.
        CourseCatalogStore.get(requireContext()).observe(getViewLifecycleOwner(), adapter::setCatalog);

        // Load once. After a rotation the ViewModel still has the data, so don't reload.
        if (viewModel.getSlots().getValue() == null) {
            viewModel.loadAll();
        }
    }

    /** Place names on the cards. If they can't be loaded, the cards show the saved ids instead. */
    private void showPlaceNames(Resource<CampusPlaces> places) {
        if (places.status != Resource.Status.LOADING) {
            adapter.setPlaces(places.data == null ? CampusPlaces.EMPTY : places.data);
        }
    }

    /** Opens the class form: empty for null, otherwise filled in for editing. */
    private void openForm(@Nullable TimetableSlot slot) {
        if (getChildFragmentManager().findFragmentByTag(TAG_FORM) == null) {   // ignore double taps
            SlotFormSheet.newInstance(slot).show(getChildFragmentManager(), TAG_FORM);
        }
    }

    /** FR-06: opens Routes with the trip to the next class filled in. */
    private void planTrip(TimetableSlot next) {
        NavController navController = NavHostFragment.findNavController(this);
        if (navController.getCurrentDestination() == null
                || navController.getCurrentDestination().getId() != R.id.timetableFragment) {
            return;   // already leaving this screen (double tap)
        }
        Resource<List<TimetableSlot>> today = viewModel.getTodaySchedule().getValue();
        Bundle args = new Bundle();
        args.putString("fromPlaceId", WalkTimes.startPlace(today == null ? null : today.data, next));
        args.putString("toPlaceId", next.placeId);
        navController.navigate(R.id.action_timetable_to_routes, args);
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
        Resource<TimetableSlot> next = viewModel.getNextClass().getValue();
        int dayOfWeek = LocalDate.now(TimetableRepository.CAMPUS_ZONE).getDayOfWeek().getValue();
        adapter.submitRows(TimetableRow.buildScreen(
                next == null ? null : next.data, dayOfWeek, today.data, week.data,
                viewModel.getWalkMinutes().getValue()));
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
        everyMinute.run();
    }

    @Override
    public void onStop() {
        super.onStop();
        handler.removeCallbacks(everyMinute);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
