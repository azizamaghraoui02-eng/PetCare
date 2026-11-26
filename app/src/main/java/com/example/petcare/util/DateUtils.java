package com.example.petcare.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Dates are stored in Room as ISO text ("2026-11-26") so they sort correctly.
 * Formatting for the screen uses a readable form ("26 Nov 2026").
 */
public final class DateUtils {

    public static final String ISO_PATTERN = "yyyy-MM-dd";
    private static final String DISPLAY_PATTERN = "dd MMM yyyy";

    private DateUtils() {
    }

    public static String todayIso() {
        return toIso(Calendar.getInstance());
    }

    public static String toIso(Calendar calendar) {
        return new SimpleDateFormat(ISO_PATTERN, Locale.US).format(calendar.getTime());
    }

    public static String toIso(Date date) {
        return new SimpleDateFormat(ISO_PATTERN, Locale.US).format(date);
    }

    /** @return null when the text is not a valid ISO date. */
    public static Calendar parseIso(String iso) {
        if (iso == null || iso.isEmpty()) {
            return null;
        }
        try {
            Date date = new SimpleDateFormat(ISO_PATTERN, Locale.US).parse(iso);
            if (date == null) {
                return null;
            }
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            return calendar;
        } catch (ParseException e) {
            return null;
        }
    }

    public static String toDisplay(String iso) {
        Calendar calendar = parseIso(iso);
        if (calendar == null) {
            return "";
        }
        return new SimpleDateFormat(DISPLAY_PATTERN, Locale.getDefault())
                .format(calendar.getTime());
    }

    /** Number of days between today and the date: negative = in the past. */
    public static int daysFromToday(String iso) {
        Calendar target = parseIso(iso);
        if (target == null) {
            return 0;
        }
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        target.set(Calendar.HOUR_OF_DAY, 0);
        target.set(Calendar.MINUTE, 0);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);
        long diff = target.getTimeInMillis() - today.getTimeInMillis();
        return (int) (diff / (24L * 60L * 60L * 1000L));
    }

    public static boolean isFuture(String iso) {
        return daysFromToday(iso) > 0;
    }

    /** Human readable age computed from the birth date. */
    public static String age(String birthDateIso) {
        Calendar birth = parseIso(birthDateIso);
        if (birth == null) {
            return "";
        }
        Calendar now = Calendar.getInstance();
        if (birth.after(now)) {
            return "0 d";
        }

        int years = now.get(Calendar.YEAR) - birth.get(Calendar.YEAR);
        int months = now.get(Calendar.MONTH) - birth.get(Calendar.MONTH);
        int days = now.get(Calendar.DAY_OF_MONTH) - birth.get(Calendar.DAY_OF_MONTH);
        if (days < 0) {
            months--;
        }
        if (months < 0) {
            years--;
            months += 12;
        }

        if (years > 0) {
            return years + " y " + months + " m";
        }
        if (months > 0) {
            return months + " m";
        }
        int computedDays = daysFromToday(birthDateIso) * -1;
        return Math.max(computedDays, 0) + " d";
    }
}
