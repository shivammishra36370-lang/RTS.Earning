package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "withdrawal_requests")
data class WithdrawalRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phoneOrEmail: String,
    val fullName: String,
    val upiId: String,
    val amount: Double,
    val status: String, // "PENDING", "APPROVED", "REJECTED"
    val requestedAt: Long = System.currentTimeMillis(),
    val processedAt: Long? = null,
    val rejectionReason: String? = null
)
