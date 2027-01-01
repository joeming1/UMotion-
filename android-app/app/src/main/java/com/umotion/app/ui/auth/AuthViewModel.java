package com.umotion.app.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseUser;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.repository.AuthRepository;
import com.umotion.app.data.repository.UserRepository;

/**
 * Example of the MVVM pattern every module follows:
 * Fragment -> ViewModel -> Repository -> Firebase, result back through LiveData.
 * Owner: Member 1.
 */
public class AuthViewModel extends ViewModel {

    private final AuthRepository repository = new AuthRepository();
    private final UserRepository userRepository = new UserRepository();
    private final MutableLiveData<Resource<FirebaseUser>> authState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> resetPasswordState = new MutableLiveData<>();
    private final MutableLiveData<Boolean> profileCompleteState = new MutableLiveData<>();

    public LiveData<Resource<FirebaseUser>> getAuthState() {
        return authState;
    }

    public LiveData<Resource<Void>> getResetPasswordState() {
        return resetPasswordState;
    }

    public LiveData<Boolean> getProfileCompleteState() {
        return profileCompleteState;
    }

    public void checkProfileComplete() {
        userRepository.getProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                profileCompleteState.setValue(profile != null && profile.isProfileComplete());
            }

            @Override
            public void onError(Exception e) {
                profileCompleteState.setValue(false);
            }
        });
    }

    public boolean isSignedIn() {
        return repository.isSignedIn();
    }

    public void login(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            authState.setValue(Resource.error("Please enter both email and password."));
            return;
        }
        authState.setValue(Resource.loading());
        repository.login(email.trim(), password, callback());
    }

    public void register(String email, String password) {
        register(email, password, "", "", "", "");
    }

    public void register(String email, String password, String firstName, String lastName,
                         String faculty, String residentialCollege) {
        String trimmedEmail = email == null ? "" : email.trim();
        if (!AuthRepository.isUmEmail(trimmedEmail)) {
            authState.setValue(Resource.error(
                    "Please use a UM email (@siswa.um.edu.my or @um.edu.my)."));
            return;
        }
        if (password == null || password.length() < 8) {
            authState.setValue(Resource.error("Password must be at least 8 characters."));
            return;
        }
        authState.setValue(Resource.loading());
        repository.register(trimmedEmail, password, firstName, lastName, faculty,
                residentialCollege, callback());
    }

    public void signInWithGoogle(String idToken, String email) {
        if (!AuthRepository.isUmEmail(email)) {
            authState.setValue(Resource.error(
                    "Only UM Google accounts (@siswa.um.edu.my or @um.edu.my) are allowed."));
            return;
        }
        authState.setValue(Resource.loading());
        repository.signInWithGoogle(idToken, callback());
    }

    public void resetPassword(String email) {
        String trimmedEmail = email == null ? "" : email.trim();
        if (trimmedEmail.isEmpty()) {
            resetPasswordState.setValue(Resource.error("Please enter your UM email first."));
            return;
        }
        if (!AuthRepository.isUmEmail(trimmedEmail)) {
            resetPasswordState.setValue(Resource.error(
                    "Please use a UM email (@siswa.um.edu.my or @um.edu.my)."));
            return;
        }
        resetPasswordState.setValue(Resource.loading());
        repository.sendPasswordResetEmail(trimmedEmail, new DataCallback<Void>() {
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

    private DataCallback<FirebaseUser> callback() {
        return new DataCallback<FirebaseUser>() {
            @Override
            public void onSuccess(FirebaseUser user) {
                authState.setValue(Resource.success(user));
            }

            @Override
            public void onError(Exception e) {
                authState.setValue(Resource.error(e.getMessage()));
            }
        };
    }
}
