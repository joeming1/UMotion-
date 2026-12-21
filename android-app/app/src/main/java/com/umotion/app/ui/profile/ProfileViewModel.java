package com.umotion.app.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.repository.AuthRepository;
import com.umotion.app.data.repository.UserRepository;

/** Owner: Member 1. */
public class ProfileViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final UserRepository userRepository = new UserRepository();

    private final MutableLiveData<Resource<UserProfile>> profileState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> saveState = new MutableLiveData<>();
    private UserProfile currentProfile;

    public LiveData<Resource<UserProfile>> getProfileState() {
        return profileState;
    }

    public LiveData<Resource<Void>> getSaveState() {
        return saveState;
    }

    public void loadProfile() {
        profileState.setValue(Resource.loading());
        userRepository.getProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                currentProfile = profile;
                profileState.setValue(Resource.success(profile));
            }

            @Override
            public void onError(Exception e) {
                profileState.setValue(Resource.error(e.getMessage()));
            }
        });
    }

    public void saveProfile(String displayName, String faculty, String residentialCollege,
                            String homePlaceId, boolean avoidRain, boolean avoidHeat,
                            boolean avoidStairs) {
        UserProfile profile = currentProfile != null ? currentProfile : new UserProfile();
        if (profile.email == null && authRepository.getCurrentUser() != null) {
            profile.email = authRepository.getCurrentUser().getEmail();
        }
        profile.displayName = displayName == null ? "" : displayName.trim();
        profile.faculty = faculty == null ? "" : faculty.trim();
        profile.residentialCollege = residentialCollege == null ? "" : residentialCollege.trim();
        profile.homePlaceId = homePlaceId == null ? "" : homePlaceId.trim();
        if (profile.preferences == null) {
            profile.preferences = new UserProfile.Preferences();
        }
        profile.preferences.avoidRain = avoidRain;
        profile.preferences.avoidHeat = avoidHeat;
        profile.preferences.avoidStairs = avoidStairs;

        saveState.setValue(Resource.loading());
        userRepository.saveProfile(profile, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                currentProfile = profile;
                saveState.setValue(Resource.success(null));
            }

            @Override
            public void onError(Exception e) {
                saveState.setValue(Resource.error(e.getMessage()));
            }
        });
    }

    public void logout() {
        authRepository.logout();
    }
}
