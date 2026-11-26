package com.example.petcare.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.R;
import com.example.petcare.databinding.ActivityRegisterBinding;
import com.example.petcare.util.Validators;
import com.google.android.material.snackbar.Snackbar;

import java.util.Arrays;

/**
 * Registration screen: name, email and password with clear error messages.
 */
public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.goLoginButton.setOnClickListener(v -> finish());
        binding.registerButton.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        binding.nameLayout.setError(null);
        binding.emailLayout.setError(null);
        binding.passwordLayout.setError(null);

        String name = textOf(binding.nameInput.getText());
        String email = textOf(binding.emailInput.getText());
        char[] password = rawTextOf(binding.passwordInput.getText()).toCharArray();

        boolean ok = true;
        if (name.isEmpty()) {
            binding.nameLayout.setError(getString(R.string.error_required));
            ok = false;
        }
        if (email.isEmpty()) {
            binding.emailLayout.setError(getString(R.string.error_required));
            ok = false;
        } else if (!Validators.isValidEmail(email)) {
            binding.emailLayout.setError(getString(R.string.error_email_invalid));
            ok = false;
        }
        int passwordError = Validators.passwordError(password);
        if (passwordError != 0) {
            binding.passwordLayout.setError(getString(passwordError));
            ok = false;
        }
        Arrays.fill(password, '\0');

        if (!ok) {
            return;
        }

        showLoading(true);
        // Account creation with Room + PasswordHasher is added at the next step.
        binding.getRoot().postDelayed(() -> {
            showLoading(false);
            Snackbar.make(binding.getRoot(), R.string.login_coming_soon, Snackbar.LENGTH_LONG).show();
        }, 600);
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.registerButton.setEnabled(!loading);
    }

    private static String rawTextOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    private static String textOf(CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }
}
