package com.umotion.app.ui.alerts;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.AlertRepository;

/** Owner: Member 4. Holds UI state for AlertSettingsFragment; talks only to repositories. */
public class AlertSettingsViewModel extends ViewModel {

    private final AlertRepository repository = new AlertRepository();

    // TODO (Member 4): expose LiveData<Resource<...>> for the screen and call the repository.
}
