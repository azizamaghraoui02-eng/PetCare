package com.example.petcare.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Small wrapper around SharedPreferences.
 * The session only contains the user id (never the password or the hash).
 * It also keeps the theme choice and the login lockout counters.
 */
public final class SessionManager {

    private static final String PREFS = "petcare_prefs";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_FAILED_ATTEMPTS = "failed_attempts";
    private static final String KEY_LOCK_UNTIL = "lock_until";

    /** 5 wrong passwords lock the form for 30 seconds. */
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MS = 30_000L;

    private SessionManager() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------- Session ----------

    public static long getUserId(Context context) {
        return prefs(context).getLong(KEY_USER_ID, -1L);
    }

    public static void saveSession(Context context, long userId) {
        prefs(context).edit().putLong(KEY_USER_ID, userId).apply();
    }

    public static void logout(Context context) {
        prefs(context).edit().remove(KEY_USER_ID).apply();
    }

    // ---------- Theme (used by the Settings screen) ----------

    public static int getThemeMode(Context context) {
        return prefs(context).getInt(KEY_THEME, androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static void saveThemeMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_THEME, mode).apply();
    }

    // ---------- Login lockout ----------

    public static long lockRemainingSeconds(Context context) {
        long remaining = prefs(context).getLong(KEY_LOCK_UNTIL, 0L) - System.currentTimeMillis();
        return remaining > 0 ? (remaining / 1000) + 1 : 0;
    }

    /**
     * Increments the failure counter and starts a 30 second lock at the 5th
     * failed attempt.
     *
     * @return true when the form is now locked.
     */
    public static boolean recordFailedAttempt(Context context) {
        SharedPreferences p = prefs(context);
        long now = System.currentTimeMillis();
        long lockUntil = p.getLong(KEY_LOCK_UNTIL, 0L);

        // A previous lock that has expired: start counting again from zero.
        int attempts = lockUntil > 0 && lockUntil <= now ? 0 : p.getInt(KEY_FAILED_ATTEMPTS, 0);
        attempts++;

        if (attempts >= MAX_ATTEMPTS) {
            p.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCK_UNTIL, now + LOCK_DURATION_MS)
                    .apply();
            return true;
        }
        p.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).apply();
        return false;
    }

    public static void clearFailedAttempts(Context context) {
        prefs(context).edit()
                .remove(KEY_FAILED_ATTEMPTS)
                .remove(KEY_LOCK_UNTIL)
                .apply();
    }
}
