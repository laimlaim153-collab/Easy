package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    onExitAdmin: () -> Unit
) {
    val currentUser by FirebaseManager.currentUserState.collectAsStateWithLifecycle()
    
    // Strict email gate: If current user doesn't match admin email, do not render any components
    if (currentUser == null || currentUser?.email != FirebaseManager.ADMIN_EMAIL) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.DoNotDisturb,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Access Denied",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "This area is restricted to system administrators.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onExitAdmin) {
                    Text("Return to Safety")
                }
            }
        }
        return
    }

    var activeSubTab by remember { mutableStateOf("AdConfigs") }
    
    // UI data from Firebase Manager Flows
    val adsConfig by FirebaseManager.adsConfigState.collectAsStateWithLifecycle()
    val withdrawals by FirebaseManager.withdrawalsState.collectAsStateWithLifecycle()
    val tasks by FirebaseManager.tasksState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Admin Hub Controls",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onExitAdmin) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Exit Admin Panel", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CardBackground
                ),
                modifier = Modifier.border(0.dp, Color.Transparent, RoundedCornerShape(0.dp))
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CardBackground,
                modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(0.dp))
            ) {
                listOf(
                    Triple("AdConfigs", Icons.Default.SettingsApplications, "Ad Configs"),
                    Triple("TaskEditor", Icons.Default.EditCalendar, "Task Editor"),
                    Triple("Payouts", Icons.Default.Payments, "Payouts")
                ).forEach { (tabId, icon, label) ->
                    val active = activeSubTab == tabId
                    NavigationBarItem(
                        selected = active,
                        onClick = { activeSubTab = tabId },
                        label = { Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
                        icon = { Icon(icon, contentDescription = label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextPrimary,
                            selectedTextColor = AccentPurple,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = AccentPurple.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Background glow decor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(AccentPurple.copy(alpha = 0.12f), Color.Transparent)
                        )
                    )
            )

            Crossfade(targetState = activeSubTab, label = "AdminTabTransition") { tab ->
                when (tab) {
                    "AdConfigs" -> AdsConfigSubTab(adsConfig = adsConfig)
                    "TaskEditor" -> TaskEditorSubTab(tasks = tasks)
                    "Payouts" -> AdminPayoutsSubTab(withdrawals = withdrawals)
                }
            }
        }
    }
}

