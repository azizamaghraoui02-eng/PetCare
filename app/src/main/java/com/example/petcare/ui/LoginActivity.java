package com.example.petcare.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.R;
import com.example.petcare.databinding.ActivityLoginBinding;
import com.example.petcare.util.Validators;
import com.google.android.material.snackbar.Snackbar;

import java.util.Arrays;

/**
 * Login screen: email + password, with inline validation.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.goRegisterButton.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        binding.loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        binding.emailLayout.setError(null);
        binding.passwordLayout.setError(null);

        String email = textOf(binding.emailInput.getText());
        char[] password = rawTextOf(binding.passwordInput.getText()).toCharArray();

        boolean ok = true;
        if (email.isEmpty()) {
            binding.emailLayout.setError(getString(R.string.error_required));
            ok = false;
        } else if (!Validators.isValidEmail(email)) {
            binding.emailLayout.setError(getString(R.string.error_email_invalid));
            ok = false;
        }
        if (password.length == 0) {
            binding.passwordLayout.setError(getString(R.string.error_required));
            ok = false;
        }
        Arrays.fill(password, '\0');

        if (!ok) {
            return;
        }

        showLoading(true);
        // The Room database and PasswordHasher are plugged in at the next step.
        binding.getRoot().postDelayed(() -> {
            showLoading(false);
            Snackbar.make(binding.getRoot(), R.string.login_coming_soon, Snackbar.LENGTH_LONG).show();
        }, 600);
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.loginButton.setEnabled(!loading);
    }

    private static String rawTextOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    private static String textOf(CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }
}
