package com.umotion.app.ui.routine;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.TimetableRepository;

/** Owner: Member 2. Holds UI state for RoutineFragment; talks only to repositories. */
public class RoutineViewModel extends ViewModel {

    private final TimetableRepository repository = new TimetableRepository();

    // TODO (Member 2): expose LiveData<Resource<...>> for the screen and call the repository.
}
