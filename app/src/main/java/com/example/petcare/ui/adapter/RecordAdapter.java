package com.example.petcare.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petcare.R;
import com.example.petcare.data.Record;
import com.example.petcare.databinding.ItemRecordBinding;
import com.example.petcare.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows one card per health record inside a tab. The same layout is reused for
 * the four types: the title, subtitle and extra line are built differently
 * from the fields of each record.
 */
public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.RecordViewHolder> {

    public interface Listener {
        void onEdit(Record record);

        void onDelete(Record record);
    }

    private final List<Record> records = new ArrayList<>();
    private final Listener listener;

    public RecordAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Record> newRecords) {
        records.clear();
        records.addAll(newRecords);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RecordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRecordBinding binding = ItemRecordBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new RecordViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordViewHolder holder, int position) {
        holder.bind(records.get(position));
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    class RecordViewHolder extends RecyclerView.ViewHolder {

        private final ItemRecordBinding binding;

        RecordViewHolder(ItemRecordBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.editButton.setOnClickListener(v -> listener.onEdit(
                    records.get(getBindingAdapterPosition())));
            binding.deleteButton.setOnClickListener(v -> listener.onDelete(
                    records.get(getBindingAdapterPosition())));
        }

        void bind(Record record) {
            Context context = binding.getRoot().getContext();
            String date = DateUtils.toDisplay(record.date);
            binding.recordExtra.setVisibility(View.VISIBLE);

            switch (record.type) {
                case Record.TYPE_VACCINE:
                    binding.recordTitle.setText(record.name);
                    binding.recordSubtitle.setText(
                            context.getString(R.string.record_given, date));
                    setExtra(context.getString(R.string.record_next_due,
                            DateUtils.toDisplay(record.endDate)), isBlank(record.endDate));
                    break;

                case Record.TYPE_VISIT:
                    binding.recordTitle.setText(record.name);
                    String vet = isBlank(record.vetName) ? "" : " · " + record.vetName;
                    binding.recordSubtitle.setText(date + vet);
                    setExtra(context.getString(R.string.record_cost, formatNumber(record.value)),
                            record.value <= 0);
                    break;

                case Record.TYPE_MEDICATION:
                    binding.recordTitle.setText(record.name);
                    String dose = isBlank(record.dose) ? "" : record.dose + " · ";
                    binding.recordSubtitle.setText(
                            dose + context.getString(R.string.record_start, date));
                    setExtra(context.getString(R.string.record_end,
                            DateUtils.toDisplay(record.endDate)), isBlank(record.endDate));
                    break;

                default: // weight
                    binding.recordTitle.setText(context.getString(
                            R.string.record_weight, formatNumber(record.value)));
                    binding.recordSubtitle.setText(date);
                    binding.recordExtra.setVisibility(View.GONE);
                    break;
            }
        }

        private void setExtra(String text, boolean hide) {
            binding.recordExtra.setVisibility(hide ? View.GONE : View.VISIBLE);
            binding.recordExtra.setText(text);
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isEmpty();
    }

    /** 5.0 -> "5", 4.25 -> "4.25" (keeps the list compact). */
    public static String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
