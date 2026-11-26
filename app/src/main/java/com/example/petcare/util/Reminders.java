package com.example.petcare.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.petcare.R;
import com.example.petcare.worker.ReminderWorker;

import java.util.concurrent.TimeUnit;

/**
 * Notification channel and WorkManager scheduling for the reminders.
 * A periodic job runs once a day, and a one-off check also runs when the
 * home screen opens so the user sees due reminders immediately.
 */
public final class Reminders {

    public static final String CHANNEL_ID = "petcare_reminders";

    private static final String WORK_DAILY = "daily_reminders";
    private static final String WORK_CHECK = "reminder_check";

    private Reminders() {
    }

    /** Notification channels are required since Android 8 (API 26). */
    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.notif_channel_description));
        manager.createNotificationChannel(channel);
    }

    /** Registers the daily background job (WorkManager survives reboots). */
    public static void scheduleDaily(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ReminderWorker.class, 1, TimeUnit.DAYS).build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_DAILY, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /** Runs the same check right now (called when the home screen opens). */
    public static void checkNow(Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class).build();
        WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_CHECK, ExistingWorkPolicy.REPLACE, request);
    }
}
