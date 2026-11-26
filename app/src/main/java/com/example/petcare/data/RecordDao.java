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

    /**
     * Records of one user whose end date (vaccine due / medication end) falls
     * inside the reminder window. The JOIN makes sure the pet belongs to the
     * user, like every other query of the app.
     */
    @Query("SELECT r.* FROM records r INNER JOIN pets p ON p.id = r.petId"
            + " WHERE p.userId = :userId AND r.type = :type"
            + " AND r.endDate IS NOT NULL AND r.endDate >= :from AND r.endDate <= :to")
    List<Record> findUpcomingByEndDate(long userId, String type, String from, String to);

    /** Records of one user whose main date (visit date) is in the window. */
    @Query("SELECT r.* FROM records r INNER JOIN pets p ON p.id = r.petId"
            + " WHERE p.userId = :userId AND r.type = :type"
            + " AND r.date >= :from AND r.date <= :to")
    List<Record> findUpcomingByDate(long userId, String type, String from, String to);
}
