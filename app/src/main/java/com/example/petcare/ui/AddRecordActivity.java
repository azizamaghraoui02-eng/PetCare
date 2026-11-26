package com.example.petcare.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Record;
import com.example.petcare.data.RecordDao;
import com.example.petcare.databinding.ActivityAddRecordBinding;
import com.example.petcare.ui.adapter.RecordAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.DateUtils;
import com.google.android.material.snackbar.Snackbar;

import java.util.Calendar;

/**
 * ONE form reused for all four record types. Each type shows only the fields
 * it needs:
 * vaccine    : name, date given, next due
 * visit      : reason, date, cost, vet, notes
 * medication : name, dose, start date, end date
 * weight     : date, value (kg)
 */
public class AddRecordActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "extra_pet_id";
    public static final String EXTRA_TYPE = "extra_type";
    public static final String EXTRA_RECORD_ID = "extra_record_id";

    private ActivityAddRecordBinding binding;
    private RecordDao recordDao;
    private long petId;
    private String type;
    private long recordId = -1;
    private Record editingRecord;

    private String dateIso;
    private String endDateIso;

    public static void start(Context context, long petId, String type, long recordId) {
        Intent intent = new Intent(context, AddRecordActivity.class);
        intent.putExtra(EXTRA_PET_ID, petId);
        intent.putExtra(EXTRA_TYPE, type);
        intent.putExtra(EXTRA_RECORD_ID, recordId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddRecordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        petId = getIntent().getLongExtra(EXTRA_PET_ID, -1);
        type = getIntent().getStringExtra(EXTRA_TYPE);
        recordId = getIntent().getLongExtra(EXTRA_RECORD_ID, -1);
        if (petId == -1 || type == null) {
            finish();
            return;
        }

        recordDao = AppDatabase.get(this).recordDao();
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setTitle(recordId == -1 ? addTitle() : editTitle());

        configureFields();
        setupDateFields();
        binding.saveButton.setOnClickListener(v -> saveRecord());

        if (recordId != -1) {
            loadRecord();
        }
    }

    /** Shows only the fields used by the current type. */
    private void configureFields() {
        show(binding.nameLayout, !Record.TYPE_WEIGHT.equals(type));
        show(binding.endDateLayout,
                Record.TYPE_VACCINE.equals(type) || Record.TYPE_MEDICATION.equals(type));
        show(binding.valueLayout,
                Record.TYPE_VISIT.equals(type) || Record.TYPE_WEIGHT.equals(type));
        show(binding.doseLayout, Record.TYPE_MEDICATION.equals(type));
        show(binding.vetLayout, Record.TYPE_VISIT.equals(type));
        show(binding.notesLayout, !Record.TYPE_WEIGHT.equals(type));

        if (Record.TYPE_VISIT.equals(type)) {
            binding.nameLayout.setHint(getString(R.string.hint_visit_reason));
            binding.dateLayout.setHint(getString(R.string.hint_visit_date));
            binding.valueLayout.setHint(getString(R.string.hint_cost));
        } else if (Record.TYPE_MEDICATION.equals(type)) {
            binding.nameLayout.setHint(getString(R.string.hint_medication_name));
            binding.dateLayout.setHint(getString(R.string.hint_start_date));
            binding.endDateLayout.setHint(getString(R.string.hint_end_date));
        } else if (Record.TYPE_WEIGHT.equals(type)) {
            binding.dateLayout.setHint(getString(R.string.hint_weight_date));
            binding.valueLayout.setHint(getString(R.string.hint_weight_kg));
        } else {
            binding.nameLayout.setHint(getString(R.string.hint_vaccine_name));
            binding.dateLayout.setHint(getString(R.string.hint_date_given));
            binding.endDateLayout.setHint(getString(R.string.hint_next_due));
        }
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private int addTitle() {
        switch (type) {
            case Record.TYPE_VISIT:
                return R.string.title_add_visit;
            case Record.TYPE_MEDICATION:
                return R.string.title_add_medication;
            case Record.TYPE_WEIGHT:
                return R.string.title_add_weight;
            default:
                return R.string.title_add_vaccine;
        }
    }

    private int editTitle() {
        switch (type) {
            case Record.TYPE_VISIT:
                return R.string.title_edit_visit;
            case Record.TYPE_MEDICATION:
                return R.string.title_edit_medication;
            case Record.TYPE_WEIGHT:
                return R.string.title_edit_weight;
            default:
                return R.string.title_edit_vaccine;
        }
    }

    // ---------- Dates ----------

    private void setupDateFields() {
        binding.dateInput.setOnClickListener(v -> pickDate(false));
        binding.dateLayout.setEndIconOnClickListener(v -> pickDate(false));
        binding.endDateInput.setOnClickListener(v -> pickDate(true));
        binding.endDateLayout.setEndIconOnClickListener(v -> pickDate(true));
    }

    private void pickDate(boolean editingEndDate) {
        String existing = editingEndDate ? endDateIso : dateIso;
        Calendar calendar = existing == null ? null : DateUtils.parseIso(existing);
        if (calendar == null) {
            calendar = dateIso == null ? null : DateUtils.parseIso(dateIso);
        }
        if (calendar == null) {
            calendar = Calendar.getInstance();
        }

        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            String iso = DateUtils.toIso(picked);
            if (editingEndDate) {
                endDateIso = iso;
                binding.endDateInput.setText(DateUtils.toDisplay(iso));
                binding.endDateLayout.setError(null);
            } else {
                dateIso = iso;
                binding.dateInput.setText(DateUtils.toDisplay(iso));
                binding.dateLayout.setError(null);
            }
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));

        // A record cannot happen in the future (the next due date can).
        if (!editingEndDate) {
            dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        }
        dialog.show();
    }

    // ---------- Load / save ----------

    private void loadRecord() {
        AppExecutors.io().execute(() -> {
            Record record = recordDao.findByIdForPet(recordId, petId);
            AppExecutors.main(() -> {
                if (record == null) {
                    finish();
                    return;
                }
                editingRecord = record;
                prefill(record);
            });
        });
    }

    private void prefill(Record record) {
        if (record.name != null) {
            binding.nameInput.setText(record.name);
        }
        dateIso = record.date;
        if (dateIso != null) {
            binding.dateInput.setText(DateUtils.toDisplay(dateIso));
        }
        endDateIso = record.endDate;
        if (endDateIso != null) {
            binding.endDateInput.setText(DateUtils.toDisplay(endDateIso));
        }
        if (record.value > 0 || Record.TYPE_WEIGHT.equals(type)) {
            binding.valueInput.setText(RecordAdapter.formatNumber(record.value));
        }
        if (record.dose != null) {
            binding.doseInput.setText(record.dose);
        }
        if (record.vetName != null) {
            binding.vetInput.setText(record.vetName);
        }
        if (record.notes != null) {
            binding.notesInput.setText(record.notes);
        }
    }

    private void saveRecord() {
        clearErrors();

        boolean needsName = !Record.TYPE_WEIGHT.equals(type);
        boolean needsValue = Record.TYPE_VISIT.equals(type) || Record.TYPE_WEIGHT.equals(type);
        String name = textOf(binding.nameInput);
        String valueText = textOf(binding.valueInput).replace(',', '.');

        boolean ok = true;
        if (needsName && name.isEmpty()) {
            binding.nameLayout.setError(getString(R.string.error_required));
            ok = false;
        }
        if (dateIso == null) {
            binding.dateLayout.setError(getString(R.string.error_required));
            ok = false;
        }

        double value = 0;
        if (needsValue) {
            if (valueText.isEmpty()) {
                if (Record.TYPE_WEIGHT.equals(type)) {
                    binding.valueLayout.setError(getString(R.string.error_required));
                    ok = false;
                }
            } else {
                try {
                    value = Double.parseDouble(valueText);
                    boolean invalid = Record.TYPE_WEIGHT.equals(type) ? value <= 0 : value < 0;
                    if (invalid) {
                        binding.valueLayout.setError(getString(R.string.error_positive));
                        ok = false;
                    }
                } catch (NumberFormatException e) {
                    binding.valueLayout.setError(getString(R.string.error_number));
                    ok = false;
                }
            }
        }

        if (dateIso != null && endDateIso != null
                && endDateIso.compareTo(dateIso) <= 0) {
            if (Record.TYPE_VACCINE.equals(type)) {
                binding.endDateLayout.setError(getString(R.string.error_next_due_after));
                ok = false;
            } else if (Record.TYPE_MEDICATION.equals(type)) {
                binding.endDateLayout.setError(getString(R.string.error_end_after_start));
                ok = false;
            }
        }

        if (!ok) {
            return;
        }

        final double savedValue = value;
        Record record = editingRecord != null ? editingRecord : new Record(petId, type);
        record.name = needsName ? name : null;
        record.date = dateIso;
        record.endDate = (Record.TYPE_VACCINE.equals(type)
                || Record.TYPE_MEDICATION.equals(type)) ? endDateIso : null;
        record.value = savedValue;
        record.dose = Record.TYPE_MEDICATION.equals(type)
                ? emptyToNull(textOf(binding.doseInput)) : null;
        record.vetName = Record.TYPE_VISIT.equals(type)
                ? emptyToNull(textOf(binding.vetInput)) : null;
        record.notes = Record.TYPE_WEIGHT.equals(type)
                ? null : emptyToNull(textOf(binding.notesInput));
        if (editingRecord == null) {
            record.createdAt = System.currentTimeMillis();
        }

        final boolean insert = editingRecord == null;
        showLoading(true);
        AppExecutors.io().execute(() -> {
            try {
                if (insert) {
                    recordDao.insert(record);
                } else {
                    recordDao.update(record);
                }
                AppExecutors.main(() -> {
                    showLoading(false);
                    finish();
                });
            } catch (RuntimeException e) {
                AppExecutors.main(() -> {
                    showLoading(false);
                    Snackbar.make(binding.getRoot(), R.string.error_generic,
                            Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void clearErrors() {
        binding.nameLayout.setError(null);
        binding.dateLayout.setError(null);
        binding.endDateLayout.setError(null);
        binding.valueLayout.setError(null);
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
    }

    private static String textOf(EditText input) {
        CharSequence text = input.getText();
        return text == null ? "" : text.toString().trim();
    }

    private static String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }
}
