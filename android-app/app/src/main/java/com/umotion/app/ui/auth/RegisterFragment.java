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
import com.umotion.app.databinding.FragmentRegisterBinding;

/**
 * FR-01. Owner: Member 1.
 */
public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private AuthViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.btnRegister.setOnClickListener(v -> {
            String firstName = text(binding.etFirstName);
            String lastName = text(binding.etLastName);
            String email = text(binding.etEmail);
            String password = binding.etPassword.getText() == null
                    ? "" : binding.etPassword.getText().toString();
            String faculty = text(binding.etFaculty);
            String college = text(binding.etResidentialCollege);

            if (firstName.isEmpty() || lastName.isEmpty()) {
                Snackbar.make(view, R.string.error_first_last_name_required,
                        Snackbar.LENGTH_LONG).show();
                return;
            }
            viewModel.register(email, password, firstName, lastName, faculty, college);
        });

        viewModel.getAuthState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnRegister.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                NavHostFragment.findNavController(this).navigate(R.id.action_register_to_home);
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                                ? getString(R.string.error_generic, "")
                                : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });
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
