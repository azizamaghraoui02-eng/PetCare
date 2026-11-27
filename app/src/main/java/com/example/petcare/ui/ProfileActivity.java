package com.example.petcare.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.User;
import com.example.petcare.data.UserDao;
import com.example.petcare.databinding.ActivityProfileBinding;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.PasswordHasher;
import com.example.petcare.util.SessionManager;
import com.example.petcare.util.Validators;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Arrays;
import java.util.Locale;

/**
 * Shows the logged-in account: the round avatar with the first letter of the
 * name, an editable name and email, and the logout button.
 * Room queries run on the background executor; the session only holds the id.
 */
public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private UserDao userDao;
    private long userId;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        userId = SessionManager.getUserId(this);
        if (userId == -1) {
            openLogin();
            return;
        }

        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        userDao = AppDatabase.get(this).userDao();

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.saveButton.setOnClickListener(v -> attemptSave());
        binding.changePasswordButton.setOnClickListener(v -> attemptPasswordChange());
        binding.logoutButton.setOnClickListener(v -> confirmLogout());

        loadUser();
    }

    private void loadUser() {
        AppExecutors.io().execute(() -> {
            User loaded = userDao.findById(userId);
            AppExecutors.main(() -> {
                if (loaded == null) {
                    SessionManager.logout(this);
                    openLogin();
                    return;
                }
                user = loaded;
                binding.nameInput.setText(loaded.name);
                binding.emailInput.setText(loaded.email);
                binding.avatarInitial.setText(initialOf(loaded.name));
            });
        });
    }

    private void attemptSave() {
        if (user == null) {
            return;
        }
        binding.nameLayout.setError(null);
        binding.emailLayout.setError(null);

        final String name = textOf(binding.nameInput.getText());
        final String email = textOf(binding.emailInput.getText()).toLowerCase(Locale.ROOT);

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
        if (!ok) {
            return;
        }

        showAccountLoading(true);
        AppExecutors.io().execute(() -> {
            boolean emailTaken = userDao.countByEmailExcept(email, userId) > 0;
            boolean updated = false;
            if (!emailTaken) {
                try {
                    updated = userDao.updateProfile(userId, name, email) > 0;
                } catch (RuntimeException e) {
                    updated = false;
                }
            }
            final boolean taken = emailTaken;
            final boolean saved = updated;
            AppExecutors.main(() -> {
                showAccountLoading(false);
                if (taken) {
                    binding.emailLayout.setError(getString(R.string.error_email_used));
                } else if (!saved) {
                    Snackbar.make(binding.getRoot(), R.string.error_generic, Snackbar.LENGTH_LONG).show();
                } else {
                    user.name = name;
                    user.email = email;
                    binding.avatarInitial.setText(initialOf(name));
                    Snackbar.make(binding.getRoot(), R.string.profile_saved, Snackbar.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void attemptPasswordChange() {
        if (user == null) {
            return;
        }
        binding.currentPasswordLayout.setError(null);
        binding.newPasswordLayout.setError(null);

        final char[] current = rawTextOf(binding.currentPasswordInput.getText()).toCharArray();
        final char[] newPassword = rawTextOf(binding.newPasswordInput.getText()).toCharArray();

        boolean ok = true;
        if (current.length == 0) {
            binding.currentPasswordLayout.setError(getString(R.string.error_required));
            ok = false;
        }
        int passwordError = Validators.passwordError(newPassword);
        if (passwordError != 0) {
            binding.newPasswordLayout.setError(getString(passwordError));
            ok = false;
        }
        if (!ok) {
            Arrays.fill(current, '\0');
            Arrays.fill(newPassword, '\0');
            return;
        }

        showPasswordLoading(true);
        AppExecutors.io().execute(() -> {
            // 1) Check the current password against the stored salt and hash.
            boolean currentOk = false;
            User fresh = userDao.findById(userId);
            if (fresh != null) {
                byte[] salt = PasswordHasher.decode(fresh.salt);
                byte[] storedHash = PasswordHasher.decode(fresh.passwordHash);
                try {
                    currentOk = PasswordHasher.verify(current, salt, fresh.iterations, storedHash);
                } catch (RuntimeException e) {
                    currentOk = false;
                } finally {
                    Arrays.fill(salt, (byte) 0);
                    Arrays.fill(storedHash, (byte) 0);
                }
            }

            // 2) Hash the new password with a fresh salt and save it.
            boolean changed = false;
            if (currentOk) {
                byte[] newSalt = null;
                byte[] newHash = null;
                try {
                    newSalt = PasswordHasher.newSalt();
                    newHash = PasswordHasher.hash(newPassword, newSalt, PasswordHasher.ITERATIONS);
                    changed = userDao.updatePassword(userId,
                            PasswordHasher.encode(newSalt),
                            PasswordHasher.encode(newHash),
                            PasswordHasher.ITERATIONS) > 0;
                } catch (RuntimeException e) {
                    changed = false;
                } finally {
                    if (newSalt != null) {
                        Arrays.fill(newSalt, (byte) 0);
                    }
                    if (newHash != null) {
                        Arrays.fill(newHash, (byte) 0);
                    }
                }
            }
            final boolean verified = currentOk;
            final boolean saved = changed;

            AppExecutors.main(() -> {
                Arrays.fill(current, '\0');
                Arrays.fill(newPassword, '\0');
                showPasswordLoading(false);
                binding.currentPasswordInput.setText("");
                binding.newPasswordInput.setText("");
                if (!verified) {
                    binding.currentPasswordLayout.setError(getString(R.string.error_current_password));
                } else if (!saved) {
                    Snackbar.make(binding.getRoot(), R.string.error_generic, Snackbar.LENGTH_LONG).show();
                } else {
                    Snackbar.make(binding.getRoot(), R.string.password_changed, Snackbar.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_logout, (dialog, which) -> logout())
                .show();
    }

    private void logout() {
        SessionManager.logout(this);
        NotificationManagerCompat.from(this).cancelAll();
        openLogin();
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showAccountLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        setInputsEnabled(!loading);
    }

    private void showPasswordLoading(boolean loading) {
        binding.passwordProgressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        setInputsEnabled(!loading);
    }

    private void setInputsEnabled(boolean enabled) {
        binding.saveButton.setEnabled(enabled);
        binding.changePasswordButton.setEnabled(enabled);
        binding.logoutButton.setEnabled(enabled);
    }

    private static String textOf(CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }

    private static String rawTextOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    private static String initialOf(String name) {
        String trimmed = name == null ? "" : name.trim();
        return trimmed.isEmpty() ? "?" : trimmed.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}