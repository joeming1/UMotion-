package com.umotion.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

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
import com.umotion.app.databinding.FragmentHomeBinding;

/**
 * FR-10 Home dashboard: weather card and next-trip card. Owner: Member 4.
 * TODO (Member 4): show the leave time and recommended route on the next-trip card once
 *  Member 3's RouteRepository / RoutePlanner and PlaceRepository are implemented.
 */
public class HomeFragment extends Fragment {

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
    }

    private void showWeather(Resource<Weather> state) {
        boolean loading = state.status == Resource.Status.LOADING;
        binding.progressWeather.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRefresh.setEnabled(!loading);

        if (loading) {
            binding.tvWeatherHeadline.setText(R.string.home_weather_loading);
            return;
        }
        if (state.status == Resource.Status.ERROR || state.data == null) {
            binding.tvTemperature.setText("");
            binding.tvWeatherHeadline.setText(getString(R.string.error_generic, state.message));
            binding.tvWeatherDetails.setText("");
            return;
        }
        Weather weather = state.data;
        binding.tvTemperature.setText(getString(R.string.home_temperature, weather.temperatureC));
        binding.tvWeatherHeadline.setText(headline(weather));
        binding.tvWeatherDetails.setText(getString(R.string.home_weather_details,
                weather.feelsLikeC, weather.rainProbabilityNextHour));
    }

    @StringRes
    private static int headline(Weather weather) {
        if (weather.now == Weather.Condition.RAIN) {
            return R.string.home_weather_rain_now;
        }
        if (weather.nextHour == Weather.Condition.RAIN) {
            return R.string.home_weather_rain_soon;
        }
        if (weather.now == Weather.Condition.HOT || weather.nextHour == Weather.Condition.HOT) {
            return R.string.home_weather_hot;
        }
        return R.string.home_weather_clear;
    }

    private void showNextClass(Resource<TimetableSlot> state) {
        if (state.status == Resource.Status.LOADING) {
            binding.tvNextCourse.setText(R.string.home_next_class_loading);
            binding.tvNextTime.setVisibility(View.GONE);
            return;
        }
        if (state.status == Resource.Status.ERROR) {
            binding.tvNextCourse.setText(getString(R.string.error_generic, state.message));
            binding.tvNextTime.setVisibility(View.GONE);
            return;
        }
        TimetableSlot slot = state.data;
        if (slot == null) {
            binding.tvNextCourse.setText(R.string.home_next_class_none);
            binding.tvNextTime.setVisibility(View.GONE);
            return;
        }
        binding.tvNextCourse.setText(slot.courseCode);
        binding.tvNextTime.setText(getString(R.string.home_next_class_time,
                slot.startTime, slot.endTime, slot.placeId));
        binding.tvNextTime.setVisibility(View.VISIBLE);
    }

    /** Walking tip on the next-trip card: only when there is a class and the weather is known. */
    private void showTip() {
        Resource<Weather> weather = viewModel.getWeather().getValue();
        Resource<TimetableSlot> next = viewModel.getNextClass().getValue();
        boolean show = weather != null && weather.status == Resource.Status.SUCCESS
                && weather.data != null
                && next != null && next.status == Resource.Status.SUCCESS && next.data != null;
        binding.tvTripTip.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) {
            return;
        }
        Weather w = weather.data;
        if (w.now == Weather.Condition.RAIN || w.nextHour == Weather.Condition.RAIN) {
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
