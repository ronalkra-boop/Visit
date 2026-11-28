package com.example.visits.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Keep
@Serializable
@Entity(tableName = "visits")
data class Visit(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val date: Long = System.currentTimeMillis(),
    val serviceName: String = "",
    val memberAdultCount: Int = 0,
    val memberChildCount: Int = 0,
    val newVisitorAdultCount: Int = 0,
    val newVisitorChildCount: Int = 0,
    val notes: String = ""
) {
    val totalAttendance: Int
        get() = memberAdultCount + memberChildCount + newVisitorAdultCount + newVisitorChildCount

    val totalMembers: Int
        get() = memberAdultCount + memberChildCount

    val totalNewVisitors: Int
        get() = newVisitorAdultCount + newVisitorChildCount

    val totalAdults: Int
        get() = memberAdultCount + newVisitorAdultCount

    val totalChildren: Int
        get() = memberChildCount + newVisitorChildCount
}
