package com.umotion.app.ui.reports;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.umotion.app.data.Resource;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.databinding.FragmentReportsBinding;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/** FR-16 / FR-17 route problem reports. Owner: Member 6. */
public class ReportsFragment extends Fragment {

    private static final String[] REPORT_TYPES = {
            "FLOOD", "FALLEN_TREE", "BLOCKED", "SLIPPERY"
    };

    private FragmentReportsBinding binding;
    private ReportsViewModel viewModel;
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("HH:mm", Locale.getDefault());

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReportsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ReportsViewModel.class);

        setupSpinner();
        setupListeners();
        observeViewModel();

        viewModel.loadActiveReports();
    }

    private void setupSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                REPORT_TYPES
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerType.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.btnSubmitReport.setOnClickListener(v -> {
            String routeId = binding.etRouteId.getText().toString().trim();
            String note = binding.etNote.getText().toString().trim();
            String type = REPORT_TYPES[binding.spinnerType.getSelectedItemPosition()];

            HazardReport report = new HazardReport();
            report.routeId = routeId;
            report.type = type;
            report.note = note.isEmpty() ? null : note;

            viewModel.submitReport(report);
        });

        binding.btnRefreshReports.setOnClickListener(v -> viewModel.loadActiveReports());
    }

    private void observeViewModel() {
        viewModel.getActiveReports().observe(getViewLifecycleOwner(), resource -> {
            if (binding == null || resource == null) return;

            if (resource.status == Resource.Status.LOADING) {
                binding.progressReports.setVisibility(View.VISIBLE);
                binding.tvReportsMessage.setVisibility(View.GONE);
                return;
            }

            binding.progressReports.setVisibility(View.GONE);

            if (resource.status == Resource.Status.ERROR) {
                binding.containerReports.removeAllViews();
                binding.tvReportsMessage.setVisibility(View.VISIBLE);
                binding.tvReportsMessage.setText(
                        resource.message != null ? resource.message : "Failed to load reports.");
                return;
            }

            renderReports(resource.data);
        });

        viewModel.getSubmitState().observe(getViewLifecycleOwner(), resource -> {
            if (binding == null || resource == null) return;

            if (resource.status == Resource.Status.LOADING) {
                binding.btnSubmitReport.setEnabled(false);
                binding.tvSubmitStatus.setVisibility(View.VISIBLE);
                binding.tvSubmitStatus.setText("Submitting...");
            } else if (resource.status == Resource.Status.SUCCESS) {
                binding.btnSubmitReport.setEnabled(true);
                binding.tvSubmitStatus.setVisibility(View.VISIBLE);
                binding.tvSubmitStatus.setText("Report submitted.");
                binding.etRouteId.setText("");
                binding.etNote.setText("");
            } else {
                binding.btnSubmitReport.setEnabled(true);
                binding.tvSubmitStatus.setVisibility(View.VISIBLE);
                binding.tvSubmitStatus.setText(
                        resource.message != null ? resource.message : "Failed to submit report.");
            }
        });

        viewModel.getConfirmState().observe(getViewLifecycleOwner(), resource -> {
            if (binding == null || resource == null) return;

            if (resource.status == Resource.Status.SUCCESS) {
                Toast.makeText(requireContext(), "Confirmation saved.", Toast.LENGTH_SHORT).show();
            } else if (resource.status == Resource.Status.ERROR) {
                Toast.makeText(requireContext(),
                        resource.message != null ? resource.message : "Confirmation failed.",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderReports(@Nullable List<HazardReport> reports) {
        binding.containerReports.removeAllViews();

        if (reports == null || reports.isEmpty()) {
            binding.tvReportsMessage.setVisibility(View.VISIBLE);
            binding.tvReportsMessage.setText("No active hazard reports right now.");
            return;
        }

        binding.tvReportsMessage.setVisibility(View.GONE);
        int pad = dpToPx(12);

        for (HazardReport report : reports) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(pad, pad, pad, pad);
            card.setBackgroundColor(0xFFF5F5F5);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            cardParams.bottomMargin = dpToPx(10);
            card.setLayoutParams(cardParams);

            TextView title = new TextView(requireContext());
            title.setText(report.type + " • " + report.routeId);
            title.setTextSize(15f);
            card.addView(title);

            if (report.note != null && !report.note.trim().isEmpty()) {
                TextView noteView = new TextView(requireContext());
                noteView.setText(report.note);
                noteView.setPadding(0, dpToPx(4), 0, 0);
                card.addView(noteView);
            }

            if (report.expiresAt != null) {
                TextView expiryView = new TextView(requireContext());
                expiryView.setText("Expires at " + timeFormat.format(report.expiresAt.toDate()));
                expiryView.setTextSize(12f);
                expiryView.setPadding(0, dpToPx(4), 0, 0);
                card.addView(expiryView);
            }

            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, dpToPx(8), 0, 0);

            Button btnStillThere = new Button(requireContext());
            btnStillThere.setText("Still There");
            btnStillThere.setOnClickListener(v ->
                    viewModel.confirmReport(report.id, "STILL_THERE"));

            Button btnCleared = new Button(requireContext());
            btnCleared.setText("Cleared");
            LinearLayout.LayoutParams clearedParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            clearedParams.leftMargin = dpToPx(8);
            btnCleared.setLayoutParams(clearedParams);
            btnCleared.setOnClickListener(v ->
                    viewModel.confirmReport(report.id, "CLEARED"));

            actions.addView(btnStillThere);
            actions.addView(btnCleared);
            card.addView(actions);

            binding.containerReports.addView(card);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}