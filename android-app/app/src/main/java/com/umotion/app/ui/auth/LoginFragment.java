package com.umotion.app.ui.auth;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.snackbar.Snackbar;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.databinding.FragmentLoginBinding;

/** FR-02. Owner: Member 1. */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;
    private CredentialManager credentialManager;
    private CancellationSignal googleSignInCancellation;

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
        credentialManager = CredentialManager.create(requireContext());

        viewModel.getProfileCompleteState().observe(getViewLifecycleOwner(), complete -> {
            if (Boolean.TRUE.equals(complete)) {
                goHome();
            } else {
                goCompleteProfile();
            }
        });

        // Already signed in (session persists across restarts): check if profile is complete.
        if (viewModel.isSignedIn()) {
            binding.progress.setVisibility(View.VISIBLE);
            viewModel.checkProfileComplete();
            return;
        }

        binding.btnForgotPassword.setOnClickListener(v -> viewModel.resetPassword(
                text(binding.etEmail)));
        binding.btnLogin.setOnClickListener(v -> viewModel.login(
                text(binding.etEmail), text(binding.etPassword)));
        binding.btnGoogleLogin.setOnClickListener(v -> startGoogleSignIn(view));
        binding.btnGoRegister.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_login_to_register));

        viewModel.getAuthState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnLogin.setEnabled(!loading);
            binding.btnGoogleLogin.setEnabled(!loading);
            binding.btnForgotPassword.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                binding.progress.setVisibility(View.VISIBLE);
                viewModel.checkProfileComplete();
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                        ? getString(R.string.error_generic, "")
                        : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.getResetPasswordState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnForgotPassword.setEnabled(!loading);
            if (state.status == Resource.Status.SUCCESS) {
                Snackbar.make(view, R.string.msg_reset_email_sent, Snackbar.LENGTH_LONG).show();
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                        ? getString(R.string.error_generic, "")
                        : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void startGoogleSignIn(@NonNull View view) {
        int webClientIdRes = getResources().getIdentifier(
                "default_web_client_id", "string", requireContext().getPackageName());
        if (webClientIdRes == 0) {
            Snackbar.make(view, R.string.error_google_not_configured,
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        String webClientId = getString(webClientIdRes);
        GetSignInWithGoogleOption googleSignInOption = new GetSignInWithGoogleOption.Builder(webClientId)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleSignInOption)
                .build();

        if (googleSignInCancellation != null) {
            googleSignInCancellation.cancel();
        }
        googleSignInCancellation = new CancellationSignal();

        credentialManager.getCredentialAsync(
                requireContext(),
                request,
                googleSignInCancellation,
                ContextCompat.getMainExecutor(requireContext()),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        if (binding == null) {
                            return;
                        }
                        Credential credential = response.getCredential();
                        if (credential instanceof CustomCredential
                                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                        .equals(credential.getType())) {
                            try {
                                GoogleIdTokenCredential googleCredential = GoogleIdTokenCredential
                                        .createFrom(credential.getData());
                                viewModel.signInWithGoogle(
                                        googleCredential.getIdToken(),
                                        googleCredential.getId());
                            } catch (Exception e) {
                                Snackbar.make(view,
                                        getString(R.string.error_generic, e.getMessage()),
                                        Snackbar.LENGTH_LONG).show();
                            }
                        } else {
                            Snackbar.make(view,
                                    getString(R.string.error_generic, "Unexpected credential type"),
                                    Snackbar.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (binding == null) {
                            return;
                        }
                        if (e instanceof GetCredentialCancellationException) {
                            Snackbar.make(view, R.string.error_google_cancelled,
                                    Snackbar.LENGTH_SHORT).show();
                        } else {
                            Snackbar.make(view,
                                    getString(R.string.error_generic, e.getMessage()),
                                    Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void goHome() {
        NavHostFragment.findNavController(this).navigate(R.id.action_login_to_home);
    }

    private void goCompleteProfile() {
        Bundle args = new Bundle();
        args.putBoolean("setupRequired", true);
        NavHostFragment.findNavController(this).navigate(R.id.action_login_to_profile, args);
    }

    private static String text(com.google.android.material.textfield.TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (googleSignInCancellation != null) {
            googleSignInCancellation.cancel();
            googleSignInCancellation = null;
        }
        binding = null;
    }
}
