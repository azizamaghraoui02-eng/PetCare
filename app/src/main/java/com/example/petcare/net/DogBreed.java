package com.example.petcare.net;

/**
 * One dog breed ready for the dropdown: what the user reads ("Afghan hound")
 * and the path used by the Dog CEO API ("afghan/hound").
 */
public class DogBreed {

    public String display;
    public String path;

    public DogBreed() {
    }

    public DogBreed(String display, String path) {
        this.display = display;
        this.path = path;
    }
}
