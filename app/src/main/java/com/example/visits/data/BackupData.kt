package com.example.visits.data

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

@Keep
@Serializable
data class BackupData(
    val visits: List<Visit> = emptyList(),
    val visitors: List<Visitor> = emptyList(),
    val attendance: List<Attendance> = emptyList(),
    val exportedAt: Long = System.currentTimeMillis(),
    val churchName: String = ""
)
