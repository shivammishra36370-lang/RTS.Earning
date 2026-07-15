package com.example.data.repository

import com.example.data.local.EarningDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class EarningRepository(private val earningDao: EarningDao) {

    val activeUserFlow: Flow<User?> = earningDao.getActiveUserFlow()
    val allTasksFlow: Flow<List<Task>> = earningDao.getAllTasksFlow()
    val allUsersFlow: Flow<List<User>> = earningDao.getAllUsersFlow()
    val allTypingSubmissionsFlow: Flow<List<TypingSubmission>> = earningDao.getAllTypingSubmissionsFlow()
    val allWithdrawalRequestsFlow: Flow<List<WithdrawalRequest>> = earningDao.getAllWithdrawalRequestsFlow()

    suspend fun getActiveUser(): User? = earningDao.getActiveUser()

    // Initialize Default Tasks if they don't exist
    suspend fun initializeDefaultTasksIfNeeded() {
        val currentTasks = earningDao.getAllTasksFlow().firstOrNull() ?: emptyList()
        if (currentTasks.isEmpty()) {
            val defaultTasks = listOf(
                Task(
                    title = "Install Google Pay & Send $1",
                    description = "Download and set up Google Pay, link your bank, and complete your first transfer to claim your cash reward immediately.",
                    reward = 120.0,
                    type = "INSTALL",
                    externalUrl = "https://play.google.com/store/apps/details?id=com.google.android.apps.nbu.paisa.user"
                ),
                Task(
                    title = "Finance & Budgeting Opinion Survey",
                    description = "Participate in a simple 5-minute demographic survey about mobile banking. Make sure to complete all questions truthfully.",
                    reward = 45.0,
                    type = "SURVEY",
                    externalUrl = "https://docs.google.com/forms/d/e/1FAIpQLSfD_N7UWhcPlHjI8uVfXF1Wb7U9k-zUuO-h4kXWb_x-YnU_g/viewform"
                ),
                Task(
                    title = "Register on Binance Crypto Exchange",
                    description = "Create a verified account on Binance using your email/phone number. Complete standard identity checks to receive this task bonus.",
                    reward = 250.0,
                    type = "SIGNUP",
                    externalUrl = "https://www.binance.com"
                ),
                Task(
                    title = "Watch Promotional App Trailer",
                    description = "Watch the full video ad for the new RTS Cash app. Do not skip or close the screen early to earn points.",
                    reward = 15.0,
                    type = "VIDEO",
                    externalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
                )
            )
            for (task in defaultTasks) {
                earningDao.insertTask(task)
            }

            // Create a default admin user if no users exist
            val adminUser = earningDao.getUser("admin")
            if (adminUser == null) {
                earningDao.insertUser(
                    User(
                        phoneOrEmail = "admin",
                        fullName = "System Administrator",
                        pin = "Shivam8588@",
                        balance = 0.0,
                        isLoggedIn = false,
                        isAdmin = true
                    )
                )
            } else {
                if (adminUser.pin != "Shivam8588@") {
                    earningDao.insertUser(adminUser.copy(pin = "Shivam8588@"))
                }
            }

            // Ensure shivammishra36370@gmail.com is an admin if they exist
            val shivamUser = earningDao.getUser("shivammishra36370@gmail.com")
            if (shivamUser != null && !shivamUser.isAdmin) {
                earningDao.insertUser(shivamUser.copy(isAdmin = true))
            }
        }
    }

    suspend fun registerUser(phoneOrEmail: String, fullName: String, pin: String): Result<User> {
        val existing = earningDao.getUser(phoneOrEmail)
        if (existing != null) {
            return Result.failure(Exception("An account with this phone number or email already exists."))
        }
        val user = User(
            phoneOrEmail = phoneOrEmail,
            fullName = fullName,
            pin = pin,
            balance = 0.0,
            isLoggedIn = true,
            isAdmin = (phoneOrEmail == "admin" || phoneOrEmail == "9999999999" || phoneOrEmail == "shivammishra36370@gmail.com")
        )
        earningDao.logoutAllUsers()
        earningDao.insertUser(user)
        return Result.success(user)
    }

    suspend fun loginUser(phoneOrEmail: String, pin: String): Result<User> {
        val user = earningDao.getUser(phoneOrEmail)
            ?: return Result.failure(Exception("Account not found. Please sign up first."))
        
        if (user.pin != pin) {
            return Result.failure(Exception("Invalid security PIN. Please try again."))
        }

        val updatedUser = user.copy(
            isLoggedIn = true,
            isAdmin = (user.isAdmin || phoneOrEmail == "admin" || phoneOrEmail == "9999999999" || phoneOrEmail == "shivammishra36370@gmail.com")
        )
        earningDao.logoutAllUsers()
        earningDao.insertUser(updatedUser)
        return Result.success(updatedUser)
    }

    suspend fun logout() {
        earningDao.logoutAllUsers()
    }

    suspend fun updateUpiId(upiId: String): Result<User> {
        val active = earningDao.getActiveUser()
            ?: return Result.failure(Exception("No active session found."))
        val updated = active.copy(upiId = upiId)
        earningDao.insertUser(updated)
        return Result.success(updated)
    }

    // --- EARNING FLOWS ---
    suspend fun addAdReward(rewardAmount: Double): Result<User> {
        val active = earningDao.getActiveUser()
            ?: return Result.failure(Exception("No active session found."))
        val updated = active.copy(balance = active.balance + rewardAmount)
        earningDao.insertUser(updated)
        return Result.success(updated)
    }

    suspend fun completeTask(taskId: Int): Result<User> {
        val active = earningDao.getActiveUser()
            ?: return Result.failure(Exception("No active session found."))
        
        val task = earningDao.getTaskById(taskId)
            ?: return Result.failure(Exception("Task not found."))

        // Check if already completed
        val completedList = earningDao.getCompletedTasksForUserFlow(active.phoneOrEmail).firstOrNull() ?: emptyList()
        val alreadyCompleted = completedList.any { it.taskId == taskId }
        if (alreadyCompleted) {
            return Result.failure(Exception("You have already completed this task."))
        }

        // Record completion
        val completedTask = CompletedTask(
            phoneOrEmail = active.phoneOrEmail,
            taskId = taskId,
            earnedReward = task.reward
        )
        earningDao.insertCompletedTask(completedTask)

        // Increment user balance
        val updatedUser = active.copy(balance = active.balance + task.reward)
        earningDao.insertUser(updatedUser)
        return Result.success(updatedUser)
    }

    fun getCompletedTasks(phoneOrEmail: String): Flow<List<CompletedTask>> {
        return earningDao.getCompletedTasksForUserFlow(phoneOrEmail)
    }

    // --- CAPTCHA TYPING WORK ---
    suspend fun submitTypingWork(captchaText: String, userInput: String, rewardAmount: Double): Result<Boolean> {
        val active = earningDao.getActiveUser()
            ?: return Result.failure(Exception("No active session found."))

        val isCorrect = captchaText.trim().equals(userInput.trim(), ignoreCase = false)
        val earned = if (isCorrect) rewardAmount else 0.0

        val submission = TypingSubmission(
            phoneOrEmail = active.phoneOrEmail,
            captchaText = captchaText,
            userInput = userInput,
            isCorrect = isCorrect,
            rewardEarned = earned
        )
        earningDao.insertTypingSubmission(submission)

        if (isCorrect) {
            val updatedUser = active.copy(balance = active.balance + earned)
            earningDao.insertUser(updatedUser)
            return Result.success(true)
        }

        return Result.success(false)
    }

    fun getTypingSubmissions(phoneOrEmail: String): Flow<List<TypingSubmission>> {
        return earningDao.getTypingSubmissionsForUserFlow(phoneOrEmail)
    }

    // --- WITHDRAWAL SYSTEM ---
    suspend fun submitWithdrawal(amount: Double): Result<WithdrawalRequest> {
        val active = earningDao.getActiveUser()
            ?: return Result.failure(Exception("No active session found."))

        if (active.upiId.isBlank()) {
            return Result.failure(Exception("Please update your UPI ID in Profile Settings before withdrawing."))
        }

        if (amount < 50.0) {
            return Result.failure(Exception("Minimum withdrawal amount is ₹50.00."))
        }

        if (active.balance < amount) {
            return Result.failure(Exception("Insufficient wallet balance. You need at least ₹$amount."))
        }

        // Create Request
        val request = WithdrawalRequest(
            phoneOrEmail = active.phoneOrEmail,
            fullName = active.fullName,
            upiId = active.upiId,
            amount = amount,
            status = "PENDING"
        )
        earningDao.insertWithdrawalRequest(request)

        // Deduct from wallet immediately
        val updatedUser = active.copy(balance = active.balance - amount)
        earningDao.insertUser(updatedUser)

        return Result.success(request)
    }

    fun getWithdrawalRequests(phoneOrEmail: String): Flow<List<WithdrawalRequest>> {
        return earningDao.getWithdrawalRequestsForUserFlow(phoneOrEmail)
    }


    // --- ADMIN DASHBOARD ACTIONS ---
    suspend fun addNewTask(title: String, description: String, reward: Double, type: String, externalUrl: String) {
        val task = Task(
            title = title,
            description = description,
            reward = reward,
            type = type,
            externalUrl = externalUrl,
            isCustomAdminTask = true
        )
        earningDao.insertTask(task)
    }

    suspend fun deleteAdminTask(task: Task) {
        earningDao.deleteTask(task)
    }

    suspend fun processWithdrawalRequest(requestId: Int, approve: Boolean, rejectionReason: String? = null): Result<Boolean> {
        // Find request
        val requests = earningDao.getAllWithdrawalRequestsFlow().firstOrNull() ?: emptyList()
        val request = requests.find { it.id == requestId }
            ?: return Result.failure(Exception("Withdrawal request not found."))

        if (request.status != "PENDING") {
            return Result.failure(Exception("Request already processed."))
        }

        if (approve) {
            val updatedRequest = request.copy(
                status = "APPROVED",
                processedAt = System.currentTimeMillis()
            )
            earningDao.updateWithdrawalRequest(updatedRequest)
        } else {
            val updatedRequest = request.copy(
                status = "REJECTED",
                processedAt = System.currentTimeMillis(),
                rejectionReason = rejectionReason ?: "Rejected by administrator"
            )
            earningDao.updateWithdrawalRequest(updatedRequest)

            // Refund user
            val user = earningDao.getUser(request.phoneOrEmail)
            if (user != null) {
                val refundedUser = user.copy(balance = user.balance + request.amount)
                earningDao.insertUser(refundedUser)
            }
        }

        return Result.success(true)
    }
}
