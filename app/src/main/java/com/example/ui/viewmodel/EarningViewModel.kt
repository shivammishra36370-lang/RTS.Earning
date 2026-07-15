package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.repository.EarningRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class EarningViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: EarningRepository = EarningRepository(
        AppDatabase.getDatabase(application).earningDao()
    )

    // --- STATES ---
    val currentUser: StateFlow<User?> = repository.activeUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val tasks: StateFlow<List<Task>> = repository.allTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myWithdrawals: StateFlow<List<WithdrawalRequest>> = currentUser.flatMapLatest { user ->
        if (user != null) repository.getWithdrawalRequests(user.phoneOrEmail)
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myCompletedTasks: StateFlow<List<CompletedTask>> = currentUser.flatMapLatest { user ->
        if (user != null) repository.getCompletedTasks(user.phoneOrEmail)
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myTypingSubmissions: StateFlow<List<TypingSubmission>> = currentUser.flatMapLatest { user ->
        if (user != null) repository.getTypingSubmissions(user.phoneOrEmail)
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    // --- ADMIN SPECIFIC STATES ---
    val allUsers: StateFlow<List<User>> = repository.allUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTypingSubmissions: StateFlow<List<TypingSubmission>> = repository.allTypingSubmissionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWithdrawalRequests: StateFlow<List<WithdrawalRequest>> = repository.allWithdrawalRequestsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    // --- UI INTERACTION STATES ---
    var authError by mutableStateOf<String?>(null)
    var authSuccessMessage by mutableStateOf<String?>(null)
    var isAuthLoading by mutableStateOf(false)
    var otpSent by mutableStateOf(false)
    var simulatedOtpCode by mutableStateOf("")

    // Typing Portal States
    var currentCaptcha by mutableStateOf("")
    var captchaReward = 2.50 // ₹2.50 per captcha
    var captchaResultMsg by mutableStateOf<String?>(null)
    var captchaResultIsSuccess by mutableStateOf(false)

    // Ad Watching States
    var isAdPlaying by mutableStateOf(false)
    var adCountdown by mutableStateOf(0)
    var adRewardAmount = 5.00 // ₹5.00 per ad
    var currentAdWatchCompleted by mutableStateOf(false)
    var adErrorMsg by mutableStateOf<String?>(null)

    // Security Click Protection
    private var lastClickTime = 0L
    var clickWarningActive by mutableStateOf(false)

    // Admin Panel Notifications
    var adminNotificationMsg by mutableStateOf<String?>(null)

    // Admin Panel Visibility Hide Logic
    var isAdminPanelHidden by mutableStateOf(false)
        private set

    fun updateAdminPanelHidden(hidden: Boolean) {
        isAdminPanelHidden = hidden
    }

    init {
        viewModelScope.launch {
            repository.initializeDefaultTasksIfNeeded()
        }
        generateNewCaptcha()
    }


    // --- SECURITY ANTI-BOT SYSTEM ---
    fun registerClickInteraction(): Boolean {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime < 450) { // Clicked too fast (less than 450ms)
            clickWarningActive = true
            viewModelScope.launch {
                delay(2000)
                clickWarningActive = false
            }
            lastClickTime = currentTime
            return false // Reject tap
        }
        lastClickTime = currentTime
        return true // Safe
    }


    // --- AUTH ACTIONS ---
    fun sendOtp(phoneOrEmail: String) {
        if (phoneOrEmail.isBlank()) {
            authError = "Please enter a valid phone number or email address."
            return
        }
        isAuthLoading = true
        viewModelScope.launch {
            delay(1200) // Simulated network delay
            // Generate a random 6-digit code
            simulatedOtpCode = (100000 + Random.nextInt(90000).toLong()).toString()
            otpSent = true
            isAuthLoading = false
            authSuccessMessage = "Security code sent successfully! Check your inbox."
        }
    }

    fun verifyOtpAndRegister(phoneOrEmail: String, fullName: String, pin: String, enteredOtp: String) {
        if (enteredOtp != simulatedOtpCode) {
            authError = "Invalid verification code. Please enter the correct code."
            return
        }
        isAuthLoading = true
        viewModelScope.launch {
            val result = repository.registerUser(phoneOrEmail, fullName, pin)
            isAuthLoading = false
            if (result.isSuccess) {
                authSuccessMessage = "Account created successfully!"
                otpSent = false
            } else {
                authError = result.exceptionOrNull()?.message ?: "Registration failed."
            }
        }
    }

    fun verifyOtpAndLogin(phoneOrEmail: String, pin: String, enteredOtp: String) {
        if (enteredOtp != simulatedOtpCode) {
            authError = "Invalid verification code. Please enter the correct code."
            return
        }
        isAuthLoading = true
        viewModelScope.launch {
            val result = repository.loginUser(phoneOrEmail, pin)
            isAuthLoading = false
            if (result.isSuccess) {
                authSuccessMessage = "Welcome back, ${result.getOrNull()?.fullName}!"
                otpSent = false
            } else {
                authError = result.exceptionOrNull()?.message ?: "Login failed."
            }
        }
    }

    fun resetAuthState() {
        authError = null
        authSuccessMessage = null
        isAuthLoading = false
        otpSent = false
        simulatedOtpCode = ""
    }

    fun logout() {
        isAdminPanelHidden = false
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun updateUpiId(upiId: String) {
        if (upiId.isBlank() || !upiId.contains("@")) {
            authError = "Invalid UPI ID. Please provide a standard address (e.g. name@bank)."
            return
        }
        viewModelScope.launch {
            val result = repository.updateUpiId(upiId)
            if (result.isSuccess) {
                authSuccessMessage = "UPI ID updated successfully!"
            } else {
                authError = result.exceptionOrNull()?.message
            }
        }
    }


    // --- TYPING CAPTCHA LOGIC ---
    fun generateNewCaptcha() {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val length = 6
        currentCaptcha = (1..length)
            .map { chars[Random.nextInt(chars.length)] }
            .joinToString("")
    }

    fun submitCaptcha(userInput: String) {
        if (!registerClickInteraction()) return // Bot click detection

        if (userInput.isBlank()) {
            captchaResultMsg = "Submission cannot be blank!"
            captchaResultIsSuccess = false
            return
        }

        viewModelScope.launch {
            val result = repository.submitTypingWork(currentCaptcha, userInput, captchaReward)
            if (result.isSuccess) {
                val isCorrect = result.getOrNull() ?: false
                if (isCorrect) {
                    captchaResultMsg = "Success! +₹${String.format("%.2f", captchaReward)} added to wallet."
                    captchaResultIsSuccess = true
                } else {
                    captchaResultMsg = "Incorrect CAPTCHA. Please check spelling & case."
                    captchaResultIsSuccess = false
                }
            } else {
                captchaResultMsg = result.exceptionOrNull()?.message
                captchaResultIsSuccess = false
            }
            generateNewCaptcha()
        }
    }


    // --- MOCK AD watching with strict completion callbacks ---
    fun startAdWatch() {
        if (!registerClickInteraction()) return

        isAdPlaying = true
        adCountdown = 10 // 10-second video ad
        currentAdWatchCompleted = false
        adErrorMsg = null

        viewModelScope.launch {
            while (adCountdown > 0) {
                delay(1000)
                adCountdown -= 1
            }
            // Ad fully completed! Call callback
            isAdPlaying = false
            currentAdWatchCompleted = true
            val result = repository.addAdReward(adRewardAmount)
            if (result.isFailure) {
                adErrorMsg = "Unable to credit balance: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun dismissAdSuccess() {
        currentAdWatchCompleted = false
    }


    // --- TASK COMPLETION ---
    fun completeEarningTask(taskId: Int) {
        if (!registerClickInteraction()) return
        viewModelScope.launch {
            val result = repository.completeTask(taskId)
            if (result.isSuccess) {
                authSuccessMessage = "Task reward successfully claimed!"
            } else {
                authError = result.exceptionOrNull()?.message ?: "Failed to claim reward."
            }
        }
    }


    // --- WITHDRAWAL ACTIONS ---
    fun submitWithdrawal(amountText: String) {
        if (!registerClickInteraction()) return

        val amount = amountText.toDoubleOrNull()
        if (amount == null) {
            authError = "Please enter a valid numeric amount."
            return
        }

        viewModelScope.launch {
            val result = repository.submitWithdrawal(amount)
            if (result.isSuccess) {
                authSuccessMessage = "Withdrawal request of ₹${String.format("%.2f", amount)} submitted successfully!"
                // Simulate real-time admin notification
                adminNotificationMsg = "New Withdrawal of ₹${String.format("%.2f", amount)} requested by ${result.getOrNull()?.fullName}"
            } else {
                authError = result.exceptionOrNull()?.message ?: "Withdrawal request failed."
            }
        }
    }

    fun dismissAdminNotification() {
        adminNotificationMsg = null
    }


    // --- ADMIN PANEL CONTROLS ---
    fun adminAddNewTask(title: String, description: String, rewardText: String, type: String, externalUrl: String) {
        val reward = rewardText.toDoubleOrNull()
        if (title.isBlank() || description.isBlank() || reward == null || externalUrl.isBlank()) {
            authError = "Please fill in all fields with valid information."
            return
        }

        viewModelScope.launch {
            repository.addNewTask(title, description, reward, type, externalUrl)
            authSuccessMessage = "Task '$title' added successfully!"
        }
    }

    fun adminDeleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteAdminTask(task)
            authSuccessMessage = "Task removed successfully!"
        }
    }

    fun adminProcessPayout(requestId: Int, approve: Boolean, rejectionReason: String? = null) {
        viewModelScope.launch {
            val result = repository.processWithdrawalRequest(requestId, approve, rejectionReason)
            if (result.isSuccess) {
                authSuccessMessage = if (approve) "Payout request approved successfully!" else "Payout request rejected and refunded!"
            } else {
                authError = result.exceptionOrNull()?.message ?: "Failed to process payout."
            }
        }
    }
}
