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
        // TODO (Member 1): validate input before calling Firebase.
        authState.setValue(Resource.loading());
        repository.login(email, password, callback());
    }

    public void register(String email, String password) {
        // TODO (Member 1): FR-01 validation (UM email, password >= 8 chars, profile fields).
        authState.setValue(Resource.loading());
        repository.register(email, password, callback());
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
