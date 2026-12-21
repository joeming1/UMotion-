package com.umotion.app.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.databinding.FragmentProfileBinding;

/**
 * FR-03 profile, walking preferences and home place. Owner: Member 1.
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        binding.btnSave.setOnClickListener(v -> viewModel.saveProfile(
                text(binding.etDisplayName),
                text(binding.etFaculty),
                text(binding.etResidentialCollege),
                text(binding.etHomePlaceId),
                binding.switchAvoidRain.isChecked(),
                binding.switchAvoidHeat.isChecked(),
                binding.switchAvoidStairs.isChecked()));

        binding.btnLogout.setOnClickListener(v -> {
            viewModel.logout();
            NavHostFragment.findNavController(this).navigate(R.id.action_global_login);
        });

        viewModel.getProfileState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnSave.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS && state.data != null) {
                bindProfile(state.data);
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, getString(R.string.error_generic, state.message),
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.getSaveState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnSave.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                Snackbar.make(view, R.string.msg_profile_saved, Snackbar.LENGTH_SHORT).show();
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, getString(R.string.error_generic, state.message),
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.loadProfile();
    }

    private void bindProfile(@NonNull UserProfile profile) {
        binding.tvEmail.setText(profile.email == null ? "" : profile.email);
        binding.etDisplayName.setText(profile.displayName == null ? "" : profile.displayName);
        binding.etFaculty.setText(profile.faculty == null ? "" : profile.faculty);
        binding.etResidentialCollege.setText(
                profile.residentialCollege == null ? "" : profile.residentialCollege);
        binding.etHomePlaceId.setText(profile.homePlaceId == null ? "" : profile.homePlaceId);
        if (profile.preferences != null) {
            binding.switchAvoidRain.setChecked(profile.preferences.avoidRain);
            binding.switchAvoidHeat.setChecked(profile.preferences.avoidHeat);
            binding.switchAvoidStairs.setChecked(profile.preferences.avoidStairs);
        }
    }

    private static String text(com.google.android.material.textfield.TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
