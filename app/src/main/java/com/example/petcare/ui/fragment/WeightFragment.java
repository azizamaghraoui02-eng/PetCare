package com.example.petcare.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Record;
import com.example.petcare.data.RecordDao;
import com.example.petcare.databinding.FragmentWeightBinding;
import com.example.petcare.ui.AddRecordActivity;
import com.example.petcare.ui.adapter.RecordAdapter;
import com.example.petcare.util.AppExecutors;
import com.example.petcare.util.DateUtils;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Weight tab: a line chart of the evolution plus the list of weight entries.
 * The chart needs the oldest entry first while the list is newest first.
 */
public class WeightFragment extends Fragment implements RecordAdapter.Listener {

    private static final String ARG_PET_ID = "arg_pet_id";

    private FragmentWeightBinding binding;
    private RecordDao recordDao;
    private RecordAdapter adapter;
    private long petId;

    public static WeightFragment newInstance(long petId) {
        WeightFragment fragment = new WeightFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_PET_ID, petId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        petId = requireArguments().getLong(ARG_PET_ID);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWeightBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        recordDao = AppDatabase.get(requireContext()).recordDao();
        adapter = new RecordAdapter(this);
        binding.recordsRecycler.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadWeights();
    }

    private void loadWeights() {
        AppExecutors.io().execute(() -> {
            List<Record> records = recordDao.findByPetAndType(petId, Record.TYPE_WEIGHT);
            AppExecutors.main(() -> {
                if (binding == null) {
                    return;
                }
                adapter.submitList(records);
                boolean empty = records.isEmpty();
                binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.recordsRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
                binding.chartCard.setVisibility(empty ? View.GONE : View.VISIBLE);
                if (!empty) {
                    drawChart(records);
                }
            });
        });
    }

    private void drawChart(List<Record> recordsNewestFirst) {
        List<Record> ascending = new ArrayList<>(recordsNewestFirst);
        Collections.sort(ascending, (a, b) -> a.date.compareTo(b.date));

        List<Entry> entries = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        for (int i = 0; i < ascending.size(); i++) {
            Record record = ascending.get(i);
            entries.add(new Entry(i, (float) record.value));
            labels.add(shortDate(record.date));
        }

        int primary = ContextCompat.getColor(requireContext(), R.color.primary);
        int secondary = ContextCompat.getColor(requireContext(), R.color.secondary);
        int textColor = ContextCompat.getColor(requireContext(), R.color.on_surface_variant);
        int gridColor = ContextCompat.getColor(requireContext(), R.color.outline);

        LineDataSet dataSet = new LineDataSet(entries, getString(R.string.chart_weight_title));
        dataSet.setColor(primary);
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleColor(secondary);
        dataSet.setCircleHoleColor(secondary);
        dataSet.setCircleRadius(4f);
        dataSet.setValueTextColor(textColor);
        dataSet.setValueTextSize(10f);

        LineChart chart = binding.weightChart;
        chart.setData(new LineData(dataSet));

        chart.setDrawGridBackground(false);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDragEnabled(true);
        chart.setExtraBottomOffset(8f);

        chart.getAxisLeft().setTextColor(textColor);
        chart.getAxisLeft().setGridColor(gridColor);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setDrawAxisLine(false);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(textColor);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(Math.min(labels.size(), 5), false);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                int index = Math.round(value);
                if (index < 0 || index >= labels.size()) {
                    return "";
                }
                return labels.get(index);
            }
        });

        chart.invalidate();
    }

    /** "2026-11-26" -> "26/11" to keep the x-axis compact. */
    private static String shortDate(String iso) {
        Calendar calendar = DateUtils.parseIso(iso);
        if (calendar == null) {
            return "";
        }
        return new SimpleDateFormat("dd/MM", Locale.getDefault()).format(calendar.getTime());
    }

    @Override
    public void onEdit(Record record) {
        AddRecordActivity.start(requireContext(), petId, Record.TYPE_WEIGHT, record.id);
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
                loadWeights();
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
