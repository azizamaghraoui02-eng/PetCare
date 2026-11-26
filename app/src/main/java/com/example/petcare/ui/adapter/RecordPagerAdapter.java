package com.example.petcare.ui.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.petcare.data.Record;
import com.example.petcare.ui.fragment.RecordsFragment;
import com.example.petcare.ui.fragment.WeightFragment;

/**
 * Provides the four tabs of the pet details screen: vaccines, vet visits,
 * medications and weight. The tab order matches the TabLayout titles.
 */
public class RecordPagerAdapter extends FragmentStateAdapter {

    private static final String[] TYPES = {
            Record.TYPE_VACCINE, Record.TYPE_VISIT,
            Record.TYPE_MEDICATION, Record.TYPE_WEIGHT
    };

    private final long petId;

    public RecordPagerAdapter(@NonNull FragmentActivity activity, long petId) {
        super(activity);
        this.petId = petId;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        String type = TYPES[position];
        if (Record.TYPE_WEIGHT.equals(type)) {
            return WeightFragment.newInstance(petId);
        }
        return RecordsFragment.newInstance(petId, type);
    }

    @Override
    public int getItemCount() {
        return TYPES.length;
    }
}
