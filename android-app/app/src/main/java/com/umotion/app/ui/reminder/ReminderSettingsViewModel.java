package com.umotion.app.ui.reminder;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.ReminderRepository;

/** Owner: Member 4. Holds UI state for ReminderSettingsFragment; talks only to repositories. */
public class ReminderSettingsViewModel extends ViewModel {

    private final ReminderRepository repository = new ReminderRepository();

    // TODO (Member 4): expose LiveData<Resource<...>> for the screen and call the repository.
}
