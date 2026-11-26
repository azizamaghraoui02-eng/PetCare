package com.example.petcare.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.petcare.databinding.ActivityMainBinding;

/**
 * Temporary home screen created while the project is being set up.
 * It will become the pets list in the next steps.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
    }
}
