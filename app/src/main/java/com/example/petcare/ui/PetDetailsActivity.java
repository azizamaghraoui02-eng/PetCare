package com.example.petcare.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Pet;
import com.example.petcare.data.PetDao;
import com.example.petcare.data.Record;
import com.example.petcare.data.RecordDao;
import com.example.petcare.databinding.ActivityPetDetailsBinding;
import com.example.petcare.net.ApiClient;
import com.example.petcare.net.DogImageResponse;
import com.example.petcare.net.WikiSearchResponse;
import com.example.petcare.net.WikiSummary;
import com.example.petcare.ui.adapter.RecordPagerAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.DateUtils;
import com.example.petcare.util.DogBreedCache;
import com.example.petcare.util.PetUtils;
import com.example.petcare.util.PhotoUtils;
import com.example.petcare.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayoutMediator;

import java.io.File;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Pet details: header (photo, name, age, latest weight, next vaccine and a
 * health badge) above four tabs (vaccines, visits, medications, weight).
 * Every lookup uses findByIdForUser so a user can only open their own pets.
 */
public class PetDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "extra_pet_id";

    /** A vaccine due in this many days or less marks the pet as "due soon". */
    private static final int DUE_SOON_DAYS = 14;

    private static final String[] TAB_TYPES = {
            Record.TYPE_VACCINE, Record.TYPE_VISIT,
            Record.TYPE_MEDICATION, Record.TYPE_WEIGHT
    };

    private ActivityPetDetailsBinding binding;
    private PetDao petDao;
    private RecordDao recordDao;
    private long userId;
    private long petId;
    private Pet pet;

    /** Breed card: which query is loaded and a counter to ignore stale answers. */
    private String breedQuery;
    private int breedRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        userId = SessionManager.getUserId(this);
        if (userId == -1) {
            finish();
            return;
        }
        petId = getIntent().getLongExtra(EXTRA_PET_ID, -1);
        if (petId == -1) {
            finish();
            return;
        }

        binding = ActivityPetDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        petDao = AppDatabase.get(this).petDao();
        recordDao = AppDatabase.get(this).recordDao();

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_edit_pet) {
                Intent intent = new Intent(this, AddEditPetActivity.class);
                intent.putExtra(AddEditPetActivity.EXTRA_PET_ID, petId);
                startActivity(intent);
                return true;
            }
            if (item.getItemId() == R.id.action_delete_pet) {
                confirmDelete();
                return true;
            }
            return false;
        });

        binding.addRecordFab.setOnClickListener(v -> {
            int tab = Math.max(binding.tabLayout.getSelectedTabPosition(), 0);
            AddRecordActivity.start(this, petId, TAB_TYPES[tab], -1);
        });

        setupTabs();
    }

    private void setupTabs() {
        binding.viewPager.setAdapter(new RecordPagerAdapter(this, petId));
        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText(R.string.tab_vaccines);
                    break;
                case 1:
                    tab.setText(R.string.tab_visits);
                    break;
                case 2:
                    tab.setText(R.string.tab_medications);
                    break;
                default:
                    tab.setText(R.string.tab_weight);
                    break;
            }
        }).attach();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDetails();
    }

    /** Loads the pet and the records once, then fills the whole header. */
    private void loadDetails() {
        AppExecutors.io().execute(() -> {
            Pet loadedPet = petDao.findByIdForUser(petId, userId);
            if (loadedPet == null) {
                AppExecutors.main(this::finish);
                return;
            }
            List<Record> weights = recordDao.findByPetAndType(petId, Record.TYPE_WEIGHT);
            List<Record> vaccines = recordDao.findByPetAndType(petId, Record.TYPE_VACCINE);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                pet = loadedPet;
                bindHeader(weights, vaccines);
            });
        });
    }

    private void bindHeader(List<Record> weights, List<Record> vaccines) {
        binding.toolbar.setTitle(pet.name);
        binding.petName.setText(pet.name);

        String species = PetUtils.speciesLabel(this, pet.species);
        StringBuilder meta = new StringBuilder();
        if (pet.breed != null && !pet.breed.isEmpty()) {
            meta.append(pet.breed).append(" · ");
        }
        meta.append(species);
        if (pet.sex != null && !pet.sex.isEmpty() && !"Unknown".equals(pet.sex)) {
            meta.append(" · ").append(pet.sex);
        }
        binding.petMeta.setText(meta);

        String age = DateUtils.age(pet.birthDate);
        binding.ageValue.setText(age.isEmpty() ? getString(R.string.value_none) : age);

        // find records are sorted newest first, so the first weight is the latest
        if (weights.isEmpty()) {
            binding.weightValue.setText(R.string.value_none);
        } else {
            binding.weightValue.setText(getString(
                    R.string.record_weight, formatNumber(weights.get(0).value)));
        }

        bindPhoto();
        bindVaccineSummary(vaccines);
        loadBreedInfo();
    }

    private void bindPhoto() {
        if (pet.photoPath != null && new File(pet.photoPath).exists()) {
            binding.petPhoto.setImageTintList(null);
            binding.petPhoto.setPadding(0, 0, 0, 0);
            Glide.with(this).load(new File(pet.photoPath)).centerCrop().into(binding.petPhoto);
        } else {
            binding.petPhoto.setImageResource(R.drawable.ic_paw);
            binding.petPhoto.setImageTintList(
                    ContextCompat.getColorStateList(this, R.color.primary));
            int padding = (int) (14 * getResources().getDisplayMetrics().density);
            binding.petPhoto.setPadding(padding, padding, padding, padding);
        }
    }

    /** Next vaccine text + health badge (green / orange / red / neutral). */
    private void bindVaccineSummary(List<Record> vaccines) {
        String earliestDue = null;
        String nextFutureDue = null;
        for (Record vaccine : vaccines) {
            if (vaccine.endDate == null || vaccine.endDate.isEmpty()) {
                continue;
            }
            if (earliestDue == null || vaccine.endDate.compareTo(earliestDue) < 0) {
                earliestDue = vaccine.endDate;
            }
            boolean inFuture = DateUtils.daysFromToday(vaccine.endDate) >= 0;
            if (inFuture && (nextFutureDue == null
                    || vaccine.endDate.compareTo(nextFutureDue) < 0)) {
                nextFutureDue = vaccine.endDate;
            }
        }

        binding.nextVaccineValue.setText(nextFutureDue == null
                ? getString(R.string.next_vaccine_none)
                : DateUtils.toDisplay(nextFutureDue));

        if (vaccines.isEmpty()) {
            applyBadge(R.string.badge_no_vaccines, R.color.status_neutral);
        } else if (earliestDue == null) {
            applyBadge(R.string.badge_up_to_date, R.color.status_green);
        } else {
            int days = DateUtils.daysFromToday(earliestDue);
            if (days < 0) {
                applyBadge(R.string.badge_overdue, R.color.status_red);
            } else if (days <= DUE_SOON_DAYS) {
                applyBadge(R.string.badge_due_soon, R.color.status_orange);
            } else {
                applyBadge(R.string.badge_up_to_date, R.color.status_green);
            }
        }
    }

    private void applyBadge(int textRes, int colorRes) {
        binding.statusBadge.setVisibility(View.VISIBLE);
        binding.statusBadge.setText(textRes);
        binding.statusBadge.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, colorRes)));
    }

    // ---------- Breed information (Wikipedia + Dog CEO) ----------

    /**
     * The card shows the Wikipedia summary of the breed (or of the species
     * when no breed is filled). For dogs, the picture is replaced by a random
     * photo of that breed from Dog CEO.
     */
    private void loadBreedInfo() {
        if (pet == null) {
            return;
        }
        String query = breedQueryFor(pet);
        if (query == null) {
            binding.breedCard.setVisibility(View.GONE);
            return;
        }
        if (query.equals(breedQuery) && binding.breedCard.getVisibility() == View.VISIBLE) {
            return; // already loaded (or already showing an error)
        }

        breedQuery = query;
        final int requestId = ++breedRequestId;

        binding.breedCard.setVisibility(View.VISIBLE);
        binding.breedTitle.setText(query);
        binding.breedExtract.setText(R.string.breed_loading);
        binding.breedCredit.setVisibility(View.INVISIBLE);
        binding.breedImage.setVisibility(View.GONE);
        binding.breedProgress.setVisibility(View.VISIBLE);
        String speciesWord = speciesWord(pet.species);
        if (speciesWord != null && pet.breed != null && !pet.breed.trim().isEmpty()) {
            // A bare breed name often matches the wrong Wikipedia article
            // ("Labrador" is the Canadian region), so we first try
            // "{breed} dog" ("Labrador Retriever", "Siamese cat") and then the
            // plain name ("Afghan Hound") for breeds whose page is exact.
            fetchSummary(query + speciesWord, query, true, requestId);
        } else {
            fetchSummary(query, null, true, requestId);
        }
    }

    private static String speciesWord(String species) {
        switch (species) {
            case "dog":
                return " dog";
            case "cat":
                return " cat";
            case "bird":
                return " bird";
            default:
                return null;
        }
    }

    private static String breedQueryFor(Pet pet) {
        if (pet.breed != null && !pet.breed.trim().isEmpty()) {
            return pet.breed.trim();
        }
        switch (pet.species) {
            case "dog":
                return "Dog";
            case "cat":
                return "Cat";
            case "bird":
                return "Bird";
            default:
                return null;
        }
    }

    private void fetchSummary(String title, String fallbackTitle, boolean allowSearch,
                              int requestId) {
        ApiClient.wikipedia().summary(title, ApiClient.USER_AGENT)
                .enqueue(new Callback<WikiSummary>() {
                    @Override
                    public void onResponse(@NonNull Call<WikiSummary> call,
                                           @NonNull Response<WikiSummary> response) {
                        if (requestId != breedRequestId || isFinishing()) {
                            return;
                        }
                        WikiSummary summary = response.body();
                        if (response.isSuccessful() && summary != null) {
                            if ("disambiguation".equals(summary.type) && allowSearch) {
                                searchWikiTitle(title, requestId);
                            } else {
                                showBreedSummary(summary, requestId);
                            }
                        } else if (response.code() == 404 && fallbackTitle != null) {
                            fetchSummary(fallbackTitle, null, allowSearch, requestId);
                        } else if (response.code() == 404 && allowSearch) {
                            // No exact page: ask Wikipedia for the closest title.
                            searchWikiTitle(title, requestId);
                        } else {
                            showBreedError(requestId);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<WikiSummary> call, @NonNull Throwable t) {
                        if (requestId == breedRequestId) {
                            showBreedError(requestId);
                        }
                    }
                });
    }

    private void searchWikiTitle(String query, int requestId) {
        ApiClient.wikipedia().searchTitle(query, 1, ApiClient.USER_AGENT)
                .enqueue(new Callback<WikiSearchResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<WikiSearchResponse> call,
                                           @NonNull Response<WikiSearchResponse> response) {
                        if (requestId != breedRequestId || isFinishing()) {
                            return;
                        }
                        WikiSearchResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.pages != null
                                && !body.pages.isEmpty()
                                && body.pages.get(0).title != null
                                && !body.pages.get(0).title.isEmpty()) {
                            fetchSummary(body.pages.get(0).title, null, false, requestId);
                        } else {
                            showBreedError(requestId);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<WikiSearchResponse> call,
                                          @NonNull Throwable t) {
                        if (requestId == breedRequestId) {
                            showBreedError(requestId);
                        }
                    }
                });
    }

    private void showBreedSummary(WikiSummary summary, int requestId) {
        if (requestId != breedRequestId || isFinishing()) {
            return;
        }
        binding.breedProgress.setVisibility(View.GONE);
        binding.breedCredit.setVisibility(View.VISIBLE);
        binding.breedTitle.setText(summary.title == null || summary.title.isEmpty()
                ? breedQuery : summary.title);

        String text = summary.extract != null && !summary.extract.isEmpty()
                ? summary.extract
                : (summary.description == null ? "" : summary.description);
        binding.breedExtract.setText(text);

        if (summary.thumbnail != null && summary.thumbnail.source != null) {
            showBreedImage(summary.thumbnail.source);
        } else {
            showBreedPlaceholder();
        }

        if ("dog".equals(pet.species) && pet.breed != null && !pet.breed.isEmpty()) {
            loadDogCeoPhoto(pet.breed, requestId);
        }
    }

    private void loadDogCeoPhoto(String breed, int requestId) {
        String path = DogBreedCache.pathFor(this, breed);
        if (path == null) {
            return; // free typed breed: the Wikipedia picture stays
        }
        ApiClient.dog().randomBreedImage(path)
                .enqueue(new Callback<DogImageResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<DogImageResponse> call,
                                           @NonNull Response<DogImageResponse> response) {
                        if (requestId != breedRequestId || isFinishing()) {
                            return;
                        }
                        DogImageResponse body = response.body();
                        if (response.isSuccessful() && body != null
                                && "success".equals(body.status)
                                && body.message != null
                                && body.message.startsWith("http")) {
                            showBreedImage(body.message);
                        }
                        // on failure the Wikipedia thumbnail stays visible
                    }

                    @Override
                    public void onFailure(@NonNull Call<DogImageResponse> call,
                                          @NonNull Throwable t) {
                        // no breed photo: keep the Wikipedia thumbnail
                    }
                });
    }

    private void showBreedImage(String url) {
        binding.breedImage.setVisibility(View.VISIBLE);
        binding.breedImage.setImageTintList(null);
        binding.breedImage.setPadding(0, 0, 0, 0);
        Glide.with(this).load(url).centerCrop().into(binding.breedImage);
    }

    private void showBreedPlaceholder() {
        binding.breedImage.setVisibility(View.VISIBLE);
        binding.breedImage.setImageTintList(
                ContextCompat.getColorStateList(this, R.color.primary));
        binding.breedImage.setImageResource(R.drawable.ic_paw);
        int padding = (int) (12 * getResources().getDisplayMetrics().density);
        binding.breedImage.setPadding(padding, padding, padding, padding);
    }

    private void showBreedError(int requestId) {
        if (requestId != breedRequestId || isFinishing()) {
            return;
        }
        binding.breedProgress.setVisibility(View.GONE);
        binding.breedCredit.setVisibility(View.GONE);
        binding.breedExtract.setText(R.string.error_network);
        if (binding.breedImage.getVisibility() != View.VISIBLE) {
            showBreedPlaceholder();
        }
        Snackbar.make(binding.getRoot(), R.string.error_network, Snackbar.LENGTH_LONG)
                .setAction(R.string.action_retry, v -> {
                    breedQuery = null;
                    loadBreedInfo();
                })
                .show();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_pet_title)
                .setMessage(R.string.delete_pet_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deletePet())
                .show();
    }

    private void deletePet() {
        if (pet == null) {
            return;
        }
        AppExecutors.io().execute(() -> {
            petDao.delete(pet); // records are removed by ON DELETE CASCADE
            PhotoUtils.delete(pet.photoPath);
            AppExecutors.main(this::finish);
        });
    }

    private static String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
