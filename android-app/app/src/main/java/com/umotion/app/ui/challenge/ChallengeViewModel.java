package com.umotion.app.ui.challenge;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.ChallengeRepository;

/** Owner: Member 6. Holds UI state for ChallengeFragment; talks only to repositories. */
public class ChallengeViewModel extends ViewModel {

    private final ChallengeRepository repository = new ChallengeRepository();

    // TODO (Member 6): expose LiveData<Resource<...>> for the screen and call the repository.
}
