package com.example.petcare.net;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Gives access to the two free public APIs used by the app:
 * - Dog CEO (https://dog.ceo) for the dog breed list and breed photos
 * - Wikipedia REST API for breed summaries
 * No API key is needed for either of them.
 */
public final class ApiClient {

    /** Wikipedia asks clients to identify themselves. */
    public static final String USER_AGENT = "PetCare/1.0 (student project)";

    private static DogCeoApi dogApi;
    private static WikipediaApi wikipediaApi;

    private ApiClient() {
    }

    /** Dog CEO (https://dog.ceo): dog breed list and random breed photos. */
    public static synchronized DogCeoApi dog() {
        if (dogApi == null) {
            dogApi = new Retrofit.Builder()
                    .baseUrl("https://dog.ceo/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(DogCeoApi.class);
        }
        return dogApi;
    }

    /** Wikipedia REST API: short summary of a breed article. */
    public static synchronized WikipediaApi wikipedia() {
        if (wikipediaApi == null) {
            wikipediaApi = new Retrofit.Builder()
                    .baseUrl("https://en.wikipedia.org/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(WikipediaApi.class);
        }
        return wikipediaApi;
    }
}