// SUB-TAB A: ADS CONFIG SAVER
@Composable
fun AdsConfigSubTab(adsConfig: AdsConfig?) {
    var admobId by remember { mutableStateOf("") }
    var googleAdsId by remember { mutableStateOf("") }
    var monetagId by remember { mutableStateOf("") }
    var limitInput by remember { mutableStateOf("10") }
    var saving by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // Initialize inputs when state loads
    LaunchedEffect(adsConfig) {
        if (adsConfig != null) {
            admobId = adsConfig.admobUnitId
            googleAdsId = adsConfig.googleAdsUnitId
            monetagId = adsConfig.monetagZoneId
            limitInput = adsConfig.dailyLimit.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        GradientIconHeader(
            title = "Global Ad Network Placements",
            subtitle = "Directly save AdMob Unit IDs, Google Ads placements, and Monetag Zone codes.",
            icon = Icons.Default.SettingsInputAntenna,
            iconColor = AccentPurple
        )

        GlassCard {
            Text(
                text = "Ad Settings Matrix",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            PremiumTextField(
                value = admobId,
                onValueChange = { admobId = it },
                label = "AdMob Rewards Unit ID",
                placeholder = "ca-app-pub-3940256099942544/5224354917"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PremiumTextField(
                value = googleAdsId,
                onValueChange = { googleAdsId = it },
                label = "Google Publisher Display Unit ID",
                placeholder = "g-test-ad-unit-id-67890"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PremiumTextField(
                value = monetagId,
                onValueChange = { monetagId = it },
                label = "Monetag Ad Zone Code",
                placeholder = "8123456"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PremiumTextField(
                value = limitInput,
                onValueChange = { limitInput = it.filter { c -> c.isDigit() } },
                label = "Daily Ad Claims Limit per User",
                placeholder = "10",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Spacer(modifier = Modifier.height(24.dp))

            PremiumButton(
                text = "Save Network Config",
                onClick = {
                    val limit = limitInput.toIntOrNull() ?: 10
                    saving = true
                    FirebaseManager.updateAdsConfig(admobId.trim(), googleAdsId.trim(), monetagId.trim(), limit) { success, msg ->
                        saving = false
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                isLoading = saving,
                backgroundColor = PrimaryIndigo
            )
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}

// SUB-TAB B: TASK LIST EDITOR
@Composable
fun TaskEditorSubTab(tasks: List<RewardTask>) {
    var editingTask by remember { mutableStateOf<RewardTask?>(null) }
    var taskTitleInput by remember { mutableStateOf("") }
    var rewardStr by remember { mutableStateOf("") }
    var activeState by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LaunchedEffect(editingTask) {
        if (editingTask != null) {
            taskTitleInput = editingTask!!.title
            rewardStr = editingTask!!.reward.toString()
            activeState = editingTask!!.active
        } else {
            taskTitleInput = ""
            rewardStr = ""
            activeState = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        
        GradientIconHeader(
            title = "Task Settings Editor",
            subtitle = "Compose, configure details, toggle, or delete active reward tasks.",
            icon = Icons.Default.RuleFolder,
            iconColor = PrimaryIndigo
        )

        // Form Section (Show if creating or editing)
        GlassCard {
            Text(
                text = if (editingTask == null) "Create Premium Task" else "Update: ${editingTask?.title}",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            PremiumTextField(
                value = taskTitleInput,
                onValueChange = { taskTitleInput = it },
                label = "Task/Placement Slogan Description",
                placeholder = "e.g. Watch Monetag Interstitial campaign"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1.5f)) {
                    PremiumTextField(
                        value = rewardStr,
                        onValueChange = { rewardStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = "Reward (৳ Taka)",
                        placeholder = "e.g. 15.0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Task", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(CardBackground, RoundedCornerShape(14.dp))
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .clickable { activeState = !activeState },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (activeState) "ACTIVE" else "DISABLED",
                            color = if (activeState) SuccessGreen else DangerRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (editingTask != null) {
                    Button(
                        onClick = { editingTask = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                }
                
                PremiumButton(
                    text = if (editingTask == null) "Create Reward Task" else "Update Task Details",
                    onClick = {
                        val rewardVal = rewardStr.toDoubleOrNull() ?: 0.0
                        if (taskTitleInput.isBlank() || rewardVal <= 0.0) {
                            Toast.makeText(context, "Provide standard valid Slogan & positive Taka reward value.", Toast.LENGTH_SHORT).show()
                            return@PremiumButton
                        }
                        
                        saving = true
                        val cleanTask = RewardTask(
                            id = editingTask?.id ?: "",
                            title = taskTitleInput.trim(),
                            reward = rewardVal,
                            active = activeState
                        )
                        FirebaseManager.saveTask(cleanTask) { ok, msg ->
                            saving = false
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            if (ok) {
                                editingTask = null
                            }
                        }
                    },
                    isLoading = saving,
                    modifier = Modifier.weight(2f),
                    backgroundColor = AccentPurple
                )
            }
        }

        // Active list displays
        Text(
            text = "Active Reward Plan Matrix",
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(tasks) { task ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = "Payout: ৳ ${String.format("%.2f", task.reward)} • Status: ${if (task.active) "ACTIVE" else "DISABLED"}",
                                color = if (task.active) SuccessGreen else DangerRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Row {
                            IconButton(onClick = { editingTask = task }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Task details", tint = PrimaryIndigo)
                            }
                            IconButton(onClick = {
                                FirebaseManager.deleteRewardTask(task.id) { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

// SUB-TAB C: ALL PAYOUT REQUESTS LISTENER
@Composable
fun AdminPayoutsSubTab(withdrawals: List<Withdrawal>) {
    val pendingWithdrawals = withdrawals.filter { it.status == "Pending" }
    val historyWithdrawals = withdrawals.filter { it.status != "Pending" }
    
    var showOnlyPending by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        
        GradientIconHeader(
            title = "Payout Requests Broker",
            subtitle = "Admin verifies claims. Approving transfers funds while Rejecting returns Taka assets.",
            icon = Icons.Default.ReceiptLong,
            iconColor = SuccessGreen
        )

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .background(if (showOnlyPending) AccentPurple.copy(alpha = 0.2f) else CardBackground, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        if (showOnlyPending) AccentPurple else GlassBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { showOnlyPending = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PENDING (${pendingWithdrawals.size})",
                    color = if (showOnlyPending) TextPrimary else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .background(if (!showOnlyPending) AccentPurple.copy(alpha = 0.2f) else CardBackground, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        if (!showOnlyPending) AccentPurple else GlassBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { showOnlyPending = false },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "COMPLETED (${historyWithdrawals.size})",
                    color = if (!showOnlyPending) TextPrimary else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val workList = if (showOnlyPending) pendingWithdrawals else historyWithdrawals

        if (workList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (showOnlyPending) "No pending payout requests found." else "No history payouts recorded yet.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(workList) { item ->
                    AdminPayoutItemCard(withdrawal = item)
                }
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun AdminPayoutItemCard(withdrawal: Withdrawal) {
    val context = LocalContext.current
    var updatingState by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "User (UID): ${withdrawal.userUsername}",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Email ID: ${withdrawal.userEmail}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "bKash Mobile: ${withdrawal.bkashNumber}",
                        color = AccentPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "৳ ${String.format("%.2f", withdrawal.amount)}",
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Text(
                        text = android.text.format.DateFormat.format("yyyy-MM-dd hh:mm a", withdrawal.createdAt).toString(),
                        color = TextSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = GlassBorder)
            Spacer(modifier = Modifier.height(14.dp))

            if (withdrawal.status == "Pending") {
                if (updatingState) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                updatingState = true
                                FirebaseManager.rejectWithdrawal(withdrawal) { ok, msg ->
                                    updatingState = false
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Reject & Refund", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                updatingState = true
                                FirebaseManager.approveWithdrawal(withdrawal.id) { ok, msg ->
                                    updatingState = false
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Approve Payment", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val statColor = if (withdrawal.status == "Approved") SuccessGreen else DangerRed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text("Payment Resolution: ", color = TextSecondary, fontSize = 12.sp)
                    Box(
                        modifier = Modifier
                            .background(statColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .border(1.dp, statColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = withdrawal.status,
                            color = statColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
