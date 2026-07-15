package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "completed_tasks")
data class CompletedTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phoneOrEmail: String,
    val taskId: Int,
    val earnedReward: Double,
    val completedAt: Long = System.currentTimeMillis()
)
