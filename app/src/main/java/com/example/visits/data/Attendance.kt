package com.example.visits.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlinx.serialization.Serializable

@Keep
@Serializable
@Entity(
    tableName = "attendance",
    primaryKeys = ["visitId", "visitorId"],
    foreignKeys = [
        ForeignKey(
            entity = Visit::class,
            parentColumns = ["id"],
            childColumns = ["visitId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Visitor::class,
            parentColumns = ["id"],
            childColumns = ["visitorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("visitorId")]
)
data class Attendance(
    val visitId: String = "",
    val visitorId: String = ""
) {
    constructor() : this("", "")
}
