package com.example.visits.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: Attendance)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attendance: List<Attendance>)

    @Delete
    suspend fun deleteAttendance(attendance: Attendance)

    @Query("DELETE FROM attendance WHERE visitId = :visitId AND visitorId = :visitorId")
    suspend fun deleteByIds(visitId: String, visitorId: String)

    @Query("SELECT * FROM attendance")
    fun getAllAttendance(): Flow<List<Attendance>>

    @Query("SELECT visitorId FROM attendance WHERE visitId = :visitId")
    fun getVisitorsForVisit(visitId: String): Flow<List<String>>

    @Query("SELECT visitors.* FROM visitors INNER JOIN attendance ON visitors.id = attendance.visitorId WHERE attendance.visitId = :visitId ORDER BY visitors.name ASC")
    fun getFullVisitorsForVisit(visitId: String): Flow<List<Visitor>>

    @Query("SELECT visits.* FROM visits INNER JOIN attendance ON visits.id = attendance.visitId WHERE attendance.visitorId = :visitorId ORDER BY visits.date DESC")
    fun getVisitsForVisitor(visitorId: String): Flow<List<Visit>>
}
