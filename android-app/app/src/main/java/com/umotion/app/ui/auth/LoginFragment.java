package com.umotion.app.ui.auth;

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
import com.umotion.app.databinding.FragmentLoginBinding;

/** FR-02. Owner: Member 1. */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Already signed in (session persists across restarts): skip login.
        if (viewModel.isSignedIn()) {
            goHome();
            return;
        }

        binding.btnLogin.setOnClickListener(v -> viewModel.login(
                text(binding.etEmail), text(binding.etPassword)));
        binding.btnGoRegister.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_login_to_register));

        viewModel.getAuthState().observe(getViewLifecycleOwner(), state -> {
            binding.progress.setVisibility(
                    state.status == Resource.Status.LOADING ? View.VISIBLE : View.GONE);
            if (state.status == Resource.Status.SUCCESS) {
                goHome();
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, getString(R.string.error_generic, state.message),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void goHome() {
        NavHostFragment.findNavController(this).navigate(R.id.action_login_to_home);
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
