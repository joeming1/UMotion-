package com.umotion.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.umotion.app.R;
import com.umotion.app.databinding.FragmentHomeBinding;

/**
 * FR-10 Home dashboard. Owner: Member 4.
 * TODO (Member 4): weather card (rain / feels-like temperature) and next-trip card
 *  (next class, leave time, recommended route).
 */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        binding.btnProfile.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_profile));
        binding.btnAlertSettings.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_alertSettings));
        binding.btnImpact.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_impact));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
