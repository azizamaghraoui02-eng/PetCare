package com.example.petcare.net;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Gives access to the free public APIs used by the app.
 * No API key is needed for any of them.
 */
public final class ApiClient {

    /** Some APIs ask clients to identify themselves. */
    public static final String USER_AGENT = "PetCare/1.0 (student project)";

    private static DogCeoApi dogApi;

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
}
