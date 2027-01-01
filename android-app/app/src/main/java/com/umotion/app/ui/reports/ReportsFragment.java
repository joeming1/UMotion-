package com.umotion.app.ui.reports;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.AttrRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.ReportConfirmation;
import com.umotion.app.data.model.Route;
import com.umotion.app.databinding.FragmentReportsBinding;
import com.umotion.app.databinding.ItemReportBinding;
import com.umotion.app.ui.routes.PlaceBox;
import com.umotion.app.ui.routes.RouteText;
import com.umotion.app.ui.routes.RoutesViewModel;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** FR-16 / FR-17 route problem reports. Owner: Member 6. */
public class ReportsFragment extends Fragment {

    private static final String[] REPORT_TYPES = {
            "FLOOD", "FALLEN_TREE", "BLOCKED", "SLIPPERY"
    };

    private FragmentReportsBinding binding;
    private ReportsViewModel viewModel;
    private PlaceBox fromBox;
    private PlaceBox toBox;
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

        setupForm();
        observeViewModel();

        // Set when opened with "Report a problem" on a route (see nav_graph.xml).
        Bundle args = getArguments();
        if (args != null) {
            viewModel.startReport(args.getString("fromPlaceId"), args.getString("toPlaceId"),
                    args.getString("routeId"));
        }
        viewModel.loadPlaces();
        viewModel.loadActiveReports();
    }

    private void setupForm() {
        fromBox = new PlaceBox(binding.tilFrom, getViewLifecycleOwner(),
                viewModel.getSelectedFrom(), viewModel::setFrom);
        toBox = new PlaceBox(binding.tilTo, getViewLifecycleOwner(),
                viewModel.getSelectedTo(), viewModel::setTo);

        String[] typeNames = new String[REPORT_TYPES.length];
        for (int i = 0; i < REPORT_TYPES.length; i++) {
            typeNames[i] = RouteText.hazard(requireContext(), REPORT_TYPES[i]);
        }
        binding.boxType.setSimpleItems(typeNames);
        binding.boxType.setOnItemClickListener((parent, v, position, id) -> {
            viewModel.setSelectedType(REPORT_TYPES[position]);
            binding.tilType.setErrorEnabled(false);
        });
        showType();

        binding.btnSubmitReport.setOnClickListener(v -> submit());
        binding.btnRefreshReports.setOnClickListener(v -> viewModel.loadActiveReports());
        binding.btnRetryRoutes.setOnClickListener(v -> {
            Resource<List<Place>> places = viewModel.getPlaces().getValue();
            if (places != null && places.status == Resource.Status.ERROR) {
                viewModel.loadPlaces();
            } else {
                viewModel.loadRoutes();
            }
        });
    }

    private void showType() {
        String type = viewModel.getSelectedType();
        // "false" = don't treat it as typing, which would hide the other choices.
        binding.boxType.setText(type == null ? "" : RouteText.hazard(requireContext(), type), false);
    }

    private void submit() {
        boolean fromOk = fromBox.confirm();
        boolean toOk = toBox.confirm();
        if (!fromOk || !toOk) {
            return;
        }
        Route route = viewModel.getSelectedRoute();
        String type = viewModel.getSelectedType();
        if (route == null) {
            showSubmitStatus(getString(samePlace() ? R.string.routes_error_same_place
                    : R.string.report_error_route), true);
            return;
        }
        binding.tvSubmitStatus.setVisibility(View.GONE);
        if (type == null) {
            binding.tilType.setError(getString(R.string.report_error_type));
            return;
        }
        fromBox.hideKeyboard();

        String note = String.valueOf(binding.etNote.getText()).trim();
        HazardReport report = new HazardReport();
        report.routeId = route.id;
        report.type = type;
        report.note = note.isEmpty() ? null : note;
        viewModel.submitReport(report);
    }

    private void observeViewModel() {
        viewModel.getPlaces().observe(getViewLifecycleOwner(), resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                fromBox.setPlaces(resource.data);
                toBox.setPlaces(resource.data);
            }
            showRoutes();
            showReports();
        });
        viewModel.getSelectedFrom().observe(getViewLifecycleOwner(), place -> showRoutes());
        viewModel.getSelectedTo().observe(getViewLifecycleOwner(), place -> showRoutes());
        viewModel.getRoutes().observe(getViewLifecycleOwner(), resource -> showRoutes());

        viewModel.getActiveReports().observe(getViewLifecycleOwner(), resource -> showReports());
        viewModel.getReportedRoutes().observe(getViewLifecycleOwner(), routes -> showReports());

        viewModel.getSubmitState().observe(getViewLifecycleOwner(), resource -> {
            binding.btnSubmitReport.setEnabled(
                    resource == null || resource.status != Resource.Status.LOADING);
            if (resource == null) {
                return;
            }
            if (resource.status == Resource.Status.LOADING) {
                showSubmitStatus(getString(R.string.report_submitting), false);
                return;
            }
            if (resource.status == Resource.Status.SUCCESS) {
                showSubmitStatus(getString(R.string.report_submitted), false);
                showType();
                binding.etNote.setText("");
            } else {
                showSubmitStatus(getString(R.string.report_submit_error), true);
            }
            viewModel.submitResultShown();
        });

        viewModel.getConfirmState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null || resource.status == Resource.Status.LOADING) {
                return;
            }
            Toast.makeText(requireContext(), resource.status == Resource.Status.SUCCESS
                    ? R.string.report_confirmed : R.string.report_confirm_error,
                    Toast.LENGTH_SHORT).show();
            viewModel.confirmResultShown();
        });
    }

    /** FR-16: the routes between the chosen places, or what the user has to do first. */
    private void showRoutes() {
        binding.groupRoutes.removeAllViews();
        Resource<List<Place>> places = viewModel.getPlaces().getValue();
        Resource<List<Route>> routes = viewModel.getRoutes().getValue();

        if (places == null || places.status == Resource.Status.LOADING) {
            showRouteMessage(R.string.routes_loading_places, false, false);
        } else if (places.status == Resource.Status.ERROR) {
            showRouteMessage(R.string.report_error_places, true, true);
        } else if (samePlace()) {
            showRouteMessage(R.string.routes_error_same_place, true, false);
        } else if (routes == null) {
            showRouteMessage(R.string.report_choose_places, false, false);
        } else if (routes.status == Resource.Status.LOADING) {
            showRouteMessage(R.string.report_loading_routes, false, false);
        } else if (routes.status == Resource.Status.ERROR) {
            showRouteMessage(R.string.report_error_routes, true, true);
        } else if (routes.data == null || routes.data.isEmpty()) {
            showRouteMessage(R.string.routes_empty, false, false);
        } else {
            showRouteMessage(R.string.report_which_route, false, false);
            for (Route route : routes.data) {
                addRouteChoice(route);
            }
        }
    }

    private void addRouteChoice(Route route) {
        MaterialRadioButton choice = new MaterialRadioButton(requireContext());
        choice.setId(View.generateViewId());
        choice.setSaveEnabled(false);   // the ViewModel keeps the choice
        choice.setMinHeight(getResources().getDimensionPixelSize(R.dimen.touch_target));
        choice.setText(getString(R.string.report_route_option,
                RouteText.label(requireContext(), route.label), route.minutes, route.distanceKm));
        binding.groupRoutes.addView(choice, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        choice.setChecked(route == viewModel.getSelectedRoute());
        choice.setOnClickListener(v -> {
            viewModel.setSelectedRoute(route);
            binding.tvSubmitStatus.setVisibility(View.GONE);
        });
    }

    private boolean samePlace() {
        Place from = viewModel.getSelectedFrom().getValue();
        Place to = viewModel.getSelectedTo().getValue();
        return from != null && to != null && from.id != null && from.id.equals(to.id);
    }

    private void showRouteMessage(@StringRes int text, boolean isError, boolean canRetry) {
        showText(binding.tvRouteMessage, getString(text), isError);
        binding.btnRetryRoutes.setVisibility(canRetry ? View.VISIBLE : View.GONE);
    }

    private void showSubmitStatus(String text, boolean isError) {
        showText(binding.tvSubmitStatus, text, isError);
    }

    private void showText(TextView view, String text, boolean isError) {
        @AttrRes int color = isError ? androidx.appcompat.R.attr.colorError
                : com.google.android.material.R.attr.colorOnSurfaceVariant;
        view.setText(text);
        view.setTextColor(MaterialColors.getColor(view, color));
        view.setVisibility(View.VISIBLE);
    }

    /** FR-17: active reports, with the places each route connects. */
    private void showReports() {
        Resource<List<HazardReport>> reports = viewModel.getActiveReports().getValue();
        if (reports == null) {
            return;
        }
        boolean loading = reports.status == Resource.Status.LOADING;
        binding.progressReports.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.tvReportsMessage.setVisibility(View.GONE);
            return;
        }
        binding.containerReports.removeAllViews();
        if (reports.status == Resource.Status.ERROR) {
            showText(binding.tvReportsMessage, getString(R.string.report_active_error), true);
            return;
        }
        if (reports.data == null || reports.data.isEmpty()) {
            showText(binding.tvReportsMessage, getString(R.string.report_active_empty), false);
            return;
        }
        binding.tvReportsMessage.setVisibility(View.GONE);
        for (HazardReport report : reports.data) {
            ItemReportBinding item = ItemReportBinding.inflate(
                    getLayoutInflater(), binding.containerReports, false);
            boolean hasNote = report.note != null && !report.note.trim().isEmpty();
            item.tvReportType.setText(RouteText.hazard(requireContext(), report.type));
            item.tvReportRoute.setText(describeRoute(report.routeId));
            item.tvReportNote.setVisibility(hasNote ? View.VISIBLE : View.GONE);
            item.tvReportNote.setText(report.note);
            item.tvReportExpiry.setVisibility(report.expiresAt != null ? View.VISIBLE : View.GONE);
            if (report.expiresAt != null) {
                item.tvReportExpiry.setText(getString(R.string.report_expires,
                        timeFormat.format(report.expiresAt.toDate())));
            }
            showConfirmation(item, report);
            item.btnStillThere.setOnClickListener(v -> viewModel.confirmReport(report.id, "STILL_THERE"));
            item.btnCleared.setOnClickListener(v -> viewModel.confirmReport(report.id, "CLEARED"));
            binding.containerReports.addView(item.getRoot());
        }
    }

    /** FR-17: the newest answer. A cleared report stays here, greyed, so "Still there" can undo it. */
    private void showConfirmation(ItemReportBinding item, HazardReport report) {
        ReportConfirmation latest = report.latestConfirmation;
        boolean cleared = HazardReport.isCleared(report);
        boolean show = latest != null && latest.updatedAt != null;
        item.tvReportStatus.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            item.tvReportStatus.setText(getString(
                    cleared ? R.string.report_status_cleared : R.string.report_status_still_there,
                    timeFormat.format(latest.updatedAt.toDate())));
        }
        item.btnCleared.setEnabled(!cleared);
        if (cleared) {
            item.tvReportType.setTextColor(MaterialColors.getColor(item.tvReportType,
                    com.google.android.material.R.attr.colorOnSurfaceVariant));
        }
    }

    /** E.g. "Most covered: Main Library ↔ UM Sentral Bus Hub". Routes are walked in both directions. */
    private String describeRoute(@Nullable String routeId) {
        Map<String, Route> routes = viewModel.getReportedRoutes().getValue();
        Resource<List<Place>> places = viewModel.getPlaces().getValue();
        Route route = routes == null ? null : routes.get(routeId);
        if (route == null) {
            boolean stillLoading = routeId != null && !routeId.contains("/")
                    && routes != null && !routes.containsKey(routeId);
            return getString(stillLoading ? R.string.report_loading_routes
                    : R.string.report_active_route_unknown);
        }
        List<Place> loaded = places == null ? null : places.data;
        return getString(R.string.report_active_route, RouteText.label(requireContext(), route.label),
                placeName(loaded, route.fromPlaceId), placeName(loaded, route.toPlaceId));
    }

    private static String placeName(@Nullable List<Place> places, String placeId) {
        Place place = RoutesViewModel.placeWithId(places, placeId);
        return place == null ? placeId : RoutesViewModel.displayName(place);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
