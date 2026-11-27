package com.example.petcare.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Pet;
import com.example.petcare.data.PetDao;
import com.example.petcare.data.User;
import com.example.petcare.data.UserDao;
import com.example.petcare.databinding.ActivityMainBinding;
import com.example.petcare.ui.adapter.PetAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.PhotoUtils;
import com.example.petcare.util.Reminders;
import com.example.petcare.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.Locale;

/**
 * Home screen: the pets of the logged-in user in a 2-column card grid.
 * Long press on a card offers deletion (records are removed by the CASCADE).
 */
public class MainActivity extends AppCompatActivity implements PetAdapter.Listener {

    private ActivityMainBinding binding;
    private PetAdapter adapter;
    private PetDao petDao;
    private UserDao userDao;
    private long userId;

    /** Android 13+ asks the user before an app may post notifications. */
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            Reminders.checkNow(this);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        userId = SessionManager.getUserId(this);
        if (userId == -1) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        AppDatabase db = AppDatabase.get(this);
        petDao = db.petDao();
        userDao = db.userDao();
        adapter = new PetAdapter(this);
        binding.petsRecycler.setAdapter(adapter);
        binding.addPetFab.setOnClickListener(v ->
                startActivity(new Intent(this, AddEditPetActivity.class)));
        binding.moonToggle.setOnClickListener(v -> toggleTheme());
        binding.avatarButton.setOnClickListener(v -> showAvatarMenu());

        requestNotifications();
    }

    private void requestNotifications() {
        boolean needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
        if (needsPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPets();
        loadAvatar();
        // Check for due reminders every time the home screen is shown.
        Reminders.checkNow(this);
    }

    /** The crescent moon flips between night and light mode. */
    private void toggleTheme() {
        int newMode = isNightMode()
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        SessionManager.saveThemeMode(this, newMode);
        AppCompatDelegate.setDefaultNightMode(newMode);
    }

    private boolean isNightMode() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /** The avatar opens a small menu: see the profile or log out. */
    private void showAvatarMenu() {
        PopupMenu popup = new PopupMenu(this, binding.avatarButton);
        popup.getMenuInflater().inflate(R.menu.menu_avatar, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            } else if (item.getItemId() == R.id.action_logout) {
                confirmLogout();
                return true;
            }
            return false;
        });
        popup.show();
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
        finish();
    }

    /** Shows the first letter of the account name inside the round avatar. */
    private void loadAvatar() {
        AppExecutors.io().execute(() -> {
            User user = userDao.findById(userId);
            String name = user == null ? "" : user.name.trim();
            String initial = name.isEmpty()
                    ? "?"
                    : name.substring(0, 1).toUpperCase(Locale.ROOT);
            AppExecutors.main(() -> binding.avatarButton.setText(initial));
        });
    }

    private void loadPets() {
        AppExecutors.io().execute(() -> {
            List<Pet> pets = petDao.findByUser(userId);
            AppExecutors.main(() -> {
                adapter.submitList(pets);
                boolean empty = pets.isEmpty();
                binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.petsRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    @Override
    public void onPetClick(Pet pet) {
        Intent intent = new Intent(this, PetDetailsActivity.class);
        intent.putExtra(PetDetailsActivity.EXTRA_PET_ID, pet.id);
        startActivity(intent);
    }

    @Override
    public void onPetLongClick(Pet pet) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_pet_title)
                .setMessage(R.string.delete_pet_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deletePet(pet))
                .show();
    }

    private void deletePet(Pet pet) {
        AppExecutors.io().execute(() -> {
            petDao.delete(pet);
            PhotoUtils.delete(pet.photoPath);
            AppExecutors.main(() -> {
                Snackbar.make(binding.getRoot(), R.string.pet_deleted, Snackbar.LENGTH_SHORT).show();
                loadPets();
            });
        });
    }
}
