package com.umotion.app.ui.routes;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.RouteRepository;

/** Owner: Member 3. Holds UI state for RoutesFragment; talks only to repositories. */
public class RoutesViewModel extends ViewModel {

    private final RouteRepository repository = new RouteRepository();

    // TODO (Member 3): expose LiveData<Resource<...>> for the screen and call the repository.
}
