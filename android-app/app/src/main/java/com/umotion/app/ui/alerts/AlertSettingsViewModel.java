package com.umotion.app.ui.alerts;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.repository.AlertRepository;
import com.umotion.app.data.repository.WeatherRepository;

/**
 * Owner: Member 4. Holds UI state for AlertSettingsFragment; talks only to repositories.
 * The screen edits {@link #getDraft()} and saves it with {@link #save()}.
 */
public class AlertSettingsViewModel extends AndroidViewModel {

    private final AlertRepository repository = new AlertRepository();

    /** Loaded settings. SUCCESS data is the same object as the draft the screen edits. */
    private final MutableLiveData<Resource<UserProfile.AlertSettings>> settings = new MutableLiveData<>();
    /** Result of the last save; null until the first save. */
    private final MutableLiveData<Resource<Void>> saveState = new MutableLiveData<>();

    private UserProfile.AlertSettings draft = new UserProfile.AlertSettings();

    public AlertSettingsViewModel(@NonNull Application application) {
        super(application);
        load();
    }

    public LiveData<Resource<UserProfile.AlertSettings>> getSettings() {
        return settings;
    }

    public LiveData<Resource<Void>> getSaveState() {
        return saveState;
    }

    public UserProfile.AlertSettings getDraft() {
        return draft;
    }

    public void load() {
        settings.setValue(Resource.loading());
        repository.getSettings(new DataCallback<UserProfile.AlertSettings>() {
            @Override
            public void onSuccess(UserProfile.AlertSettings data) {
                draft = data;
                settings.setValue(Resource.success(data));
            }

            @Override
            public void onError(Exception e) {
                settings.setValue(Resource.error(e.getMessage()));
            }
        });
    }

    public void save() {
        saveState.setValue(Resource.loading());
        repository.updateSettings(draft, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                saveState.setValue(Resource.success(null));
            }

            @Override
            public void onError(Exception e) {
                saveState.setValue(Resource.error(e.getMessage()));
            }
        });
    }

    /** Clears a shown save result, so it is not shown again after rotation. */
    public void saveResultShown() {
        saveState.setValue(null);
    }

    public boolean isSimulateRain() {
        return WeatherRepository.simulateRain;
    }

    /** Device-only demo switch: takes effect at once, no Save needed. */
    public void setSimulateRain(boolean on) {
        WeatherRepository.setSimulateRain(getApplication(), on);
    }
}
