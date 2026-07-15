package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val reward: Double,
    val type: String, // "INSTALL", "SURVEY", "SIGNUP", "VIDEO"
    val externalUrl: String,
    val isCustomAdminTask: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
