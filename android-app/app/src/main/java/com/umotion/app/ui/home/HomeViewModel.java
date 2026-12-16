package com.umotion.app.ui.home;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.ActivityRepository;
import com.umotion.app.data.repository.TimetableRepository;

/** Owner: Member 4. Combines data from other modules for the dashboard. */
public class HomeViewModel extends ViewModel {

    private final ActivityRepository activityRepository = new ActivityRepository();
    private final TimetableRepository timetableRepository = new TimetableRepository();

    // TODO (Member 4): LiveData for today's steps vs goal, next free slot, challenge rank.
}
