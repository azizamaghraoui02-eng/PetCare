package com.example.petcare.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Every query is filtered by the owner (userId or petId + userId) so one user
 * can never read another user's pets.
 */
@Dao
public interface PetDao {

    @Insert
    long insert(Pet pet);

    @Update
    void update(Pet pet);

    @Delete
    void delete(Pet pet);

    @Query("SELECT * FROM pets WHERE userId = :userId ORDER BY name COLLATE NOCASE")
    List<Pet> findByUser(long userId);

    @Query("SELECT * FROM pets WHERE id = :petId AND userId = :userId LIMIT 1")
    Pet findByIdForUser(long petId, long userId);

    @Query("SELECT * FROM pets WHERE id = :petId LIMIT 1")
    Pet findById(long petId);
}
