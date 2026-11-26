package com.example.petcare.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

/**
 * Data access object for the users table.
 * Every query uses parameters (:email) - never string concatenation.
 */
@Dao
public interface UserDao {

    @Insert
    long insert(User user);

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    @Query("SELECT COUNT(*) FROM users WHERE email = :email")
    int countByEmail(String email);

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    User findById(long userId);
}
