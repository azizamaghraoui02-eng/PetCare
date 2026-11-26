package com.example.petcare.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Record;
import com.example.petcare.data.RecordDao;
import com.example.petcare.databinding.FragmentRecordsBinding;
import com.example.petcare.ui.AddRecordActivity;
import com.example.petcare.ui.adapter.RecordAdapter;
import com.example.petcare.util.AppExecutors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * One tab of the pet details screen. The same fragment is reused for
 * vaccines, visits and medications; only the record type and the empty
 * message change.
 */
public class RecordsFragment extends Fragment implements RecordAdapter.Listener {

    private static final String ARG_PET_ID = "arg_pet_id";
    private static final String ARG_TYPE = "arg_type";

    private FragmentRecordsBinding binding;
    private RecordDao recordDao;
    private RecordAdapter adapter;
    private long petId;
    private String type;

    public static RecordsFragment newInstance(long petId, String type) {
        RecordsFragment fragment = new RecordsFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_PET_ID, petId);
        args.putString(ARG_TYPE, type);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        petId = requireArguments().getLong(ARG_PET_ID);
        type = requireArguments().getString(ARG_TYPE);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRecordsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        recordDao = AppDatabase.get(requireContext()).recordDao();
        adapter = new RecordAdapter(this);
        binding.recordsRecycler.setAdapter(adapter);
        binding.emptyText.setText(emptyTextFor(type));
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRecords();
    }

    private void loadRecords() {
        AppExecutors.io().execute(() -> {
            List<Record> records = recordDao.findByPetAndType(petId, type);
            AppExecutors.main(() -> {
                if (binding == null) {
                    return;
                }
                adapter.submitList(records);
                boolean empty = records.isEmpty();
                binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.recordsRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    private static int emptyTextFor(String type) {
        switch (type) {
            case Record.TYPE_VACCINE:
                return R.string.empty_vaccines;
            case Record.TYPE_VISIT:
                return R.string.empty_visits;
            case Record.TYPE_MEDICATION:
                return R.string.empty_medications;
            default:
                return R.string.empty_weights;
        }
    }

    @Override
    public void onEdit(Record record) {
        AddRecordActivity.start(requireContext(), petId, type, record.id);
    }

    @Override
    public void onDelete(Record record) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_record_title)
                .setMessage(R.string.delete_record_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deleteRecord(record))
                .show();
    }

    private void deleteRecord(Record record) {
        AppExecutors.io().execute(() -> {
            recordDao.delete(record);
            AppExecutors.main(() -> {
                if (binding == null) {
                    return;
                }
                Snackbar.make(binding.getRoot(), R.string.record_deleted,
                        Snackbar.LENGTH_SHORT).show();
                loadRecords();
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
