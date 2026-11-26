package com.example.petcare.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;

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
import com.example.petcare.ui.adapter.RecordPagerAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.DateUtils;
import com.example.petcare.util.PetUtils;
import com.example.petcare.util.PhotoUtils;
import com.example.petcare.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayoutMediator;

import java.io.File;
import java.util.List;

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
