package com.umotion.app.ui.reports;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.repository.ReportRepository;

import java.util.List;

/** Owner: Member 6. Holds UI state for ReportsFragment; talks only to repositories. */
public class ReportsViewModel extends ViewModel {

    private final ReportRepository repository = new ReportRepository();

    private final MutableLiveData<Resource<List<HazardReport>>> activeReports = new MutableLiveData<>();
    private final MutableLiveData<Resource<String>> submitState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> confirmState = new MutableLiveData<>();

    public LiveData<Resource<List<HazardReport>>> getActiveReports() {
        return activeReports;
    }

    public LiveData<Resource<String>> getSubmitState() {
        return submitState;
    }

    public LiveData<Resource<Void>> getConfirmState() {
        return confirmState;
    }

    /** FR-17: fetch all non-expired reports. */
    public void loadActiveReports() {
        activeReports.setValue(Resource.loading());
        repository.getActiveReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> data) {
                activeReports.setValue(Resource.success(data));
            }

            @Override
            public void onError(Exception e) {
                activeReports.setValue(Resource.error(errorMessage(e, "Failed to load reports.")));
            }
        });
    }

    /** FR-16: submit a new hazard report and refresh the active list on success. */
    public void submitReport(HazardReport report) {
        submitState.setValue(Resource.loading());
        repository.report(report, new DataCallback<String>() {
            @Override
            public void onSuccess(String reportId) {
                submitState.setValue(Resource.success(reportId));
                loadActiveReports();
            }

            @Override
            public void onError(Exception e) {
                submitState.setValue(Resource.error(errorMessage(e, "Failed to submit report.")));
            }
        });
    }

    /** FR-17: confirm a report as STILL_THERE or CLEARED. */
    public void confirmReport(String reportId, String status) {
        confirmState.setValue(Resource.loading());
        repository.confirm(reportId, status, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                confirmState.setValue(Resource.success(null));
                loadActiveReports();
            }

            @Override
            public void onError(Exception e) {
                confirmState.setValue(Resource.error(errorMessage(e, "Failed to confirm report.")));
            }
        });
    }

    private String errorMessage(Exception e, String fallback) {
        return (e != null && e.getMessage() != null && !e.getMessage().isEmpty())
                ? e.getMessage()
                : fallback;
    }
}