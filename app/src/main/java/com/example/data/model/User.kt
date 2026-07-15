package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val phoneOrEmail: String,
    val fullName: String,
    val pin: String, // Security pin/password
    val balance: Double = 0.0,
    val upiId: String = "",
    val isLoggedIn: Boolean = false,
    val isAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
