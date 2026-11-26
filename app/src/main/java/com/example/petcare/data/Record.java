package com.example.petcare.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * One health record. A single table stores the four types (vaccine, visit,
 * medication, weight) instead of four tables: the "type" column tells which
 * fields are used.
 *
 * vaccine    : name, date (given), endDate (next due)
 * visit      : name (reason), date, value (cost), vetName, notes
 * medication : name, dose, date (start), endDate (end)
 * weight     : date, value (kg)
 */
@Entity(
        tableName = "records",
        foreignKeys = @ForeignKey(
                entity = Pet.class,
                parentColumns = "id",
                childColumns = "petId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("petId"), @Index(value = {"petId", "type"})})
public class Record {

    public static final String TYPE_VACCINE = "vaccine";
    public static final String TYPE_VISIT = "visit";
    public static final String TYPE_MEDICATION = "medication";
    public static final String TYPE_WEIGHT = "weight";

    public static final String[] ALL_TYPES = {
            TYPE_VACCINE, TYPE_VISIT, TYPE_MEDICATION, TYPE_WEIGHT
    };

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long petId;

    @NonNull
    public String type;

    public String name;

    /** Main date: date given / visit date / start date / weight date (ISO). */
    public String date;

    /** Next due date for a vaccine, end date for a medication (ISO). */
    public String endDate;

    /** Weight in kg, or cost of a visit. */
    public double value;

    public String dose;

    public String vetName;

    public String notes;

    public long createdAt;

    public Record(long petId, @NonNull String type) {
        this.petId = petId;
        this.type = type;
    }
}
