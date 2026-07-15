package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.*
import com.example.ui.theme.EarnGreenAccent
import com.example.ui.theme.EarnGreenDark
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustBlueSecondary
import com.example.ui.viewmodel.EarningViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: EarningViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val myWithdrawals by viewModel.myWithdrawals.collectAsState()
    val myCompletedTasks by viewModel.myCompletedTasks.collectAsState()
    val myTypingSubmissions by viewModel.myTypingSubmissions.collectAsState()

    // Admin state
    val allUsers by viewModel.allUsers.collectAsState()
    val allTypingSubmissions by viewModel.allTypingSubmissions.collectAsState()
    val allWithdrawalRequests by viewModel.allWithdrawalRequests.collectAsState()

    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    var showAdminOverlay by remember { mutableStateOf(false) }
    var showAdminPasswordPrompt by remember { mutableStateOf(false) }
    var adminPasswordInput by remember { mutableStateOf("") }
    var adminPasswordError by remember { mutableStateOf<String?>(null) }

    // Click warning toast logic
    LaunchedEffect(viewModel.clickWarningActive) {
        if (viewModel.clickWarningActive) {
            Toast.makeText(context, "⚠️ Action blocked: Click rate limit exceeded (Bot protection)!", Toast.LENGTH_SHORT).show()
        }
    }

    // Success notifications
    LaunchedEffect(viewModel.authSuccessMessage) {
        viewModel.authSuccessMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.authSuccessMessage = null
        }
    }

    // Error notifications
    LaunchedEffect(viewModel.authError) {
        viewModel.authError?.let {
            Toast.makeText(context, "❌ $it", Toast.LENGTH_LONG).show()
            viewModel.authError = null
        }
    }

    // Simulated Real-Time Withdrawal Alert
    LaunchedEffect(viewModel.adminNotificationMsg) {
        viewModel.adminNotificationMsg?.let {
            Toast.makeText(context, "🔔 [ADMIN NOTIFICATION]\n$it", Toast.LENGTH_LONG).show()
            viewModel.dismissAdminNotification()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (currentUser != null && !showAdminOverlay) {
                NavigationBar(
                    modifier = Modifier.navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    val items = listOf(
                        Triple("Home", Icons.Default.Home, 0),
                        Triple("Tasks", Icons.Default.Task, 1),
                        Triple("Typing", Icons.Default.Keyboard, 2),
                        Triple("Wallet", Icons.Default.AccountBalanceWallet, 3),
                        Triple("Profile", Icons.Default.Person, 4)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp) },
                            selected = selectedTab == index,
                            onClick = {
                                if (viewModel.registerClickInteraction()) {
                                    selectedTab = index
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (currentUser == null) {
                AuthScreen(viewModel)
            } else {
                if (showAdminOverlay) {
                    LaunchedEffect(Unit) {
                        viewModel.updateAdminPanelHidden(true)
                    }
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        allUsers = allUsers,
                        allTypingSubmissions = allTypingSubmissions,
                        allWithdrawalRequests = allWithdrawalRequests,
                        tasks = tasks,
                        onBack = { showAdminOverlay = false }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        viewModel.updateAdminPanelHidden(false)
                    }
                    when (selectedTab) {
                        0 -> DashboardScreen(
                            user = currentUser!!,
                            viewModel = viewModel,
                            tasks = tasks,
                            onTabNavigate = { selectedTab = it },
                            onOpenAdmin = { showAdminPasswordPrompt = true }
                        )
                        1 -> TasksScreen(
                            tasks = tasks,
                            myCompletedTasks = myCompletedTasks,
                            viewModel = viewModel
                        )
                        2 -> TypingScreen(
                            viewModel = viewModel,
                            mySubmissions = myTypingSubmissions
                        )
                        3 -> WalletScreen(
                            user = currentUser!!,
                            withdrawals = myWithdrawals,
                            viewModel = viewModel
                        )
                        4 -> ProfileScreen(
                            user = currentUser!!,
                            viewModel = viewModel,
                            onOpenAdmin = { showAdminPasswordPrompt = true }
                        )
                    }
                }
            }

            // Full Screen Dialog for simulated Ad Video
            if (viewModel.isAdPlaying) {
                AdPlayerDialog(
                    countdown = viewModel.adCountdown,
                    onCloseEarly = {
                        viewModel.isAdPlaying = false
                        Toast.makeText(context, "🚫 Ad closed early. No reward credited.", Toast.LENGTH_LONG).show()
                    }
                )
            }

            // Ad success pop-up
            if (viewModel.currentAdWatchCompleted) {
                SuccessRewardDialog(
                    rewardAmount = viewModel.adRewardAmount,
                    onDismiss = { viewModel.dismissAdSuccess() }
                )
            }

            // Admin panel password protection dialog
            if (showAdminPasswordPrompt) {
                AlertDialog(
                    onDismissRequest = {
                        showAdminPasswordPrompt = false
                        adminPasswordInput = ""
                        adminPasswordError = null
                    },
                    title = { Text("Admin Area Access", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Please enter the security password to unlock the Admin Panel.")
                            OutlinedTextField(
                                value = adminPasswordInput,
                                onValueChange = {
                                    adminPasswordInput = it
                                    adminPasswordError = null
                                },
                                label = { Text("Password") },
                                singleLine = true,
                                isError = adminPasswordError != null,
                                supportingText = if (adminPasswordError != null) {
                                    { Text(adminPasswordError!!, color = MaterialTheme.colorScheme.error) }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (adminPasswordInput == "Shivam8588@") {
                                    showAdminOverlay = true
                                    showAdminPasswordPrompt = false
                                    adminPasswordInput = ""
                                    adminPasswordError = null
                                } else {
                                    adminPasswordError = "Incorrect password. Access denied."
                                }
                            }
                        ) {
                            Text("Unlock")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showAdminPasswordPrompt = false
                                adminPasswordInput = ""
                                adminPasswordError = null
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

// --- AUTH SCREEN ---
@Composable
fun AuthScreen(viewModel: EarningViewModel) {
    var isSignUp by remember { mutableStateOf(false) }
    var phoneOrEmail by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var enteredOtp by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Logo
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TrustBluePrimary, EarnGreenAccent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = "RTS Logo",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "RTS.Earning",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "High-Trust Secure Digital Earning",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Mode Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (!isSignUp) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable {
                                if (viewModel.registerClickInteraction()) {
                                    isSignUp = false
                                    viewModel.resetAuthState()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Login",
                            fontWeight = FontWeight.Bold,
                            color = if (!isSignUp) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSignUp) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable {
                                if (viewModel.registerClickInteraction()) {
                                    isSignUp = true
                                    viewModel.resetAuthState()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sign Up",
                            fontWeight = FontWeight.Bold,
                            color = if (isSignUp) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (!viewModel.otpSent) {
                    // Step 1: Account Details
                    OutlinedTextField(
                        value = phoneOrEmail,
                        onValueChange = { phoneOrEmail = it },
                        label = { Text("Phone Number or Email") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_username_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (isSignUp) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.Face, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text("Security PIN or Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_pin_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (viewModel.registerClickInteraction()) {
                                if (pin.length < 4) {
                                    viewModel.authError = "PIN or Password must be at least 4 characters."
                                } else {
                                    viewModel.sendOtp(phoneOrEmail)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_submit_button"),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        enabled = !viewModel.isAuthLoading
                    ) {
                        if (viewModel.isAuthLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Send Verification OTP", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // Step 2: OTP Verification
                    Text(
                        text = "Verify OTP Code",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "A secure verification code was sent to $phoneOrEmail. Enter code below:",
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    // Simulated Helper showing OTP
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                        modifier = Modifier.padding(bottom = 20.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Simulated SMS OTP Code: ${viewModel.simulatedOtpCode}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = enteredOtp,
                        onValueChange = { enteredOtp = it },
                        label = { Text("6-Digit OTP") },
                        leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_otp_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (viewModel.registerClickInteraction()) {
                                if (isSignUp) {
                                    viewModel.verifyOtpAndRegister(phoneOrEmail, fullName, pin, enteredOtp)
                                } else {
                                    viewModel.verifyOtpAndLogin(phoneOrEmail, pin, enteredOtp)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_verify_button"),
                        shape = RoundedCornerShape(25.dp),
                        enabled = !viewModel.isAuthLoading
                    ) {
                        if (viewModel.isAuthLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Verify & Access Account", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(
                        onClick = {
                            if (viewModel.registerClickInteraction()) {
                                viewModel.resetAuthState()
                            }
                        }
                    ) {
                        Text("Go Back to Edit Credentials")
                    }
                }
            }
        }
    }
}

// --- HOME DASHBOARD SCREEN ---
@Composable
fun DashboardScreen(
    user: User,
    viewModel: EarningViewModel,
    tasks: List<Task>,
    onTabNavigate: (Int) -> Unit,
    onOpenAdmin: () -> Unit
) {
    var animateTrigger by remember { mutableStateOf(false) }
    val balanceScale by animateFloatAsState(
        targetValue = if (animateTrigger) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "BalanceScale"
    )

    // Automatically trigger visual balance updates when balance values change
    LaunchedEffect(user.balance) {
        animateTrigger = true
        delay(400)
        animateTrigger = false
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hello, ${user.fullName.split(" ").firstOrNull() ?: "User"}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Welcome to RTS.Earning",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row {
                    if (user.isAdmin && !viewModel.isAdminPanelHidden) {
                        IconButton(
                            onClick = {
                                if (viewModel.registerClickInteraction()) {
                                    onOpenAdmin()
                                }
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("admin_panel_shortcut")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin Area",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Wallet Balance Card with shininess
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("balance_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            // Artistic glowing circles
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(EarnGreenAccent.copy(alpha = 0.3f), Color.Transparent)
                                ),
                                radius = size.minDimension * 0.7f,
                                center = Offset(size.width * 0.9f, size.height * 0.2f)
                            )
                        }
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AVAILABLE WALLET BALANCE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.7f),
                                letterSpacing = 1.sp
                            )
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Dynamic scale animation for the wallet balance
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.scale(balanceScale)
                        ) {
                            Text(
                                text = "₹",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = EarnGreenAccent,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format("%.2f", user.balance),
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "SECURE REGISTERED UPI ID",
                                    fontSize = 9.sp,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = user.upiId.ifBlank { "Not set yet (Edit Profile)" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }

                            Button(
                                onClick = { onTabNavigate(3) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EarnGreenAccent)
                            ) {
                                Text("Withdraw", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Hero Promotional Banner from our generated file
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_earning_banner_1784110094692),
                        contentDescription = "RTS Promo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Custom aesthetic dark filter gradient so text stands out
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "RTS.Earning Season 1",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Watch, Type, Complete Tasks and grow your wealth daily.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Quick Earning Sections
        item {
            Text(
                text = "Dynamic Earning Portals",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Ad Watching Module
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (viewModel.registerClickInteraction()) {
                                viewModel.startAdWatch()
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EarnGreenAccent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = EarnGreenAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Watch Videos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "₹5.00 per view",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // Captcha Typing Work Module
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabNavigate(2) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrustBluePrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = null,
                                tint = TrustBluePrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Typing Work", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "₹2.50 per captcha",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // Featured Task shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Top Premium Tasks",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onTabNavigate(1) }) {
                    Text("View All")
                }
            }
        }

        val featuredTasks = tasks.take(2)
        if (featuredTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "No tasks available. Check back soon!",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            items(featuredTasks) { task ->
                TaskListItem(task = task, isCompleted = false, onClaim = {
                    viewModel.completeEarningTask(task.id)
                })
            }
        }
    }
}

// --- TASK LIST COMPONENT ---
@Composable
fun TaskListItem(task: Task, isCompleted: Boolean, onClaim: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when (task.type) {
                                "INSTALL" -> Color(0xFFEFF6FF)
                                "SURVEY" -> Color(0xFFECFDF5)
                                "SIGNUP" -> Color(0xFFFFF7ED)
                                else -> Color(0xFFF5F3FF)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (task.type) {
                            "INSTALL" -> Icons.Default.Download
                            "SURVEY" -> Icons.Default.Poll
                            "SIGNUP" -> Icons.Default.PersonAdd
                            else -> Icons.Default.PlayCircle
                        },
                        contentDescription = null,
                        tint = when (task.type) {
                            "INSTALL" -> Color(0xFF2563EB)
                            "SURVEY" -> Color(0xFF059669)
                            "SIGNUP" -> Color(0xFFEA580C)
                            else -> Color(0xFF7C3AED)
                        }
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = task.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCompleted) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EarnGreenAccent, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = task.type + " TASK",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${task.reward}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = if (isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else EarnGreenAccent
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = task.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (!isCompleted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                        OutlinedButton(
                            onClick = {
                                uriHandler.openUri(task.externalUrl)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Link")
                        }

                        Button(
                            onClick = onClaim,
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Verify & Claim ₹${task.reward}")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                EarnGreenAccent.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = EarnGreenDark)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Task Reward Claimed & Added to Wallet", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EarnGreenDark)
                    }
                }
            }
        }
    }
}

// --- ALL TASKS SCREEN ---
@Composable
fun TasksScreen(tasks: List<Task>, myCompletedTasks: List<CompletedTask>, viewModel: EarningViewModel) {
    val completedIds = myCompletedTasks.map { it.taskId }.toSet()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Earning Tasks",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Complete high-paying affiliate tasks. Verification is secure and direct.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            val pendingTasks = tasks.filter { !completedIds.contains(it.id) }
            val completedTasks = tasks.filter { completedIds.contains(it.id) }

            if (pendingTasks.isNotEmpty()) {
                item {
                    Text("Available Offers", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                items(pendingTasks) { task ->
                    TaskListItem(task = task, isCompleted = false, onClaim = {
                        viewModel.completeEarningTask(task.id)
                    })
                }
            }

            if (completedTasks.isNotEmpty()) {
                item {
                    Text("Completed Offers", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
                }
                items(completedTasks) { task ->
                    TaskListItem(task = task, isCompleted = true, onClaim = {})
                }
            }

            if (tasks.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No tasks available in the catalog.")
                    }
                }
            }
        }
    }
}

// --- TYPING PORTAL SCREEN ---
@Composable
fun TypingScreen(viewModel: EarningViewModel, mySubmissions: List<TypingSubmission>) {
    var textInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Typing Data Entry Work",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Enter precise case-sensitive text captcha to secure rewards. Prevents spam and clicker bots.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        // CAPTCHA Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "SECURITY VALIDATED CAPTCHA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // CAPTCHA Drawing Box (Canvas with bot prevention noise lines & dots)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE2E8F0))
                            .border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Noise lines
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.4f),
                                start = Offset(0f, size.height * 0.3f),
                                end = Offset(size.width, size.height * 0.8f),
                                strokeWidth = 5f
                            )
                            drawLine(
                                color = Color.DarkGray.copy(alpha = 0.25f),
                                start = Offset(size.width * 0.1f, size.height * 0.9f),
                                end = Offset(size.width * 0.9f, size.height * 0.1f),
                                strokeWidth = 4f
                            )
                            // Noise circles/dots
                            drawCircle(Color.Gray.copy(alpha = 0.3f), radius = 12f, center = Offset(size.width * 0.25f, size.height * 0.4f))
                            drawCircle(Color.Gray.copy(alpha = 0.3f), radius = 8f, center = Offset(size.width * 0.75f, size.height * 0.65f))
                            drawCircle(Color.Gray.copy(alpha = 0.3f), radius = 10f, center = Offset(size.width * 0.5f, size.height * 0.25f))
                        }

                        // CAPTCHA text drawn inside
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            viewModel.currentCaptcha.forEachIndexed { index, char ->
                                val rotation = when (index % 3) {
                                    0 -> -15f
                                    1 -> 15f
                                    else -> 0f
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .graphicsLayer(rotationZ = rotation)
                                ) {
                                    Text(
                                        text = char.toString(),
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (index % 2 == 0) TrustBluePrimary else EarnGreenDark,
                                        letterSpacing = 2.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reward: ₹${String.format("%.2f", viewModel.captchaReward)} / Entry",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = EarnGreenAccent
                        )

                        IconButton(
                            onClick = {
                                if (viewModel.registerClickInteraction()) {
                                    viewModel.generateNewCaptcha()
                                }
                            },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.background)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "New Captcha")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Case Sensitive Captcha") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captcha_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.submitCaptcha(textInput)
                            textInput = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("captcha_submit_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Verify & Submit Entry", fontWeight = FontWeight.Bold)
                    }

                    // Submission result feedback
                    viewModel.captchaResultMsg?.let { msg ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (viewModel.captchaResultIsSuccess) EarnGreenAccent.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (viewModel.captchaResultIsSuccess) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (viewModel.captchaResultIsSuccess) EarnGreenDark else MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = msg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (viewModel.captchaResultIsSuccess) EarnGreenDark else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Submissions log / history list
        item {
            Text(
                text = "Your Recents Data Submissions",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (mySubmissions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "You haven't submitted any Captchas yet.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            items(mySubmissions.take(15)) { sub ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (sub.isCorrect) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (sub.isCorrect) EarnGreenAccent else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Captcha: ${sub.captchaText} -> Sub: ${sub.userInput}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val format = SimpleDateFormat("HH:mm:ss, dd MMM", Locale.getDefault())
                                Text(
                                    text = format.format(Date(sub.submittedAt)),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }

                        Text(
                            text = if (sub.isCorrect) "+₹${String.format("%.2f", sub.rewardEarned)}" else "₹0.00",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = if (sub.isCorrect) EarnGreenAccent else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

// --- WALLET & UPI WITHDRAWAL SCREEN ---
@Composable
fun WalletScreen(user: User, withdrawals: List<WithdrawalRequest>, viewModel: EarningViewModel) {
    var withdrawAmountText by remember { mutableStateOf("") }
    var upiText by remember { mutableStateOf(user.upiId) }
    var isUpiEditMode by remember { mutableStateOf(user.upiId.isBlank()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Payout Wallet Center",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Manage UPI withdrawal payouts directly to your accounts.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        // Mini Balance Slate
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "CURRENT WALLET BALANCE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "₹${String.format("%.2f", user.balance)}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EarnGreenAccent
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EarnGreenAccent.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = EarnGreenAccent)
                    }
                }
            }
        }

        // UPI Configuration Box
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "UPI ADDRESS SETTING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (isUpiEditMode) {
                        OutlinedTextField(
                            value = upiText,
                            onValueChange = { upiText = it },
                            placeholder = { Text("example@ybl, phone@paytm") },
                            leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_input_field"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (viewModel.registerClickInteraction()) {
                                    viewModel.updateUpiId(upiText)
                                    isUpiEditMode = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_save_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save Address")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Your UPI Address:",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Text(
                                    user.upiId,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = { isUpiEditMode = true },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.background)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                        }
                    }
                }
            }
        }

        // Submit Withdrawal Request Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "SUBMIT PAYOUT REQUEST",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        "Withdraw funds directly. Minimum request ₹50.00. Processing completes within 24 hours.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    OutlinedTextField(
                        value = withdrawAmountText,
                        onValueChange = { withdrawAmountText = it },
                        placeholder = { Text("Amount (Minimum ₹50)") },
                        leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.submitWithdrawal(withdrawAmountText)
                            withdrawAmountText = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("withdraw_submit_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Send Withdrawal Request", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Withdrawals list / history
        item {
            Text(
                text = "Payout Transaction Records",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "You have no historic payouts.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            items(withdrawals) { req ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "₹${String.format("%.2f", req.amount)} -> UPI: ${req.upiId}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val format = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                Text(
                                    text = "Submitted: " + format.format(Date(req.requestedAt)),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }

                            // Dynamic Status Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when (req.status) {
                                            "PENDING" -> Color(0xFFFFF7ED)
                                            "APPROVED" -> Color(0xFFECFDF5)
                                            else -> Color(0xFFFEF2F2)
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = req.status,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (req.status) {
                                        "PENDING" -> Color(0xFFEA580C)
                                        "APPROVED" -> EarnGreenDark
                                        else -> MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }

                        if (req.status == "REJECTED" && !req.rejectionReason.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Reason: ${req.rejectionReason}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- PROFILE SCREEN WITH LOGOUT AND ADMIN LAUNCHER ---
@Composable
fun ProfileScreen(user: User, viewModel: EarningViewModel, onOpenAdmin: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "User Profile Settings",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Avatar Placeholder
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(TrustBluePrimary, EarnGreenAccent))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = user.fullName.take(2).uppercase(),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        Text(
            text = user.fullName,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = user.phoneOrEmail,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Actions
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                if (user.isAdmin && !viewModel.isAdminPanelHidden) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAdmin() }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = TrustBluePrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Simulation Admin Dashboard", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Manage payouts, custom tasks, view captcha entries", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.logout() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Log Out Account", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                }
            }
        }
    }
}

// --- FULL INTEGRATED REAL-TIME ADMIN DASHBOARD ---
@Composable
fun AdminDashboardScreen(
    viewModel: EarningViewModel,
    allUsers: List<User>,
    allTypingSubmissions: List<TypingSubmission>,
    allWithdrawalRequests: List<WithdrawalRequest>,
    tasks: List<Task>,
    onBack: () -> Unit
) {
    var activeSubTab by remember { mutableStateOf(0) } // 0: Payouts, 1: Users, 2: Tasks, 3: Captchas
    var showAddTaskDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Custom Admin Topbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("RTS.Earning Admin", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Control Panel Dashboard", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }

        // Sliding admin category tabs
        ScrollableTabRow(
            selectedTabIndex = activeSubTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            val tabs = listOf("Withdrawals (${allWithdrawalRequests.size})", "Users (${allUsers.size})", "Earning Tasks (${tasks.size})", "Typing Submissions (${allTypingSubmissions.size})")
            tabs.forEachIndexed { i, label ->
                Tab(
                    selected = activeSubTab == i,
                    onClick = { activeSubTab = i },
                    text = { Text(label, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            when (activeSubTab) {
                0 -> AdminWithdrawalsPane(viewModel = viewModel, requests = allWithdrawalRequests)
                1 -> AdminUsersPane(users = allUsers)
                2 -> AdminTasksPane(tasks = tasks, viewModel = viewModel, onOpenCreate = { showAddTaskDialog = true })
                3 -> AdminCaptchasPane(subs = allTypingSubmissions)
            }

            if (showAddTaskDialog) {
                AdminAddTaskDialog(
                    onDismiss = { showAddTaskDialog = false },
                    onSubmit = { title, desc, reward, type, url ->
                        viewModel.adminAddNewTask(title, desc, reward, type, url)
                        showAddTaskDialog = false
                    }
                )
            }
        }
    }
}

// --- ADMIN PAYOUT PANELS ---
@Composable
fun AdminWithdrawalsPane(viewModel: EarningViewModel, requests: List<WithdrawalRequest>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        val pending = requests.filter { it.status == "PENDING" }
        val history = requests.filter { it.status != "PENDING" }

        if (pending.isNotEmpty()) {
            item {
                Text("Pending Approvals Required", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            items(pending) { req ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EarnGreenAccent.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(req.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Contact: ${req.phoneOrEmail}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                            Text(
                                "₹${String.format("%.2f", req.amount)}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = EarnGreenAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp), tint = TrustBluePrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("UPI Destination: ${req.upiId}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        var rejectionPromptOpen by remember { mutableStateOf(false) }
                        var rejectReasonInput by remember { mutableStateOf("") }

                        if (rejectionPromptOpen) {
                            OutlinedTextField(
                                value = rejectReasonInput,
                                onValueChange = { rejectReasonInput = it },
                                placeholder = { Text("Reason for Rejection") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { rejectionPromptOpen = false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = {
                                        viewModel.adminProcessPayout(req.id, false, rejectReasonInput)
                                        rejectionPromptOpen = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Submit Reject")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { rejectionPromptOpen = true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Reject & Refund")
                                }

                                Button(
                                    onClick = { viewModel.adminProcessPayout(req.id, true) },
                                    modifier = Modifier.weight(1.2f),
                                    colors = ButtonDefaults.buttonColors(containerColor = EarnGreenAccent),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Approve Payout")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Text("Processed Payout History", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            }
            items(history) { req ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(req.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("UPI ID: ${req.upiId} | ₹${req.amount}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (req.status == "APPROVED") Color(0xFFECFDF5) else Color(0xFFFEF2F2))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = req.status,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (req.status == "APPROVED") EarnGreenDark else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        if (requests.isEmpty()) {
            item {
                Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No withdrawal requests logged yet.")
                }
            }
        }
    }
}

// --- ADMIN USERS LIST ---
@Composable
fun AdminUsersPane(users: List<User>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(users) { u ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(u.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            if (u.isAdmin) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .background(TrustBluePrimary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("ADMIN", fontSize = 8.sp, color = TrustBluePrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("Id: ${u.phoneOrEmail}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }

                    Text(
                        "₹${String.format("%.2f", u.balance)}",
                        fontWeight = FontWeight.ExtraBold,
                        color = EarnGreenAccent,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// --- ADMIN TASKS LIST ---
@Composable
fun AdminTasksPane(tasks: List<Task>, viewModel: EarningViewModel, onOpenCreate: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = onOpenCreate,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Custom Task Offer")
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(tasks) { task ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Type: ${task.type} | Reward: ₹${task.reward}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }

                            IconButton(
                                onClick = { viewModel.adminDeleteTask(task) },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ADMIN CAPTCHAS LOGS ---
@Composable
fun AdminCaptchasPane(subs: List<TypingSubmission>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(subs) { s ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("User: ${s.phoneOrEmail}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Expected: ${s.captchaText} | Got: ${s.userInput}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (s.isCorrect) Color(0xFFECFDF5) else Color(0xFFFEF2F2))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (s.isCorrect) "Correct" else "Incorrect",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (s.isCorrect) EarnGreenDark else Color.Red
                        )
                    }
                }
            }
        }

        if (subs.isEmpty()) {
            item {
                Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No typing records logged yet.")
                }
            }
        }
    }
}

// --- DIALOG: ADD NEW OFFER ---
@Composable
fun AdminAddTaskDialog(onDismiss: () -> Unit, onSubmit: (String, String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var reward by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("INSTALL") } // INSTALL, SURVEY, SIGNUP
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Offer Task", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Task Description") })
                OutlinedTextField(value = reward, onValueChange = { reward = it }, label = { Text("Reward amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Task Affiliate/Survey URL") })

                // Type selector
                Column {
                    Text("Select Task Category", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.padding(top = 4.dp)) {
                        listOf("INSTALL", "SURVEY", "SIGNUP").forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t) },
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(title, desc, reward, type, url) }) {
                Text("Create Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// --- DIALOG: SIMULATED AD VIDEO PLAYER ---
@Composable
fun AdPlayerDialog(countdown: Int, onCloseEarly: () -> Unit) {
    Dialog(
        onDismissRequest = {}, // Force modal, must watch until completion
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            // Simulated video placeholder banner
            Image(
                painter = painterResource(id = R.drawable.img_earning_banner_1784110094692),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Dark translucent cover
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
            )

            // Centered play layout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                CircularProgressIndicator(
                    progress = { countdown.toFloat() / 10f },
                    color = EarnGreenAccent,
                    strokeWidth = 6.dp,
                    modifier = Modifier.size(80.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Watching Promotional App Video Ad",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Do not close the screen early. Earn ₹5.00 instantly upon 100% completion.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = if (countdown > 0) "Completing in $countdown seconds..." else "Finishing Ad Callback...",
                    color = EarnGreenAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            // Early Close Button (Security verification callback checks)
            IconButton(
                onClick = onCloseEarly,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Ad Early", tint = Color.White)
            }
        }
    }
}

// --- DIALOG: AD SUCCESS REWARD ---
@Composable
fun SuccessRewardDialog(rewardAmount: Double, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(EarnGreenAccent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EarnGreenAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Ad Verified & Complete!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Congratulations! Reward of ₹${String.format("%.2f", rewardAmount)} has been credited safely to your RTS wallet.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (onDismiss != null) onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Awesome, Thanks!", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
