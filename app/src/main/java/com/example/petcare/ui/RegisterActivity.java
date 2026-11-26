package com.example.petcare.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.User;
import com.example.petcare.data.UserDao;
import com.example.petcare.databinding.ActivityRegisterBinding;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.PasswordHasher;
import com.example.petcare.util.SessionManager;
import com.example.petcare.util.Validators;
import com.google.android.material.snackbar.Snackbar;

import java.util.Arrays;
import java.util.Locale;

/**
 * Registration screen. A new random salt is generated, the password is hashed
 * on a background thread, then the account is saved in Room.
 */
public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        userDao = AppDatabase.get(this).userDao();

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.goLoginButton.setOnClickListener(v -> finish());
        binding.registerButton.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        binding.nameLayout.setError(null);
        binding.emailLayout.setError(null);
        binding.passwordLayout.setError(null);

        final String name = textOf(binding.nameInput.getText());
        final String email = textOf(binding.emailInput.getText()).toLowerCase(Locale.ROOT);
        final char[] password = rawTextOf(binding.passwordInput.getText()).toCharArray();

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
        if (!ok) {
            Arrays.fill(password, '\0');
            return;
        }

        showLoading(true);
        AppExecutors.io().execute(() -> {
            boolean emailTaken = userDao.countByEmail(email) > 0;
            boolean failed = false;
            long newUserId = -1;
            if (!emailTaken) {
                byte[] hash = null;
                try {
                    byte[] salt = PasswordHasher.newSalt();
                    hash = PasswordHasher.hash(password, salt, PasswordHasher.ITERATIONS);
                    User user = new User(
                            name,
                            email,
                            PasswordHasher.encode(salt),
                            PasswordHasher.encode(hash),
                            PasswordHasher.ITERATIONS,
                            System.currentTimeMillis());
                    newUserId = userDao.insert(user);
                } catch (RuntimeException e) {
                    failed = true;
                } finally {
                    if (hash != null) {
                        Arrays.fill(hash, (byte) 0);
                    }
                }
            }
            final boolean taken = emailTaken;
            final boolean error = failed;
            final long userId = newUserId;

            AppExecutors.main(() -> {
                Arrays.fill(password, '\0');
                showLoading(false);
                if (taken) {
                    binding.emailLayout.setError(getString(R.string.error_email_used));
                } else if (error || userId == -1) {
                    Snackbar.make(binding.getRoot(), R.string.error_generic, Snackbar.LENGTH_LONG).show();
                } else {
                    // Keep the user logged in: only the id is stored.
                    SessionManager.saveSession(this, userId);
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                }
            });
        });
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.registerButton.setEnabled(!loading);
        binding.goLoginButton.setEnabled(!loading);
    }

    private static String rawTextOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    private static String textOf(CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }
}
