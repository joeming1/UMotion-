package com.umotion.app.ui.alerts;

import android.Manifest;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.repository.AlertRepository;
import com.umotion.app.databinding.FragmentAlertSettingsBinding;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** FR-12 alert settings (+ simulate-rain switch for demos). Owner: Member 4. */
public class AlertSettingsFragment extends Fragment {

    /** Choices for "remind me N minutes before class". */
    private static final List<Integer> MINUTE_OPTIONS = Arrays.asList(10, 15, 20, 30, 45, 60);
    private static final String KEY_CHECK_AFTER_PERMISSION = "checkAfterPermission";

    private FragmentAlertSettingsBinding binding;
    private AlertSettingsViewModel viewModel;
    /** "Check now" was tapped, and is waiting for the answer about notifications. */
    private boolean checkAfterPermission;

    /** Android 13+: alerts need the notification permission. */
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                boolean check = checkAfterPermission;
                checkAfterPermission = false;
                if (granted && check) {
                    checkNow();
                } else if (!granted && binding != null) {
                    Snackbar.make(binding.getRoot(), R.string.alerts_notifications_denied,
                            Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAlertSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AlertSettingsViewModel.class);
        if (savedInstanceState != null) {
            checkAfterPermission |= savedInstanceState.getBoolean(KEY_CHECK_AFTER_PERMISSION);
        }

        binding.switchEnabled.setOnCheckedChangeListener((button, checked) -> {
            if (!button.isPressed()) {
                return; // set from code, not by the user
            }
            viewModel.getDraft().enabled = checked;
            showDetailsEnabled(checked);
            if (checked) {
                askForNotificationPermission();
            }
        });
        binding.chipsMinutes.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.getDraft().minutesBeforeClass = (Integer) chip.getTag();
            }
        });
        binding.btnQuietStart.setOnClickListener(v -> pickTime(true));
        binding.btnQuietEnd.setOnClickListener(v -> pickTime(false));

        binding.switchSimulateRain.setChecked(viewModel.isSimulateRain());
        binding.switchSimulateRain.setOnCheckedChangeListener(
                (button, checked) -> viewModel.setSimulateRain(checked));

        binding.btnSave.setOnClickListener(v -> viewModel.save());
        binding.btnCheckNow.setOnClickListener(v -> {
            if (WeatherAlertWorker.canNotify(requireContext())) {
                checkNow();
            } else {
                checkAfterPermission = true;   // checking before the answer would show nothing
                askForNotificationPermission();
            }
        });

        viewModel.getSettings().observe(getViewLifecycleOwner(), this::showSettings);
        viewModel.getSaveState().observe(getViewLifecycleOwner(), this::showSaveState);
    }

    private void showSettings(Resource<UserProfile.AlertSettings> state) {
        boolean loaded = state.status == Resource.Status.SUCCESS;
        binding.progress.setVisibility(
                state.status == Resource.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(loaded);
        binding.switchEnabled.setEnabled(loaded);

        if (state.status == Resource.Status.LOADING) {
            showStatus(getString(R.string.alerts_loading));
        } else if (state.status == Resource.Status.ERROR) {
            showStatus(state.message);
        } else {
            showStatus(null);
        }
        showDraft();
        showDetailsEnabled(loaded && viewModel.getDraft().enabled);
    }

    /** Puts the draft the user is editing on screen. */
    private void showDraft() {
        UserProfile.AlertSettings draft = viewModel.getDraft();
        binding.switchEnabled.setChecked(draft.enabled);
        showMinuteChips((int) draft.minutesBeforeClass);
        showQuietHours();
    }

    private void showMinuteChips(int selected) {
        List<Integer> options = new ArrayList<>(MINUTE_OPTIONS);
        if (!options.contains(selected)) {
            options.add(selected);   // a value saved earlier that is not one of the usual choices
            options.sort(null);
        }
        binding.chipsMinutes.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int minutes : options) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_minutes_chip, binding.chipsMinutes, false);
            chip.setId(View.generateViewId());
            chip.setTag(minutes);
            chip.setText(getString(R.string.alerts_minutes_chip, minutes));
            binding.chipsMinutes.addView(chip);
            if (minutes == selected) {
                chip.setChecked(true);
            }
        }
    }

    private void showQuietHours() {
        UserProfile.AlertSettings draft = viewModel.getDraft();
        binding.btnQuietStart.setText(getString(R.string.alerts_quiet_from, draft.quietStart));
        binding.btnQuietEnd.setText(getString(R.string.alerts_quiet_to, draft.quietEnd));
    }

    /** Greys out the details card when alerts are off. */
    private void showDetailsEnabled(boolean enabled) {
        binding.cardDetails.setAlpha(enabled ? 1f : 0.5f);
        binding.btnQuietStart.setEnabled(enabled);
        binding.btnQuietEnd.setEnabled(enabled);
        for (int i = 0; i < binding.chipsMinutes.getChildCount(); i++) {
            binding.chipsMinutes.getChildAt(i).setEnabled(enabled);
        }
    }

    private void pickTime(boolean start) {
        UserProfile.AlertSettings draft = viewModel.getDraft();
        String current = AlertRepository.normalizeTime(start ? draft.quietStart : draft.quietEnd);
        LocalTime time = current == null ? LocalTime.of(start ? 22 : 7, 0) : LocalTime.parse(current);

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(time.getHour())
                .setMinute(time.getMinute())
                .setTitleText(start ? R.string.alerts_quiet_pick_start : R.string.alerts_quiet_pick_end)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            String picked = String.format(java.util.Locale.ROOT, "%02d:%02d",
                    picker.getHour(), picker.getMinute());
            if (start) {
                viewModel.getDraft().quietStart = picked;
            } else {
                viewModel.getDraft().quietEnd = picked;
            }
            if (binding != null) {
                showQuietHours();
            }
        });
        picker.show(getChildFragmentManager(), "quietTimePicker");
    }

    private void showSaveState(@Nullable Resource<Void> state) {
        if (state == null) {
            return;
        }
        boolean saving = state.status == Resource.Status.LOADING;
        binding.progress.setVisibility(saving ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(!saving);
        if (state.status == Resource.Status.SUCCESS) {
            Snackbar.make(binding.getRoot(), R.string.alerts_saved, Snackbar.LENGTH_SHORT).show();
            viewModel.saveResultShown();
        } else if (state.status == Resource.Status.ERROR) {
            Snackbar.make(binding.getRoot(), getString(R.string.error_generic, state.message),
                    Snackbar.LENGTH_LONG).show();
            viewModel.saveResultShown();
        }
    }

    private void showStatus(@Nullable String message) {
        binding.tvStatus.setVisibility(message == null ? View.GONE : View.VISIBLE);
        binding.tvStatus.setText(message);
    }

    private void checkNow() {
        WeatherAlertWorker.checkNow(requireContext());
        if (binding != null) {
            Snackbar.make(binding.getRoot(), R.string.alerts_check_now_started, Snackbar.LENGTH_LONG).show();
        }
    }

    /** Rotating the phone while Android asks must not lose the check. */
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_CHECK_AFTER_PERMISSION, checkAfterPermission);
    }

    private void askForNotificationPermission() {
        if (!WeatherAlertWorker.canNotify(requireContext())) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
