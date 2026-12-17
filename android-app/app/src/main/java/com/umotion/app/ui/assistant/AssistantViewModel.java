package com.umotion.app.ui.assistant;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.AssistantRepository;

/** Owner: Member 5. Holds UI state for AssistantFragment; talks only to repositories. */
public class AssistantViewModel extends ViewModel {

    private final AssistantRepository repository = new AssistantRepository();

    // TODO (Member 5): expose LiveData<Resource<...>> for the screen and call the repository.
}
