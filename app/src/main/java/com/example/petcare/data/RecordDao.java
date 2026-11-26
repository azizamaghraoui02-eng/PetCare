package com.example.petcare.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Data access object for health records. All queries are parameterized and
 * filtered by pet (and the pet is always checked against the logged-in user).
 */
@Dao
public interface RecordDao {

    @Insert
    long insert(Record record);

    @Update
    void update(Record record);

    @Delete
    void delete(Record record);

    @Query("SELECT * FROM records WHERE petId = :petId AND type = :type ORDER BY date DESC")
    List<Record> findByPetAndType(long petId, String type);

    @Query("SELECT * FROM records WHERE id = :recordId AND petId = :petId LIMIT 1")
    Record findByIdForPet(long recordId, long petId);

    @Query("SELECT * FROM records WHERE petId = :petId")
    List<Record> findByPet(long petId);
}
