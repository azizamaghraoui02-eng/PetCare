package com.example.petcare.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * Single Room database for the whole app. Room generates the SQLite code from
 * the entities and DAOs at compile time.
 */
@Database(entities = {User.class, Pet.class, Record.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract UserDao userDao();

    public abstract PetDao petDao();

    public abstract RecordDao recordDao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "petcare.db")
                            .build();
                }
            }
        }
        return instance;
    }
}
