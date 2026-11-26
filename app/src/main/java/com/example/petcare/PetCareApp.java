package com.example.petcare;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.petcare.util.Reminders;
import com.example.petcare.util.SessionManager;

/**
 * Application entry point: applies the saved Light / Dark / System theme
 * before any screen is created, and starts the daily reminder job.
 */
public class PetCareApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(SessionManager.getThemeMode(this));
        Reminders.createChannel(this);
        Reminders.scheduleDaily(this);
    }
}
