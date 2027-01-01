package com.umotion.app.ui.routes;

import android.os.Bundle;
import android.text.Editable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;
import com.umotion.app.databinding.FragmentRoutesBinding;
import com.umotion.app.databinding.ItemRouteOptionBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FR-07 to FR-09 places, route options, recommended route and directions. Owner: Member 3.
 */
public class RoutesFragment extends Fragment {

    /** Same order as the choices in {@link #askHowElse}. */
    private static final String[] REPLACED_MODES = {"GRAB", "CAR", "BUS", "WALK_ANYWAY"};

    private FragmentRoutesBinding binding;
    /** "I walked this route" on every card shown now. */
    private final List<Button> walkButtons = new ArrayList<>();
    private RoutesViewModel viewModel;
    private List<Place> allPlaces = Collections.emptyList();
    private PlaceBox originBox;
    private PlaceBox destinationBox;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRoutesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RoutesViewModel.class);

        setupInputs();
        observeViewModel();
        // FR-06: set when opened with "Plan trip" on the timetable (see nav_graph.xml).
        Bundle args = getArguments();
        if (args != null) {
            viewModel.startTrip(args.getString("fromPlaceId"), args.getString("toPlaceId"));
        }
        viewModel.loadPlaces();
        viewModel.refreshReports();   // back from "Report a problem": that route may be unusable now
    }

    private void setupInputs() {
        originBox = new PlaceBox(binding.tilOrigin, getViewLifecycleOwner(),
                viewModel.getSelectedOrigin(), viewModel::setOrigin);
        destinationBox = new PlaceBox(binding.tilDestination, getViewLifecycleOwner(),
                viewModel.getSelectedDestination(), viewModel::setDestination);
        binding.btnSwap.setOnClickListener(v -> {
            originBox.confirm();
            destinationBox.confirm();
            viewModel.swapPlaces();
        });
        binding.btnFindRoutes.setOnClickListener(v -> onFindRoutesClicked());
        binding.btnRetryPlaces.setOnClickListener(v -> viewModel.loadPlaces());
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progressRoutes.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            binding.btnFindRoutes.setEnabled(!isLoading);
        });

        viewModel.getPlaces().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) {
                return;
            }
            if (resource.status == Resource.Status.LOADING) {
                binding.tvPlacesStatus.setText(R.string.routes_loading_places);
                binding.tvPlacesStatus.setTextColor(resolveThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
                binding.btnRetryPlaces.setVisibility(View.GONE);
            } else if (resource.status == Resource.Status.ERROR) {
                allPlaces = Collections.emptyList();
                binding.tvPlacesStatus.setText(resource.message != null
                        ? resource.message : getString(R.string.error_generic, ""));
                binding.tvPlacesStatus.setTextColor(resolveThemeColor(androidx.appcompat.R.attr.colorError));
                binding.btnRetryPlaces.setVisibility(View.VISIBLE);
            } else if (resource.status == Resource.Status.SUCCESS) {
                allPlaces = resource.data != null ? resource.data : Collections.emptyList();
                showPlacesLoaded();
            }
        });

        viewModel.getPlanResult().observe(getViewLifecycleOwner(), this::renderPlanResult);
        viewModel.getWalkSave().observe(getViewLifecycleOwner(), this::showWalkSave);
    }

    private void showPlacesLoaded() {
        originBox.setPlaces(allPlaces);
        destinationBox.setPlaces(allPlaces);
        binding.tvPlacesStatus.setTextColor(resolveThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
        binding.tvPlacesStatus.setText(allPlaces.isEmpty() ? getString(R.string.routes_places_empty)
                : getString(R.string.routes_places_count, allPlaces.size()));
        binding.btnRetryPlaces.setVisibility(allPlaces.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void onFindRoutesClicked() {
        boolean originOk = originBox.confirm();
        boolean destinationOk = destinationBox.confirm();
        if (!originOk || !destinationOk) {
            return;
        }
        originBox.hideKeyboard();
        Place origin = viewModel.getSelectedOrigin().getValue();
        Place destination = viewModel.getSelectedDestination().getValue();
        if (origin == null || destination == null) {
            showMessage(getString(R.string.routes_error_select_both), true);
            return;
        }
        if (origin.id != null && origin.id.equals(destination.id)) {
            showMessage(getString(R.string.routes_error_same_place), true);
            return;
        }

        Integer maxMinutes = null;
        String maxText = textOf(binding.etMaxMinutes);
        if (!maxText.isEmpty()) {
            try {
                int parsed = Integer.parseInt(maxText);
                if (parsed <= 0) {
                    showMessage(getString(R.string.routes_error_invalid_minutes), true);
                    return;
                }
                maxMinutes = parsed;
            } catch (NumberFormatException e) {
                showMessage(getString(R.string.routes_error_invalid_minutes), true);
                return;
            }
        }

        viewModel.planRoutes(maxMinutes);
    }

    private void renderPlanResult(@Nullable Resource<RoutesViewModel.RoutePlanResult> resource) {
        if (resource == null) {
            return;
        }
        if (resource.status == Resource.Status.LOADING) {
            binding.progressRoutes.setVisibility(View.VISIBLE);
            binding.cardRecommended.setVisibility(View.GONE);
            binding.tvAllRoutesHeader.setVisibility(View.GONE);
            binding.containerRouteOptions.removeAllViews();
            showMessage(getString(R.string.routes_loading_routes), false);
            return;
        }

        binding.progressRoutes.setVisibility(View.GONE);

        if (resource.status == Resource.Status.ERROR) {
            binding.cardRecommended.setVisibility(View.GONE);
            binding.tvAllRoutesHeader.setVisibility(View.GONE);
            binding.containerRouteOptions.removeAllViews();
            showMessage(resource.message != null
                    ? resource.message : getString(R.string.error_generic, ""), true);
            return;
        }

        RoutesViewModel.RoutePlanResult data = resource.data;
        if (data == null || data.routes.isEmpty()) {
            binding.cardRecommended.setVisibility(View.GONE);
            binding.tvAllRoutesHeader.setVisibility(View.GONE);
            binding.containerRouteOptions.removeAllViews();
            showMessage(getString(R.string.routes_empty), false);
            return;
        }

        if (data.recommended != null) {
            binding.tvRoutesMessage.setVisibility(View.GONE);
            renderRecommendedCard(data.recommended, data.weather, data.preferences);
        } else {
            binding.cardRecommended.setVisibility(View.GONE);
            showMessage(getString(R.string.routes_no_recommended), false);
        }

        Map<String, String> hazardByRouteId = new HashMap<>();
        for (HazardReport report : data.activeReports) {
            if (report != null && report.routeId != null && !hazardByRouteId.containsKey(report.routeId)) {
                hazardByRouteId.put(report.routeId, report.type != null ? report.type : "");
            }
        }

        walkButtons.clear();
        if (data.recommended != null) {
            setupWalkButton(binding.btnRecommendedWalked, data.recommended);
            binding.btnRecommendedReport.setOnClickListener(v -> reportProblem(data.recommended));
        }
        binding.tvAllRoutesHeader.setVisibility(View.VISIBLE);
        binding.containerRouteOptions.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Route route : data.routes) {
            ItemRouteOptionBinding itemBinding = ItemRouteOptionBinding.inflate(
                    inflater, binding.containerRouteOptions, false);
            bindRouteOption(itemBinding, route, hazardByRouteId.get(route.id));
            setupWalkButton(itemBinding.btnWalked, route);
            itemBinding.btnReport.setOnClickListener(v -> reportProblem(route));
            binding.containerRouteOptions.addView(itemBinding.getRoot());
        }
        showWalkSave(viewModel.getWalkSave().getValue());
    }

    /** FR-16: opens the report form with this route filled in. */
    private void reportProblem(Route route) {
        NavController navController = NavHostFragment.findNavController(this);
        if (navController.getCurrentDestination() == null
                || navController.getCurrentDestination().getId() != R.id.routesFragment) {
            return;   // already leaving this screen (double tap)
        }
        Bundle args = new Bundle();
        args.putString("fromPlaceId", route.fromPlaceId);
        args.putString("toPlaceId", route.toPlaceId);
        args.putString("routeId", route.id);
        navController.navigate(R.id.action_routes_to_reports, args);
    }

    private void setupWalkButton(Button button, Route route) {
        walkButtons.add(button);
        button.setOnClickListener(v -> askHowElse(route));
    }

    /** FR-18: asks what the walk replaced, then saves it for My impact. */
    private void askHowElse(Route route) {
        String[] choices = {getString(R.string.routes_mode_grab), getString(R.string.routes_mode_car),
                getString(R.string.routes_mode_bus), getString(R.string.routes_mode_walk)};
        int[] picked = {choices.length - 1};   // don't claim a saved car trip unless the user says so
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.routes_walked_question)
                .setSingleChoiceItems(choices, picked[0], (dialog, which) -> picked[0] = which)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save,
                        (dialog, which) -> viewModel.saveWalk(route, REPLACED_MODES[picked[0]]))
                .show();
    }

    private void showWalkSave(@Nullable Resource<Void> state) {
        if (state != null && state.status == Resource.Status.ERROR) {
            Snackbar.make(binding.getRoot(), R.string.routes_walked_error, Snackbar.LENGTH_LONG).show();
            viewModel.walkErrorShown();   // comes back here with null, which turns the buttons on
            return;
        }
        int text = state == null ? R.string.routes_walked
                : state.status == Resource.Status.LOADING ? R.string.routes_walked_saving
                : R.string.routes_walked_saved;
        for (Button button : walkButtons) {
            button.setEnabled(state == null);
            button.setText(text);
        }
    }

    private void renderRecommendedCard(Route route, Weather weather, UserProfile.Preferences prefs) {
        binding.cardRecommended.setVisibility(View.VISIBLE);
        binding.tvRecommendedTitle.setText(RouteText.label(requireContext(), route.label));
        binding.tvRecommendedReason.setText(getRecommendationReason(weather, prefs));
        binding.tvRecommendedStats.setText(getString(
                R.string.routes_stats,
                route.minutes,
                route.distanceKm,
                route.coveredPercent,
                route.shadedPercent));

        populateSteps(binding.containerRecommendedSteps, route.steps, true);
    }

    private void bindRouteOption(ItemRouteOptionBinding itemBinding,
                                 Route route,
                                 @Nullable String hazardType) {
        itemBinding.tvRouteLabel.setText(RouteText.label(requireContext(), route.label));
        itemBinding.tvRouteStairs.setText(route.hasStairs
                ? R.string.routes_stairs_yes : R.string.routes_stairs_no);
        itemBinding.tvRouteStats.setText(getString(
                R.string.routes_stats,
                route.minutes,
                route.distanceKm,
                route.coveredPercent,
                route.shadedPercent));

        if (hazardType != null) {
            itemBinding.tvRouteHazard.setVisibility(View.VISIBLE);
            itemBinding.tvRouteHazard.setText(getString(
                    R.string.routes_hazard_warning, RouteText.hazard(requireContext(), hazardType)));
        } else {
            itemBinding.tvRouteHazard.setVisibility(View.GONE);
        }

        int stepCount = route.steps != null ? route.steps.size() : 0;
        populateSteps(itemBinding.containerSteps, route.steps, false);
        itemBinding.containerSteps.setVisibility(View.GONE);
        itemBinding.btnToggleSteps.setText(getString(R.string.routes_steps_show, stepCount));
        itemBinding.getRoot().setOnClickListener(v -> {
            boolean showing = itemBinding.containerSteps.getVisibility() == View.VISIBLE;
            if (showing) {
                itemBinding.containerSteps.setVisibility(View.GONE);
                itemBinding.btnToggleSteps.setText(getString(R.string.routes_steps_show, stepCount));
            } else {
                itemBinding.containerSteps.setVisibility(View.VISIBLE);
                itemBinding.btnToggleSteps.setText(R.string.routes_steps_hide);
            }
        });
    }

    private void populateSteps(LinearLayout container, @Nullable List<String> steps, boolean onPrimaryContainer) {
        container.removeAllViews();
        int textColor = resolveThemeColor(onPrimaryContainer
                ? com.google.android.material.R.attr.colorOnPrimaryContainer
                : com.google.android.material.R.attr.colorOnSurface);

        if (steps == null || steps.isEmpty()) {
            TextView emptyView = new TextView(requireContext());
            emptyView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
            emptyView.setTextColor(textColor);
            emptyView.setText(R.string.routes_steps_empty);
            container.addView(emptyView);
            return;
        }

        int topMargin = getResources().getDimensionPixelSize(R.dimen.space_xs);
        for (int i = 0; i < steps.size(); i++) {
            TextView stepView = new TextView(requireContext());
            stepView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
            stepView.setTextColor(textColor);
            stepView.setText(getString(R.string.routes_step_line, i + 1, steps.get(i)));
            if (i > 0) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                params.topMargin = topMargin;
                stepView.setLayoutParams(params);
            }
            container.addView(stepView);
        }
    }

    private String getRecommendationReason(Weather weather, UserProfile.Preferences prefs) {
        boolean isRain = weather.now == Weather.Condition.RAIN
                || weather.nextHour == Weather.Condition.RAIN;
        boolean isHot = weather.now == Weather.Condition.HOT
                || weather.nextHour == Weather.Condition.HOT;
        if (prefs.avoidRain && isRain) {
            return getString(R.string.routes_reason_rain);
        }
        if (prefs.avoidHeat && isHot) {
            return getString(R.string.routes_reason_heat);
        }
        return getString(R.string.routes_reason_clear);
    }

    private void showMessage(String message, boolean isError) {
        binding.tvRoutesMessage.setVisibility(View.VISIBLE);
        binding.tvRoutesMessage.setText(message);
        binding.tvRoutesMessage.setTextColor(resolveThemeColor(isError
                ? androidx.appcompat.R.attr.colorError
                : com.google.android.material.R.attr.colorOnSurfaceVariant));
    }

    private int resolveThemeColor(@AttrRes int attr) {
        TypedValue typedValue = new TypedValue();
        requireContext().getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.data;
    }

    private static String textOf(android.widget.EditText editText) {
        Editable text = editText.getText();
        return text == null ? "" : text.toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
