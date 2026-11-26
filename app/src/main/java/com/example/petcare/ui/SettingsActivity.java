package com.example.petcare.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.NotificationManagerCompat;

import com.example.petcare.R;
import com.example.petcare.databinding.ActivitySettingsBinding;
import com.example.petcare.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Appearance choice (Light / Dark / Follow system) and logout.
 * The choice is saved in SharedPreferences and applied immediately with
 * AppCompatDelegate.setDefaultNightMode, which recreates open screens.
 */
public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        int mode = SessionManager.getThemeMode(this);
        binding.themeGroup.check(mode == AppCompatDelegate.MODE_NIGHT_NO ? R.id.themeLight
                : mode == AppCompatDelegate.MODE_NIGHT_YES ? R.id.themeDark
                : R.id.themeSystem);

        binding.themeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            int newMode = checkedId == R.id.themeLight ? AppCompatDelegate.MODE_NIGHT_NO
                    : checkedId == R.id.themeDark ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            SessionManager.saveThemeMode(this, newMode);
            AppCompatDelegate.setDefaultNightMode(newMode);
        });

        binding.logoutButton.setOnClickListener(v -> confirmLogout());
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
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
