package com.example.petcare.util;

import android.content.Context;

import com.example.petcare.R;

/**
 * Helpers for displaying a pet in the UI.
 */
public final class PetUtils {

    private PetUtils() {
    }

    /** "dog" -> "Dog"; unknown values fall back to "Other". */
    public static String speciesLabel(Context context, String species) {
        if (species == null) {
            return context.getString(R.string.species_other);
        }
        switch (species) {
            case "dog":
                return context.getString(R.string.species_dog);
            case "cat":
                return context.getString(R.string.species_cat);
            case "bird":
                return context.getString(R.string.species_bird);
            default:
                return context.getString(R.string.species_other);
        }
    }
}
