package com.example.petcare.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.User;
import com.example.petcare.data.UserDao;
import com.example.petcare.databinding.ActivityLoginBinding;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.PasswordHasher;
import com.example.petcare.util.SessionManager;
import com.example.petcare.util.Validators;

import java.util.Arrays;
import java.util.Locale;

/**
 * Login screen. The password is hashed on a background thread and compared to
 * the stored hash; only the user id is saved in SharedPreferences on success.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Already logged in? Go straight to the pets list.
        if (SessionManager.getUserId(this) != -1) {
            openMain();
            return;
        }

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        userDao = AppDatabase.get(this).userDao();

        binding.goRegisterButton.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        binding.loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        binding.emailLayout.setError(null);
        binding.passwordLayout.setError(null);

        long lockSeconds = SessionManager.lockRemainingSeconds(this);
        if (lockSeconds > 0) {
            binding.passwordLayout.setError(getString(R.string.error_locked, lockSeconds));
            return;
        }

        final String email = textOf(binding.emailInput.getText()).toLowerCase(Locale.ROOT);
        final char[] password = rawTextOf(binding.passwordInput.getText()).toCharArray();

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
        if (!ok) {
            Arrays.fill(password, '\0');
            return;
        }

        showLoading(true);
        AppExecutors.io().execute(() -> {
            User user = userDao.findByEmail(email);
            boolean success = false;
            long userId = -1;
            if (user != null) {
                userId = user.id;
                byte[] salt = PasswordHasher.decode(user.salt);
                byte[] storedHash = PasswordHasher.decode(user.passwordHash);
                try {
                    success = PasswordHasher.verify(password, salt, user.iterations, storedHash);
                } catch (RuntimeException e) {
                    success = false;
                } finally {
                    Arrays.fill(salt, (byte) 0);
                    Arrays.fill(storedHash, (byte) 0);
                }
            }
            final boolean loginOk = success;
            final long loggedUserId = userId;
            AppExecutors.main(() -> {
                Arrays.fill(password, '\0');
                showLoading(false);
                if (loginOk) {
                    SessionManager.clearFailedAttempts(this);
                    SessionManager.saveSession(this, loggedUserId);
                    openMain();
                } else {
                    onLoginFailed();
                }
            });
        });
    }

    /** Generic message on purpose: we never reveal whether the email exists. */
    private void onLoginFailed() {
        boolean locked = SessionManager.recordFailedAttempt(this);
        if (locked) {
            binding.passwordLayout.setError(
                    getString(R.string.error_locked, SessionManager.lockRemainingSeconds(this)));
        } else {
            binding.passwordLayout.setError(getString(R.string.error_login_failed));
        }
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.loginButton.setEnabled(!loading);
        binding.goRegisterButton.setEnabled(!loading);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private static String rawTextOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    private static String textOf(CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }
}
