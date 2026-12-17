package com.umotion.app.ui.impact;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.TripRepository;

/** Owner: Member 6. Holds UI state for ImpactFragment; talks only to repositories. */
public class ImpactViewModel extends ViewModel {

    private final TripRepository repository = new TripRepository();

    // TODO (Member 6): expose LiveData<Resource<...>> for the screen and call the repository.
}
