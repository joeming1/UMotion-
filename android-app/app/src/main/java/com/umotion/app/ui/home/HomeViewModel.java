package com.umotion.app.ui.home;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.data.repository.WeatherRepository;

/** Owner: Member 4. Combines data from other modules for the dashboard. */
public class HomeViewModel extends ViewModel {

    private final WeatherRepository weatherRepository = new WeatherRepository();
    private final TimetableRepository timetableRepository = new TimetableRepository();

    // TODO (Member 4): LiveData for the weather card and the next-trip card (FR-10).
}
