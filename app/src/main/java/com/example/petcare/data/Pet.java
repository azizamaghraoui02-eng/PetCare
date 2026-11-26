package com.example.petcare.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A pet that belongs to one user. The foreign key guarantees that a pet is
 * removed automatically when its user is deleted (CASCADE).
 */
@Entity(
        tableName = "pets",
        foreignKeys = @ForeignKey(
                entity = User.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("userId")})
public class Pet {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String name;

    /** dog, cat, bird or other. */
    @NonNull
    public String species;

    public String breed;

    /** Birth date stored as ISO text (yyyy-MM-dd) for easy sorting. */
    public String birthDate;

    public String sex;

    /** Absolute path of the picture copied into the app's internal storage. */
    public String photoPath;

    public long createdAt;

    public Pet(long userId, @NonNull String name, @NonNull String species, String breed,
               String birthDate, String sex, String photoPath, long createdAt) {
        this.userId = userId;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.birthDate = birthDate;
        this.sex = sex;
        this.photoPath = photoPath;
        this.createdAt = createdAt;
    }
}
