package com.example.petcare.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.petcare.R;
import com.example.petcare.data.Pet;
import com.example.petcare.databinding.ItemPetBinding;
import com.example.petcare.util.DateUtils;
import com.example.petcare.util.PetUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that shows one card per pet (2 columns grid).
 */
public class PetAdapter extends RecyclerView.Adapter<PetAdapter.PetViewHolder> {

    public interface Listener {
        void onPetClick(Pet pet);

        void onPetLongClick(Pet pet);
    }

    private final List<Pet> pets = new ArrayList<>();
    private final Listener listener;

    // Each card gets a different pastel colour, cycling through this list.
    private static final int[] CARD_COLORS = {
            R.color.card_soft_blue,
            R.color.card_soft_pink,
            R.color.card_soft_mint,
            R.color.card_soft_lilac,
            R.color.card_soft_gold
    };

    public PetAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Pet> newPets) {
        pets.clear();
        pets.addAll(newPets);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPetBinding binding = ItemPetBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new PetViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PetViewHolder holder, int position) {
        holder.bind(pets.get(position), position);
    }

    @Override
    public int getItemCount() {
        return pets.size();
    }

    class PetViewHolder extends RecyclerView.ViewHolder {

        private final ItemPetBinding binding;

        PetViewHolder(ItemPetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> listener.onPetClick(
                    pets.get(getBindingAdapterPosition())));
            binding.getRoot().setOnLongClickListener(v -> {
                listener.onPetLongClick(pets.get(getBindingAdapterPosition()));
                return true;
            });
        }

        void bind(Pet pet, int position) {
            Context context = binding.getRoot().getContext();
            binding.getRoot().setCardBackgroundColor(
                    ContextCompat.getColor(context, CARD_COLORS[position % CARD_COLORS.length]));
            binding.petName.setText(pet.name);

            String species = PetUtils.speciesLabel(context, pet.species);
            String subtitle = (pet.breed == null || pet.breed.isEmpty())
                    ? species
                    : pet.breed + " · " + species;
            binding.petSubtitle.setText(subtitle);

            String age = DateUtils.age(pet.birthDate);
            if (age.isEmpty()) {
                binding.petAge.setVisibility(View.GONE);
            } else {
                binding.petAge.setVisibility(View.VISIBLE);
                binding.petAge.setText(age);
            }

            if (pet.photoPath != null && new File(pet.photoPath).exists()) {
                binding.petPhoto.setImageTintList(null);
                binding.petPhoto.setPadding(0, 0, 0, 0);
                Glide.with(binding.petPhoto)
                        .load(new File(pet.photoPath))
                        .centerCrop()
                        .into(binding.petPhoto);
            } else {
                binding.petPhoto.setImageResource(R.drawable.ic_paw);
                binding.petPhoto.setImageTintList(
                        ContextCompat.getColorStateList(context, R.color.primary));
                int padding = (int) (20 * context.getResources().getDisplayMetrics().density);
                binding.petPhoto.setPadding(padding, padding, padding, padding);
            }
        }
    }
}
