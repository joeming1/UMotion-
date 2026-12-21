package com.umotion.app.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseUser;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.repository.AuthRepository;

/**
 * Example of the MVVM pattern every module follows:
 * Fragment -> ViewModel -> Repository -> Firebase, result back through LiveData.
 * Owner: Member 1.
 */
public class AuthViewModel extends ViewModel {

    private final AuthRepository repository = new AuthRepository();
    private final MutableLiveData<Resource<FirebaseUser>> authState = new MutableLiveData<>();

    public LiveData<Resource<FirebaseUser>> getAuthState() {
        return authState;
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
        register(email, password, "", "", "");
    }

    public void register(String email, String password, String displayName,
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
        repository.register(trimmedEmail, password, displayName, faculty,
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
