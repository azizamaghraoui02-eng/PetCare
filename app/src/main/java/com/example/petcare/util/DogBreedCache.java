package com.example.petcare.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.petcare.net.DogBreed;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * The Dog CEO breed list almost never changes, so it is downloaded once and
 * saved as JSON in SharedPreferences. After that the breed dropdown works
 * without internet.
 */
public final class DogBreedCache {

    private static final String PREFS = "dog_breed_cache";
    private static final String KEY_BREEDS = "breeds_json";
    private static final Type LIST_TYPE = new TypeToken<List<DogBreed>>() {
    }.getType();
    private static final Gson GSON = new Gson();

    private DogBreedCache() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<DogBreed> get(Context context) {
        String json = prefs(context).getString(KEY_BREEDS, null);
        if (json == null) {
            return new ArrayList<>();
        }
        List<DogBreed> breeds = GSON.fromJson(json, LIST_TYPE);
        return breeds == null ? new ArrayList<>() : breeds;
    }

    public static void save(Context context, List<DogBreed> breeds) {
        prefs(context).edit().putString(KEY_BREEDS, GSON.toJson(breeds)).apply();
    }

    public static List<String> displayNames(List<DogBreed> breeds) {
        List<String> names = new ArrayList<>(breeds.size());
        for (DogBreed breed : breeds) {
            names.add(breed.display);
        }
        return names;
    }

    /** @return the Dog CEO path ("afghan/hound") or null for an unknown breed. */
    public static String pathFor(Context context, String display) {
        if (display == null) {
            return null;
        }
        String wanted = display.trim();
        for (DogBreed breed : get(context)) {
            if (breed.display.equalsIgnoreCase(wanted)) {
                return breed.path;
            }
        }
        return null;
    }
}
