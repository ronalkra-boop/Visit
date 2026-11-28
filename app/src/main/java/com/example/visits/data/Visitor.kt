package com.example.visits.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Keep
@Serializable
@Entity(tableName = "visitors")
data class Visitor(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val address: String = "",
    val esNuevo: Boolean = false,
    val esMiembro: Boolean = false,
    val isChristian: Boolean = false,
    val previousChurch: String = "",
    val photoUrl: String? = null,
    val firstVisitDate: Long = System.currentTimeMillis(),
    val birthday: Long? = null,
    val notes: String = "",
    val isChild: Boolean = false
)
