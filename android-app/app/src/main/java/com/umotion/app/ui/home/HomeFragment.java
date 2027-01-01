package com.umotion.app.ui.home;

import android.Manifest;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.databinding.FragmentHomeBinding;
import com.umotion.app.ui.alerts.WeatherAlertWorker;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * FR-10 Home dashboard: weather card and next-trip card. Owner: Member 4.
 * TODO (Member 4): show the leave time and recommended route on the next-trip card once
 *  Member 3's RouteRepository / RoutePlanner and PlaceRepository are implemented.
 */
public class HomeFragment extends Fragment {

    /** If the user says no, nothing more is shown here: Alert settings can ask again. */
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        binding.btnRefresh.setOnClickListener(v -> viewModel.refresh());
        binding.btnProfile.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_profile));
        binding.btnAlertSettings.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_alertSettings));
        binding.btnImpact.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_impact));

        viewModel.getWeather().observe(getViewLifecycleOwner(), state -> {
            showWeather(state);
            showTip();
        });
        viewModel.getNextClass().observe(getViewLifecycleOwner(), state -> {
            showNextClass(state);
            showTip();
        });

        // Reload every time the screen is shown, e.g. after "Simulate rain" was changed.
        viewModel.refresh();

        // FR-11: alerts are on by default, but Android 13+ blocks them until the user agrees.
        if (WeatherAlertWorker.shouldAskOnHome(requireContext())) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void showWeather(Resource<Weather> state) {
        boolean loading = state.status == Resource.Status.LOADING;
        binding.progressWeather.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRefresh.setEnabled(!loading);

        Weather weather = state.status == Resource.Status.SUCCESS ? state.data : null;
        binding.rowTemperature.setVisibility(weather != null ? View.VISIBLE : View.GONE);
        binding.tvWeatherDetails.setVisibility(weather != null ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.tvWeatherHeadline.setText(R.string.home_weather_loading);
            return;
        }
        if (weather == null) {
            binding.tvWeatherHeadline.setText(state.message);
            return;
        }
        binding.tvWeatherIcon.setText(icon(weather));
        binding.tvTemperature.setText(getString(R.string.home_temperature, weather.temperatureC));
        binding.tvWeatherHeadline.setText(headline(weather));
        binding.tvWeatherDetails.setText(getString(R.string.home_weather_details,
                weather.feelsLikeC, weather.rainProbabilityNextHour));
    }

    private static boolean rainExpected(Weather weather) {
        return weather.now == Weather.Condition.RAIN || weather.nextHour == Weather.Condition.RAIN;
    }

    @StringRes
    private static int icon(Weather weather) {
        if (rainExpected(weather)) {
            return R.string.home_weather_icon_rain;
        }
        return weather.isBadForWalking() ? R.string.home_weather_icon_hot
                : R.string.home_weather_icon_clear;
    }

    @StringRes
    private static int headline(Weather weather) {
        if (weather.now == Weather.Condition.RAIN) {
            return R.string.home_weather_rain_now;
        }
        if (weather.nextHour == Weather.Condition.RAIN) {
            return R.string.home_weather_rain_soon;
        }
        return weather.isBadForWalking() ? R.string.home_weather_hot : R.string.home_weather_clear;
    }

    private void showNextClass(Resource<TimetableSlot> state) {
        TimetableSlot slot = state.status == Resource.Status.SUCCESS ? state.data : null;
        binding.tvNextTime.setVisibility(slot != null ? View.VISIBLE : View.GONE);
        if (state.status == Resource.Status.LOADING) {
            binding.tvNextCourse.setText(R.string.home_next_class_loading);
        } else if (state.status == Resource.Status.ERROR) {
            binding.tvNextCourse.setText(state.message);
        } else if (slot == null) {
            binding.tvNextCourse.setText(R.string.home_next_class_none);
        } else {
            // The place name needs Member 3's PlaceRepository, so it is left out for now.
            binding.tvNextCourse.setText(slot.courseCode);
            String time = getString(R.string.home_next_class_time, slot.startTime, slot.endTime);
            String startsIn = startsIn(slot.startTime);
            binding.tvNextTime.setText(startsIn == null ? time : time + " · " + startsIn);
        }
    }

    /** "Starts in 45 min" / "Starts in 1 h 30 min", in campus time. Null if the time is unreadable. */
    @Nullable
    private String startsIn(String startTime) {
        try {
            LocalTime start = LocalTime.parse(startTime);
            long minutes = Duration.between(
                    LocalTime.now(TimetableRepository.CAMPUS_ZONE).withSecond(0).withNano(0),
                    start).toMinutes();
            if (minutes < 0) {
                return null;
            }
            return minutes < 60 ? getString(R.string.home_starts_in_min, (int) minutes)
                    : getString(R.string.home_starts_in_hours, (int) (minutes / 60), (int) (minutes % 60));
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /** Walking tip on the next-trip card: only when there is a class and the weather is known. */
    private void showTip() {
        Resource<Weather> weather = viewModel.getWeather().getValue();
        Resource<TimetableSlot> next = viewModel.getNextClass().getValue();
        if (next != null && next.status == Resource.Status.SUCCESS && TimetableSlot.isOnline(next.data)) {
            binding.tvTripTip.setVisibility(View.VISIBLE);
            binding.tvTripTip.setText(R.string.home_tip_online);
            return;
        }
        boolean show = weather != null && weather.status == Resource.Status.SUCCESS
                && weather.data != null
                && next != null && next.status == Resource.Status.SUCCESS && next.data != null;
        binding.tvTripTip.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) {
            return;
        }
        Weather w = weather.data;
        if (rainExpected(w)) {
            binding.tvTripTip.setText(R.string.home_tip_rain);
        } else if (w.isBadForWalking()) {
            binding.tvTripTip.setText(R.string.home_tip_hot);
        } else {
            binding.tvTripTip.setText(R.string.home_tip_clear);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
