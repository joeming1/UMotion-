package com.umotion.app.ui.reports;

import androidx.lifecycle.ViewModel;

import com.umotion.app.data.repository.ReportRepository;

/** Owner: Member 6. Holds UI state for ReportsFragment; talks only to repositories. */
public class ReportsViewModel extends ViewModel {

    private final ReportRepository repository = new ReportRepository();

    // TODO (Member 6): expose LiveData<Resource<...>> for the screen and call the repository.
}
