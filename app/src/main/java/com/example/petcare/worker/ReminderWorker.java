package com.example.petcare.worker;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.petcare.R;
import com.example.petcare.data.AppDatabase;
import com.example.petcare.data.Pet;
import com.example.petcare.data.Record;
import com.example.petcare.data.RecordDao;
import com.example.petcare.ui.MainActivity;
import com.example.petcare.util.DateUtils;
import com.example.petcare.util.Reminders;
import com.example.petcare.util.SessionManager;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Background job launched by WorkManager. It looks at the records of the
 * logged-in user and posts one notification for every vaccine that is due,
 * every vet visit and every medication end date inside the next 7 days.
 * The work runs in the background thread given by WorkManager, never on the
 * main thread, and it reads Room with the normal DAO queries.
 */
public class ReminderWorker extends Worker {

    /** Warn the user this many days before the date. */
    public static final int REMIND_DAYS = 7;

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();

        long userId = SessionManager.getUserId(context);
        if (userId == -1) {
            return Result.success(); // nobody is logged in
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return Result.success(); // Android 13+: the user refused notifications
        }

        String from = DateUtils.todayIso();
        Calendar lastDay = Calendar.getInstance();
        lastDay.add(Calendar.DAY_OF_MONTH, REMIND_DAYS);
        String to = DateUtils.toIso(lastDay);

        AppDatabase database = AppDatabase.get(context);
        RecordDao recordDao = database.recordDao();

        Map<Long, String> petNames = new HashMap<>();
        for (Pet pet : database.petDao().findByUser(userId)) {
            petNames.put(pet.id, pet.name);
        }

        Reminders.createChannel(context);
        notifyRecords(context, petNames,
                recordDao.findUpcomingByEndDate(userId, Record.TYPE_VACCINE, from, to), 0);
        notifyRecords(context, petNames,
                recordDao.findUpcomingByDate(userId, Record.TYPE_VISIT, from, to), 1);
        notifyRecords(context, petNames,
                recordDao.findUpcomingByEndDate(userId, Record.TYPE_MEDICATION, from, to), 2);
        return Result.success();
    }

    private void notifyRecords(Context context, Map<Long, String> petNames,
                               List<Record> records, int typeIndex) {
        for (Record record : records) {
            String petName = petNames.get(record.petId);
            if (petName == null) {
                continue;
            }

            String typeLabel;
            String text;
            switch (record.type) {
                case Record.TYPE_VISIT:
                    typeLabel = context.getString(R.string.notif_type_visit);
                    text = record.name == null || record.name.isEmpty()
                            ? context.getString(R.string.notif_visit, DateUtils.toDisplay(record.date))
                            : context.getString(R.string.notif_visit_reason,
                            record.name, DateUtils.toDisplay(record.date));
                    break;
                case Record.TYPE_MEDICATION:
                    typeLabel = context.getString(R.string.notif_type_medication);
                    text = context.getString(R.string.notif_medication,
                            orEmpty(record.name), DateUtils.toDisplay(record.endDate));
                    break;
                default:
                    typeLabel = context.getString(R.string.notif_type_vaccine);
                    text = context.getString(R.string.notif_vaccine,
                            orEmpty(record.name), DateUtils.toDisplay(record.endDate));
                    break;
            }

            Intent intent = new Intent(context, MainActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            NotificationCompat.Builder builder = new NotificationCompat.Builder(
                    context, Reminders.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_paw)
                    .setColor(ContextCompat.getColor(context, R.color.primary))
                    .setContentTitle(context.getString(R.string.notif_title, petName, typeLabel))
                    .setContentText(text)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);

            // The id depends on the record, so the same reminder replaces
            // yesterday's notification instead of stacking duplicates.
            int notificationId = (int) (record.id * 3 + typeIndex);
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        }
    }

    private static String orEmpty(String text) {
        return text == null ? "" : text;
    }
}
