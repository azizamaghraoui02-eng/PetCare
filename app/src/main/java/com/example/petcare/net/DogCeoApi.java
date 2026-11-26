package com.example.petcare.net;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

/**
 * Dog CEO endpoints (free, MIT, no key):
 * GET https://dog.ceo/api/breeds/list/all
 * GET https://dog.ceo/api/breed/{breed}/images/random
 */
public interface DogCeoApi {

    @GET("api/breeds/list/all")
    Call<DogBreedsResponse> listAllBreeds();

    /** @param breedPath "hound/afghan" for a sub-breed, "labrador" for a breed. */
    @GET("api/breed/{breed}/images/random")
    Call<DogImageResponse> randomBreedImage(@Path("breed") String breedPath);
}
