package com.example.petcare.ui;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Pet;
import com.example.petcare.data.PetDao;
import com.example.petcare.databinding.ActivityAddEditPetBinding;
import com.example.petcare.net.ApiClient;
import com.example.petcare.net.DogBreed;
import com.example.petcare.net.DogBreedsResponse;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.DateUtils;
import com.example.petcare.util.DogBreedCache;
import com.example.petcare.util.PetUtils;
import com.example.petcare.util.PhotoUtils;
import com.example.petcare.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * One form used both to add a new pet and to edit an existing one.
 */
public class AddEditPetActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "extra_pet_id";

    private static final String[] SPECIES_VALUES = {"dog", "cat", "bird", "other"};

    private ActivityAddEditPetBinding binding;
    private PetDao petDao;
    private long userId;
    private long petId = -1;
    private Pet editingPet;

    private String selectedSpecies = "";
    private String selectedSex = "Unknown";
    private String birthDateIso;
    private Uri selectedPhotoUri;

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedPhotoUri = uri;
                    binding.photoImage.setPadding(0, 0, 0, 0);
                    binding.photoImage.setImageTintList(null);
                    Glide.with(this).load(uri).centerCrop().into(binding.photoImage);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditPetBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        userId = SessionManager.getUserId(this);
        if (userId == -1) {
            finish();
            return;
        }
        petDao = AppDatabase.get(this).petDao();
        petId = getIntent().getLongExtra(EXTRA_PET_ID, -1);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setTitle(petId == -1 ? R.string.add_pet : R.string.edit_pet);

        setupSpeciesDropdown();
        setupSexDropdown();
        // The breed list can be long, so show it as soon as the field is tapped.
        binding.breedInput.setOnClickListener(v -> binding.breedInput.showDropDown());
        setupDateField();
        binding.choosePhotoButton.setOnClickListener(v -> pickImage.launch("image/*"));
        binding.saveButton.setOnClickListener(v -> savePet());

        showPlaceholderPhoto();
        if (petId != -1) {
            loadPet();
        }
    }

    private void setupSpeciesDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                getResources().getStringArray(R.array.species_names));
        binding.speciesInput.setAdapter(adapter);
        binding.speciesInput.setOnClickListener(v -> binding.speciesInput.showDropDown());
        binding.speciesLayout.setEndIconOnClickListener(v -> binding.speciesInput.showDropDown());
        binding.speciesInput.setOnItemClickListener((parent, view, position, id) -> {
            selectedSpecies = SPECIES_VALUES[position];
            String label = parent.getItemAtPosition(position).toString();
            binding.speciesInput.setText(label, false);
            binding.speciesLayout.setError(null);
            updateBreedSuggestions(selectedSpecies);
        });
    }

    private void setupSexDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                getResources().getStringArray(R.array.sex_names));
        binding.sexInput.setAdapter(adapter);
        binding.sexInput.setOnClickListener(v -> binding.sexInput.showDropDown());
        binding.sexLayout.setEndIconOnClickListener(v -> binding.sexInput.showDropDown());
        binding.sexInput.setOnItemClickListener((parent, view, position, id) -> {
            selectedSex = parent.getItemAtPosition(position).toString();
            binding.sexInput.setText(selectedSex, false);
        });
        binding.sexInput.setText(selectedSex, false);
    }

    /** Cats and birds use local lists, dogs come from the Dog CEO API. */
    private void updateBreedSuggestions(String species) {
        if ("dog".equals(species)) {
            loadDogBreeds();
            return;
        }

        List<String> breeds = new ArrayList<>();
        if ("cat".equals(species)) {
            for (String breed : getResources().getStringArray(R.array.cat_breeds)) {
                breeds.add(breed);
            }
        } else if ("bird".equals(species)) {
            for (String breed : getResources().getStringArray(R.array.bird_species)) {
                breeds.add(breed);
            }
        }
        setBreedAdapter(breeds);
    }

    private void setBreedAdapter(List<String> breeds) {
        if (breeds.isEmpty()) {
            binding.breedInput.setAdapter(null);
            return;
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, breeds);
        binding.breedInput.setAdapter(adapter);
        binding.breedInput.setThreshold(1);
    }

    /**
     * Uses the breeds saved in SharedPreferences when possible, otherwise
     * downloads the list once from Dog CEO. Free typing stays possible either
     * way (the field is a simple AutoCompleteTextView).
     */
    private void loadDogBreeds() {
        List<DogBreed> cached = DogBreedCache.get(this);
        if (!cached.isEmpty()) {
            setBreedAdapter(DogBreedCache.displayNames(cached));
            return;
        }

        ApiClient.dog().listAllBreeds().enqueue(new Callback<DogBreedsResponse>() {
            @Override
            public void onResponse(Call<DogBreedsResponse> call,
                                   Response<DogBreedsResponse> response) {
                if (!"dog".equals(selectedSpecies)) {
                    return;
                }
                DogBreedsResponse body = response.body();
                if (!response.isSuccessful() || body == null
                        || !"success".equals(body.status)) {
                    showBreedsError();
                    return;
                }
                List<DogBreed> breeds = DogBreedsResponse.flatten(body.message);
                if (breeds.isEmpty()) {
                    showBreedsError();
                    return;
                }
                DogBreedCache.save(AddEditPetActivity.this, breeds);
                setBreedAdapter(DogBreedCache.displayNames(breeds));
            }

            @Override
            public void onFailure(Call<DogBreedsResponse> call, Throwable t) {
                if ("dog".equals(selectedSpecies)) {
                    showBreedsError();
                }
            }
        });
    }

    private void showBreedsError() {
        if (binding == null) {
            return;
        }
        Snackbar.make(binding.getRoot(), R.string.error_network, Snackbar.LENGTH_LONG).show();
    }

    private void setupDateField() {
        binding.birthDateInput.setOnClickListener(v -> showDatePicker());
        binding.birthDateLayout.setEndIconOnClickListener(v -> showDatePicker());
    }

    private void showDatePicker() {
        Calendar calendar = birthDateIso == null ? null : DateUtils.parseIso(birthDateIso);
        if (calendar == null) {
            calendar = Calendar.getInstance();
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, dayOfMonth);
            birthDateIso = DateUtils.toIso(picked);
            binding.birthDateInput.setText(DateUtils.toDisplay(birthDateIso));
            binding.birthDateLayout.setError(null);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void loadPet() {
        AppExecutors.io().execute(() -> {
            Pet pet = petDao.findByIdForUser(petId, userId);
            AppExecutors.main(() -> {
                if (pet == null) {
                    finish();
                    return;
                }
                editingPet = pet;
                prefill(pet);
            });
        });
    }

    private void prefill(Pet pet) {
        binding.nameInput.setText(pet.name);

        selectedSpecies = pet.species == null ? "" : pet.species;
        binding.speciesInput.setText(PetUtils.speciesLabel(this, pet.species), false);
        updateBreedSuggestions(selectedSpecies);
        if (pet.breed != null) {
            binding.breedInput.setText(pet.breed, false);
        }

        selectedSex = pet.sex == null || pet.sex.isEmpty() ? "Unknown" : pet.sex;
        binding.sexInput.setText(selectedSex, false);

        birthDateIso = pet.birthDate;
        if (birthDateIso != null) {
            binding.birthDateInput.setText(DateUtils.toDisplay(birthDateIso));
        }

        if (pet.photoPath != null && new File(pet.photoPath).exists()) {
            binding.photoImage.setPadding(0, 0, 0, 0);
            binding.photoImage.setImageTintList(null);
            Glide.with(this).load(new File(pet.photoPath)).centerCrop().into(binding.photoImage);
        }
    }

    private void savePet() {
        binding.nameLayout.setError(null);
        binding.speciesLayout.setError(null);
        binding.birthDateLayout.setError(null);

        final String name = textOf(binding.nameInput.getText());
        final String breed = textOf(binding.breedInput.getText());
        final String sex = selectedSex;

        boolean ok = true;
        if (name.isEmpty()) {
            binding.nameLayout.setError(getString(R.string.error_required));
            ok = false;
        }
        if (selectedSpecies.isEmpty()) {
            binding.speciesLayout.setError(getString(R.string.error_required));
            ok = false;
        }
        if (birthDateIso == null) {
            binding.birthDateLayout.setError(getString(R.string.error_required));
            ok = false;
        } else if (DateUtils.isFuture(birthDateIso)) {
            binding.birthDateLayout.setError(getString(R.string.error_birth_future));
            ok = false;
        }
        if (!ok) {
            return;
        }

        final Pet petToSave = new Pet(
                userId,
                name,
                selectedSpecies,
                breed.isEmpty() ? null : breed,
                birthDateIso,
                sex,
                editingPet == null ? null : editingPet.photoPath,
                editingPet == null ? System.currentTimeMillis() : editingPet.createdAt);
        if (editingPet != null) {
            petToSave.id = editingPet.id;
        }
        final String oldPhotoPath = editingPet == null ? null : editingPet.photoPath;
        final Uri photoUri = selectedPhotoUri;

        showLoading(true);
        AppExecutors.io().execute(() -> {
            String newPhotoPath = null;
            if (photoUri != null) {
                newPhotoPath = PhotoUtils.copyToInternalStorage(this, photoUri);
                if (newPhotoPath == null) {
                    AppExecutors.main(() -> {
                        showLoading(false);
                        Snackbar.make(binding.getRoot(), R.string.error_photo, Snackbar.LENGTH_LONG).show();
                    });
                    return;
                }
                petToSave.photoPath = newPhotoPath;
            }

            try {
                if (editingPet == null) {
                    petDao.insert(petToSave);
                } else {
                    petDao.update(petToSave);
                }
                if (newPhotoPath != null && oldPhotoPath != null) {
                    PhotoUtils.delete(oldPhotoPath);
                }
                AppExecutors.main(() -> {
                    showLoading(false);
                    finish();
                });
            } catch (RuntimeException e) {
                AppExecutors.main(() -> {
                    showLoading(false);
                    Snackbar.make(binding.getRoot(), R.string.error_generic, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showPlaceholderPhoto() {
        binding.photoImage.setImageResource(R.drawable.ic_paw);
        binding.photoImage.setImageTintList(
                ContextCompat.getColorStateList(this, R.color.primary));
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
    }

    private static String textOf(CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }
}
