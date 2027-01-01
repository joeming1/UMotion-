package com.umotion.app.ui.profile;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.databinding.FragmentProfileBinding;
import com.umotion.app.ui.ThemeSetting;

/**
 * FR-03 profile, walking preferences and password management. Owner: Member 1.
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private boolean setupRequired;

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
        setupRequired = getArguments() != null && getArguments().getBoolean("setupRequired", false);

        if (setupRequired) {
            binding.tvSetupNotice.setVisibility(View.VISIBLE);
            requireActivity().getOnBackPressedDispatcher().addCallback(
                    getViewLifecycleOwner(),
                    new OnBackPressedCallback(true) {
                        @Override
                        public void handleOnBackPressed() {
                            Snackbar.make(view, R.string.msg_complete_profile_first,
                                    Snackbar.LENGTH_SHORT).show();
                        }
                    });
        }

        binding.btnSave.setOnClickListener(v -> viewModel.saveProfile(
                text(binding.etFirstName),
                text(binding.etLastName),
                text(binding.etFaculty),
                text(binding.etResidentialCollege),
                binding.switchAvoidRain.isChecked(),
                binding.switchAvoidHeat.isChecked(),
                binding.switchAvoidStairs.isChecked()));

        setupTheme();
        binding.btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        binding.btnResetPassword.setOnClickListener(v -> viewModel.sendPasswordResetEmail());

        binding.btnLogout.setOnClickListener(v -> {
            viewModel.logout();
            NavHostFragment.findNavController(this).navigate(R.id.action_global_login);
        });

        viewModel.getProfileState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnSave.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS && state.data != null) {
                binding.tvEmail.setText(state.data.email == null ? "" : state.data.email);
                // Redrawn (theme change, rotation): Android puts back what the user had typed.
                if (savedInstanceState == null || !viewModel.isFormFilled()) {
                    bindProfile(state.data);
                    viewModel.setFormFilled();
                }
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, getString(R.string.error_generic, state.message),
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.getSaveState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) {
                return;   // cleared, see clearShownResults
            }
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnSave.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                Snackbar.make(view, R.string.msg_profile_saved, Snackbar.LENGTH_SHORT).show();
                if (setupRequired) {
                    NavHostFragment.findNavController(this).navigate(R.id.action_profile_to_home);
                }
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                                ? getString(R.string.error_generic, "")
                                : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.getChangePasswordState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) {
                return;   // cleared, see clearShownResults
            }
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnChangePassword.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                Snackbar.make(view, R.string.msg_password_changed, Snackbar.LENGTH_LONG).show();
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                                ? getString(R.string.error_generic, "")
                                : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.getResetPasswordState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) {
                return;   // cleared, see clearShownResults
            }
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnResetPassword.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                Snackbar.make(view, R.string.msg_reset_email_sent, Snackbar.LENGTH_LONG).show();
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                                ? getString(R.string.error_generic, "")
                                : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.loadProfile();
    }

    /** Applies straight away, without Save: it belongs to this phone, not to the profile. */
    private void setupTheme() {
        ThemeSetting saved = ThemeSetting.saved(requireContext());
        binding.groupTheme.check(saved == ThemeSetting.LIGHT ? R.id.btn_theme_light
                : saved == ThemeSetting.DARK ? R.id.btn_theme_dark : R.id.btn_theme_system);
        binding.groupTheme.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            ThemeSetting chosen = checkedId == R.id.btn_theme_light ? ThemeSetting.LIGHT
                    : checkedId == R.id.btn_theme_dark ? ThemeSetting.DARK : ThemeSetting.SYSTEM;
            if (isChecked && chosen != ThemeSetting.saved(requireContext())) {
                viewModel.clearShownResults();
                chosen.choose(requireContext());
            }
        });
    }

    private void showChangePasswordDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = getResources().getDimensionPixelSize(R.dimen.space_m);
        container.setPadding(padding, padding / 2, padding, 0);

        TextInputLayout currentLayout = new TextInputLayout(requireContext());
        currentLayout.setHint(getString(R.string.hint_current_password));
        TextInputEditText etCurrent = new TextInputEditText(requireContext());
        etCurrent.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        currentLayout.addView(etCurrent);

        TextInputLayout newLayout = new TextInputLayout(requireContext());
        newLayout.setHint(getString(R.string.hint_new_password));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = padding / 2;
        newLayout.setLayoutParams(params);
        TextInputEditText etNew = new TextInputEditText(requireContext());
        etNew.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        newLayout.addView(etNew);

        container.addView(currentLayout);
        container.addView(newLayout);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.action_change_password)
                .setView(container)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_change_password, (dialog, which) -> {
                    String current = etCurrent.getText() == null
                            ? "" : etCurrent.getText().toString();
                    String updated = etNew.getText() == null
                            ? "" : etNew.getText().toString();
                    viewModel.changePassword(current, updated);
                })
                .show();
    }

    private void bindProfile(@NonNull UserProfile profile) {
        binding.etFirstName.setText(profile.firstName == null ? "" : profile.firstName);
        binding.etLastName.setText(profile.lastName == null ? "" : profile.lastName);
        binding.etFaculty.setText(profile.faculty == null ? "" : profile.faculty);
        binding.etResidentialCollege.setText(
                profile.residentialCollege == null ? "" : profile.residentialCollege);
        if (profile.preferences != null) {
            binding.switchAvoidRain.setChecked(profile.preferences.avoidRain);
            binding.switchAvoidHeat.setChecked(profile.preferences.avoidHeat);
            binding.switchAvoidStairs.setChecked(profile.preferences.avoidStairs);
        }
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
