package com.umotion.app.ui.profile;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.AuthRepository;
import com.umotion.app.data.repository.UserRepository;

/** Owner: Member 1. */
public class ProfileViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final UserRepository userRepository = new UserRepository();

    // TODO (Member 1): expose LiveData<Resource<UserProfile>> and save preferences / home place.

    public void logout() {
        authRepository.logout();
    }
}
