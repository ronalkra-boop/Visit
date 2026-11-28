package com.example.visits.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class MemberLastVisitRow(
    @Embedded val visitor: Visitor,
    val lastVisitDate: Long?
)

@Dao
interface VisitorDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisitor(visitor: Visitor)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(visitors: List<Visitor>)

    @Query("SELECT * FROM visitors ORDER BY name ASC")
    fun getAllVisitors(): Flow<List<Visitor>>

    @Query(
        """
        SELECT visitors.*, MAX(visits.date) AS lastVisitDate
        FROM visitors
        LEFT JOIN attendance ON visitors.id = attendance.visitorId
        LEFT JOIN visits ON attendance.visitId = visits.id
        WHERE visitors.esMiembro = 1
        GROUP BY visitors.id
        ORDER BY COALESCE(MAX(visits.date), 0) ASC, visitors.name ASC
        """
    )
    fun getMembersWithLastVisit(): Flow<List<MemberLastVisitRow>>

    @Delete
    suspend fun deleteVisitor(visitor: Visitor)

    @Query("DELETE FROM visitors WHERE id = :id")
    suspend fun deleteById(id: String)

    @Update
    suspend fun updateVisitor(visitor: Visitor)
}
