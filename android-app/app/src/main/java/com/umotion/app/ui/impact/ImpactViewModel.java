package com.umotion.app.ui.impact;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.Trip;
import com.umotion.app.data.repository.TripRepository;
import com.umotion.app.data.repository.TripRepository.ImpactSummary;

/** Owner: Member 6. Holds UI state for ImpactFragment; talks only to repositories. */
public class ImpactViewModel extends ViewModel {

    private final TripRepository repository = new TripRepository();

    private final MutableLiveData<Resource<ImpactSummary>> impactSummary = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> logTripState = new MutableLiveData<>();

    public LiveData<Resource<ImpactSummary>> getImpactSummary() {
        return impactSummary;
    }

    public LiveData<Resource<Void>> getLogTripState() {
        return logTripState;
    }

    /** FR-18: load aggregated stats for the My Impact screen. */
    public void loadImpactSummary() {
        impactSummary.setValue(Resource.loading());
        repository.getImpactSummary(new DataCallback<ImpactSummary>() {
            @Override
            public void onSuccess(ImpactSummary data) {
                impactSummary.setValue(Resource.success(data));
            }

            @Override
            public void onError(Exception e) {
                impactSummary.setValue(Resource.error(errorMessage(e, "Failed to load impact summary.")));
            }
        });
    }

    /** FR-18: record a completed walk and refresh the summary on success. */
    public void logTrip(Trip trip) {
        logTripState.setValue(Resource.loading());
        repository.logTrip(trip, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                logTripState.setValue(Resource.success(null));
                loadImpactSummary();
            }

            @Override
            public void onError(Exception e) {
                logTripState.setValue(Resource.error(errorMessage(e, "Failed to log trip.")));
            }
        });
    }

    private String errorMessage(Exception e, String fallback) {
        return (e != null && e.getMessage() != null && !e.getMessage().isEmpty())
                ? e.getMessage()
                : fallback;
    }
}