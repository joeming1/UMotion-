package com.umotion.app.ui.timetable;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.TimetableRepository;

/** Owner: Member 2. Holds UI state for TimetableFragment; talks only to repositories. */
public class TimetableViewModel extends ViewModel {

    private final TimetableRepository repository = new TimetableRepository();

    // TODO (Member 2): expose LiveData<Resource<...>> for the screen and call the repository.
}
