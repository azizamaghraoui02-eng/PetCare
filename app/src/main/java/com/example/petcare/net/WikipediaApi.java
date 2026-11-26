package com.example.petcare.net;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Wikipedia REST API (free, no key). The User-Agent header is required by
 * Wikimedia's rules for API clients.
 */
public interface WikipediaApi {

    @GET("api/rest_v1/page/summary/{title}")
    Call<WikiSummary> summary(@Path("title") String title,
                              @Header("User-Agent") String userAgent);

    /** Used when the summary returns 404: find the closest page title. */
    @GET("w/rest.php/v1/search/title")
    Call<WikiSearchResponse> searchTitle(@Query("q") String query,
                                         @Query("limit") int limit,
                                         @Header("User-Agent") String userAgent);
}
