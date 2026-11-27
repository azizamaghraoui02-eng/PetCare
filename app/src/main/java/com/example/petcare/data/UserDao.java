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

    @Query("SELECT COUNT(*) FROM users WHERE email = :email AND id != :userId")
    int countByEmailExcept(String email, long userId);

    @Query("UPDATE users SET name = :name, email = :email WHERE id = :userId")
    int updateProfile(long userId, String name, String email);

    @Query("UPDATE users SET salt = :salt, passwordHash = :passwordHash, iterations = :iterations WHERE id = :userId")
    int updatePassword(long userId, String salt, String passwordHash, int iterations);
}
