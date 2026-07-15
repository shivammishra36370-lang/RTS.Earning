package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EarningDao {

    // --- USER QUERIES ---
    @Query("SELECT * FROM users WHERE phoneOrEmail = :phoneOrEmail LIMIT 1")
    suspend fun getUser(phoneOrEmail: String): User?

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    fun getActiveUserFlow(): Flow<User?>

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    suspend fun getActiveUser(): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Query("UPDATE users SET isLoggedIn = 0")
    suspend fun logoutAllUsers()

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun getAllUsersFlow(): Flow<List<User>>


    // --- TASK QUERIES ---
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasksFlow(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Int): Task?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)


    // --- COMPLETED TASKS ---
    @Query("SELECT * FROM completed_tasks WHERE phoneOrEmail = :phoneOrEmail ORDER BY completedAt DESC")
    fun getCompletedTasksForUserFlow(phoneOrEmail: String): Flow<List<CompletedTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletedTask(completedTask: CompletedTask)


    // --- TYPING SUBMISSIONS ---
    @Query("SELECT * FROM typing_submissions WHERE phoneOrEmail = :phoneOrEmail ORDER BY submittedAt DESC")
    fun getTypingSubmissionsForUserFlow(phoneOrEmail: String): Flow<List<TypingSubmission>>

    @Query("SELECT * FROM typing_submissions ORDER BY submittedAt DESC")
    fun getAllTypingSubmissionsFlow(): Flow<List<TypingSubmission>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTypingSubmission(submission: TypingSubmission)


    // --- WITHDRAWAL REQUESTS ---
    @Query("SELECT * FROM withdrawal_requests WHERE phoneOrEmail = :phoneOrEmail ORDER BY requestedAt DESC")
    fun getWithdrawalRequestsForUserFlow(phoneOrEmail: String): Flow<List<WithdrawalRequest>>

    @Query("SELECT * FROM withdrawal_requests ORDER BY requestedAt DESC")
    fun getAllWithdrawalRequestsFlow(): Flow<List<WithdrawalRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawalRequest(request: WithdrawalRequest)

    @Update
    suspend fun updateWithdrawalRequest(request: WithdrawalRequest)
}
