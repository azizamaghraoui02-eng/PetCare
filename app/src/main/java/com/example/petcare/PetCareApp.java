package com.example.petcare;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.petcare.util.SessionManager;

/**
 * Application entry point: applies the saved Light / Dark / System theme
 * before any screen is created.
 */
public class PetCareApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(SessionManager.getThemeMode(this));
    }
}
