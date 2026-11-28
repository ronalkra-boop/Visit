package com.example.visits.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisit(visit: Visit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(visits: List<Visit>)

    @Update
    suspend fun updateVisit(visit: Visit)

    @Query("SELECT * FROM visits ORDER BY date DESC")
    fun getAllVisits(): Flow<List<Visit>>

    @Query("SELECT * FROM visits WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun getVisitsByDateRange(startDate: Long, endDate: Long): Flow<List<Visit>>

    @Delete
    suspend fun deleteVisit(visit: Visit)

    @Query("DELETE FROM visits WHERE id = :id")
    suspend fun deleteById(id: String)
}
