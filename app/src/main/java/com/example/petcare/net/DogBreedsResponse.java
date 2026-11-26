package com.example.petcare.net;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * JSON of GET /api/breeds/list/all:
 * { "message": { "afghan": ["hound"], "labrador": [] }, "status": "success" }
 * Gson fills the public fields directly.
 */
public class DogBreedsResponse {

    /** Sub-breeds that come after the breed name ("Afghan hound"). */
    private static final List<String> SUFFIX_WORDS = Arrays.asList(
            "hound", "terrier", "spaniel", "retriever", "pointer", "setter",
            "collie", "sheepdog", "mastiff", "greyhound", "foxhound",
            "wolfhound", "deerhound", "bloodhound", "elkhound", "coonhound");

    public Map<String, List<String>> message;
    public String status;

    /**
     * Turns the nested map into readable breed names:
     * {"afghan":["hound"]} -> "Afghan hound" (path "afghan/hound"),
     * {"bulldog":["french"]} -> "French bulldog" (path "bulldog/french").
     */
    public static List<DogBreed> flatten(Map<String, List<String>> message) {
        List<DogBreed> breeds = new ArrayList<>();
        if (message == null) {
            return breeds;
        }
        for (Map.Entry<String, List<String>> entry : message.entrySet()) {
            String breed = entry.getKey();
            List<String> subBreeds = entry.getValue();
            if (subBreeds == null || subBreeds.isEmpty()) {
                breeds.add(new DogBreed(capitalize(breed), breed));
            } else {
                for (String subBreed : subBreeds) {
                    boolean suffix = SUFFIX_WORDS.contains(subBreed.toLowerCase(Locale.US));
                    String words = suffix ? breed + " " + subBreed : subBreed + " " + breed;
                    breeds.add(new DogBreed(capitalize(words), breed + "/" + subBreed));
                }
            }
        }
        Collections.sort(breeds, (a, b) -> a.display.compareToIgnoreCase(b.display));
        return breeds;
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
