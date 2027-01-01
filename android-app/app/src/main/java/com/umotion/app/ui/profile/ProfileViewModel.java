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
    private final MutableLiveData<Resource<Void>> changePasswordState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> resetPasswordState = new MutableLiveData<>();
    private UserProfile currentProfile;
    private boolean formFilled;

    public LiveData<Resource<UserProfile>> getProfileState() {
        return profileState;
    }

    public LiveData<Resource<Void>> getSaveState() {
        return saveState;
    }

    public LiveData<Resource<Void>> getChangePasswordState() {
        return changePasswordState;
    }

    public LiveData<Resource<Void>> getResetPasswordState() {
        return resetPasswordState;
    }

    /** True once the profile has been put in the form, so what the user typed since can be kept. */
    public boolean isFormFilled() {
        return formFilled;
    }

    public void setFormFilled() {
        formFilled = true;
    }

    /** Forgets results already shown, so redrawing the screen doesn't show their messages again. */
    public void clearShownResults() {
        clearIfDone(saveState);
        clearIfDone(changePasswordState);
        clearIfDone(resetPasswordState);
    }

    private static void clearIfDone(MutableLiveData<Resource<Void>> state) {
        if (state.getValue() != null && state.getValue().status != Resource.Status.LOADING) {
            state.setValue(null);
        }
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

    public void saveProfile(String firstName, String lastName, String faculty,
            String residentialCollege, boolean avoidRain, boolean avoidHeat,
            boolean avoidStairs) {
        String cleanFirst = firstName == null ? "" : firstName.trim();
        String cleanLast = lastName == null ? "" : lastName.trim();
        if (cleanFirst.isEmpty() || cleanLast.isEmpty()) {
            saveState.setValue(Resource.error(
                    "Please enter both your first name and last name."));
            return;
        }

        UserProfile profile = currentProfile != null ? currentProfile : new UserProfile();
        if (profile.email == null && authRepository.getCurrentUser() != null) {
            profile.email = authRepository.getCurrentUser().getEmail();
        }
        profile.firstName = cleanFirst;
        profile.lastName = cleanLast;
        profile.displayName = (cleanFirst + " " + cleanLast).trim();
        profile.faculty = faculty == null ? "" : faculty.trim();
        profile.residentialCollege = residentialCollege == null ? "" : residentialCollege.trim();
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

    public void changePassword(String currentPassword, String newPassword) {
        if (currentPassword == null || currentPassword.isEmpty()
                || newPassword == null || newPassword.length() < 8) {
            changePasswordState.setValue(Resource.error(
                    "Enter your current password and a new password (at least 8 characters)."));
            return;
        }
        changePasswordState.setValue(Resource.loading());
        authRepository.changePassword(currentPassword, newPassword, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                changePasswordState.setValue(Resource.success(null));
            }

            @Override
            public void onError(Exception e) {
                changePasswordState.setValue(Resource.error(e.getMessage()));
            }
        });
    }

    public void sendPasswordResetEmail() {
        String email = authRepository.getCurrentUser() == null
                ? null
                : authRepository.getCurrentUser().getEmail();
        if (email == null || email.trim().isEmpty()) {
            resetPasswordState.setValue(Resource.error("No email found for this account."));
            return;
        }
        resetPasswordState.setValue(Resource.loading());
        authRepository.sendPasswordResetEmail(email, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                resetPasswordState.setValue(Resource.success(null));
            }

            @Override
            public void onError(Exception e) {
                resetPasswordState.setValue(Resource.error(e.getMessage()));
            }
        });
    }

    public void logout() {
        authRepository.logout();
    }
}
