package com.example.petcare.net;

/**
 * JSON of GET /api/breed/{breed}/images/random:
 * { "message": "https://images.dog.ceo/breeds/...jpg", "status": "success" }
 */
public class DogImageResponse {

    public String message;
    public String status;
}
