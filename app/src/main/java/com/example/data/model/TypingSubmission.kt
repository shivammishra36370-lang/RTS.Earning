package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "typing_submissions")
data class TypingSubmission(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phoneOrEmail: String,
    val captchaText: String,
    val userInput: String,
    val isCorrect: Boolean,
    val rewardEarned: Double,
    val submittedAt: Long = System.currentTimeMillis()
)
