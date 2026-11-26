package com.example.petcare.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Pet;
import com.example.petcare.data.PetDao;
import com.example.petcare.databinding.ActivityMainBinding;
import com.example.petcare.ui.adapter.PetAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.PhotoUtils;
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
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPets();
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
        // Temporary: the details screen arrives in the next step.
        Intent intent = new Intent(this, AddEditPetActivity.class);
        intent.putExtra(AddEditPetActivity.EXTRA_PET_ID, pet.id);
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
