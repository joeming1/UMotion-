package com.umotion.app.ui.impact;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.repository.TripRepository;
import com.umotion.app.data.repository.TripRepository.ImpactSummary;
import com.umotion.app.databinding.FragmentImpactBinding;

import java.util.Locale;

/** FR-18 my impact. Owner: Member 6. */
public class ImpactFragment extends Fragment {

    private FragmentImpactBinding binding;
    private ImpactViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentImpactBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ImpactViewModel.class);

        binding.btnRefreshImpact.setOnClickListener(v -> viewModel.loadImpactSummary());

        observeViewModel();
        viewModel.loadImpactSummary();
    }

    private void observeViewModel() {
        viewModel.getImpactSummary().observe(getViewLifecycleOwner(), resource -> {
            if (binding == null || resource == null) return;

            if (resource.status == Resource.Status.LOADING) {
                binding.progressImpact.setVisibility(View.VISIBLE);
                binding.tvImpactMessage.setVisibility(View.GONE);
                return;
            }

            binding.progressImpact.setVisibility(View.GONE);

            if (resource.status == Resource.Status.ERROR) {
                binding.tvImpactMessage.setVisibility(View.VISIBLE);
                binding.tvImpactMessage.setText(
                        resource.message != null ? resource.message : "Failed to load impact summary.");
                return;
            }

            ImpactSummary summary = resource.data != null ? resource.data : new ImpactSummary();
            binding.tvImpactMessage.setVisibility(summary.walkingTrips == 0 ? View.VISIBLE : View.GONE);
            binding.tvImpactMessage.setText(R.string.impact_empty);
            binding.cardCo2.setVisibility(TripRepository.HAS_CO2_FACTOR ? View.VISIBLE : View.GONE);
            binding.tvWalkingTrips.setText(String.valueOf(summary.walkingTrips));
            binding.tvKmWalked.setText(String.format(Locale.getDefault(), "%.2f km", summary.kmWalked));
            binding.tvDryTrips.setText(String.valueOf(summary.dryTripsInRain));
            binding.tvMotorisedReplaced.setText(String.valueOf(summary.motorisedTripsReplaced));
            binding.tvEstimatedCo2.setText(String.format(Locale.getDefault(), "%.2f kg", summary.estimatedCo2Kg));
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}