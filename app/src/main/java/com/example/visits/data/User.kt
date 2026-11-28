package com.example.visits.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Keep
@Serializable
@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val username: String = "",
    val passwordHash: String = "",
    val isAdmin: Boolean = false // true = Administrador, false = Equipo / Registrador
)
