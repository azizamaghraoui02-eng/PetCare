package com.example.petcare.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A PetCare account. The plain password is NEVER stored: only the salt and the
 * PBKDF2 hash (both Base64 encoded) are kept here.
 */
@Entity(tableName = "users", indices = {@Index(value = "email", unique = true)})
public class User {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    @NonNull
    public String email;

    /** 16 random bytes, Base64 encoded, unique for each user. */
    @NonNull
    public String salt;

    /** PBKDF2WithHmacSHA256(password, salt, iterations), Base64 encoded. */
    @NonNull
    public String passwordHash;

    /** Stored so old accounts keep working if the cost is increased later. */
    public int iterations;

    public long createdAt;

    public User(@NonNull String name, @NonNull String email, @NonNull String salt,
                @NonNull String passwordHash, int iterations, long createdAt) {
        this.name = name;
        this.email = email;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.iterations = iterations;
        this.createdAt = createdAt;
    }
}
