package com.umotion.app.ui.activity;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.ActivityRepository;

/** Owner: Member 3. Holds UI state for ActivityFragment; talks only to repositories. */
public class ActivityViewModel extends ViewModel {

    private final ActivityRepository repository = new ActivityRepository();

    // TODO (Member 3): expose LiveData<Resource<...>> for the screen and call the repository.
}
