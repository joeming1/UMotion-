package com.umotion.app.ui.recommendation;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.RecommendationRepository;

/** Owner: Member 5. Holds UI state for RecommendationFragment; talks only to repositories. */
public class RecommendationViewModel extends ViewModel {

    private final RecommendationRepository repository = new RecommendationRepository();

    // TODO (Member 5): expose LiveData<Resource<...>> for the screen and call the repository.
}
