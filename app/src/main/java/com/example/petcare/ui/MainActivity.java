package com.example.petcare.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Pet;
import com.example.petcare.data.PetDao;
import com.example.petcare.databinding.ActivityMainBinding;
import com.example.petcare.ui.adapter.PetAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.PhotoUtils;
import com.example.petcare.util.Reminders;
import com.example.petcare.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Home screen: the pets of the logged-in user in a 2-column card grid.
 * Long press on a card offers deletion (records are removed by the CASCADE).
 */
public class MainActivity extends AppCompatActivity implements PetAdapter.Listener {

    private ActivityMainBinding binding;
    private PetAdapter adapter;
    private PetDao petDao;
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

        petDao = AppDatabase.get(this).petDao();
        adapter = new PetAdapter(this);
        binding.petsRecycler.setAdapter(adapter);
        binding.addPetFab.setOnClickListener(v ->
                startActivity(new Intent(this, AddEditPetActivity.class)));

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
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPets();
        // Check for due reminders every time the home screen is shown.
        Reminders.checkNow(this);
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
