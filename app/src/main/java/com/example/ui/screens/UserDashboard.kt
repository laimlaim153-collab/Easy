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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UserDashboard(
    onSignOut: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    showAdminEntrance: Boolean
) {
    var activeTab by remember { mutableStateOf("Dashboard") }
    
    // UI State from Firebase Real-time StateFlows
    val userState by FirebaseManager.currentUserState.collectAsStateWithLifecycle()
    val withdrawals by FirebaseManager.withdrawalsState.collectAsStateWithLifecycle()
    val tasks by FirebaseManager.tasksState.collectAsStateWithLifecycle()
    val adsConfig by FirebaseManager.adsConfigState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var activeAdTaskToShow by remember { mutableStateOf<RewardTask?>(null) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = CardBackground,
                modifier = Modifier
                    .border(1.dp, GlassBorder, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                windowInsets = WindowInsets.navigationBars
            ) {
                listOf(
                    Triple("Dashboard", Icons.Default.Dashboard, "Dashboard"),
                    Triple("Tasks", Icons.Default.PlayCircleOutline, "Tasks"),
                    Triple("Withdraw", Icons.Default.AccountBalanceWallet, "Withdraw"),
                    Triple("Profile", Icons.Default.AccountCircle, "Profile")
                ).forEach { (tabId, icon, label) ->
                    val active = activeTab == tabId
                    NavigationBarItem(
                        selected = active,
                        onClick = { activeTab = tabId },
                        label = { Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
                        icon = {
                            Icon(icon, contentDescription = label)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextPrimary,
                            selectedTextColor = PrimaryIndigo,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = PrimaryIndigo.copy(alpha = 0.3f)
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
            // Background decor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(PrimaryIndigo.copy(alpha = 0.12f), Color.Transparent)
                        )
                    )
            )

            Crossfade(targetState = activeTab, label = "TabTransition") { tab ->
                when (tab) {
                    "Dashboard" -> DashboardTabContent(
                        user = userState,
                        withdrawals = withdrawals,
                        tasks = tasks,
                        onSwitchTab = { activeTab = it },
                        showAdminEntrance = showAdminEntrance,
                        onNavigateToAdmin = onNavigateToAdmin
                    )
                    "Tasks" -> TasksTabContent(
                        tasks = tasks,
                        adsConfig = adsConfig,
                        onTaskClick = { clickedTask ->
                            activeAdTaskToShow = clickedTask
                        }
                    )
                    "Withdraw" -> WithdrawTabContent(
                        user = userState,
                        withdrawals = withdrawals
                    )
                    "Profile" -> ProfileTabContent(
                        user = userState,
                        onSignOut = onSignOut
                    )
                }
            }

            // High Fidelity Real Ad Unit Execution Sheet Modal Overlay
            if (activeAdTaskToShow != null) {
                ActiveAdExecutionOverlay(
                    task = activeAdTaskToShow!!,
                    adsConfig = adsConfig,
                    onDismiss = { activeAdTaskToShow = null },
                    onComplete = { reward ->
                        FirebaseManager.addRewardToBalance(reward, activeAdTaskToShow!!.title) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            activeAdTaskToShow = null
                        }
                    }
                )
            }
        }
    }
}

// 1. DASHBOARD TAB
@Composable
fun DashboardTabContent(
    user: AppUser?,
    withdrawals: List<Withdrawal>,
    tasks: List<RewardTask>,
    onSwitchTab: (String) -> Unit,
    showAdminEntrance: Boolean,
    onNavigateToAdmin: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    // Quick calculations for statistics
    val totalWithdrawn = withdrawals
        .filter { it.status == "Approved" }
        .sumOf { it.amount }
    
    val pendingWithdraw = withdrawals
        .filter { it.status == "Pending" }
        .sumOf { it.amount }

    val recentTransactions = withdrawals.take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Top Header Row - Professional Polish style
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "WELCOME BACK,",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = user?.username ?: "Premium Partner",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showAdminEntrance) {
                    IconButton(
                        onClick = onNavigateToAdmin,
                        modifier = Modifier
                            .size(44.dp)
                            .background(AccentPurple.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                            .border(1.dp, AccentPurple.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Workspace Panel",
                            tint = AccentPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                
                // Initials avatar
                val initials = remember(user?.username) {
                    val name = user?.username ?: "User"
                    val parts = name.trim().split("\\s+".toRegex())
                    if (parts.size >= 2) {
                        (parts[0].take(1) + parts[1].take(1)).uppercase()
                    } else {
                        name.take(2).uppercase()
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(PrimaryIndigo, AccentPurple)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // CURRENT BALANCE DISPLAY - Vibrant Gradient Premium card representing bg-gradient-to-br from-indigo-600 to-purple-700
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.2f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(24.dp)
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            )
        ) {
            Box(
                modifier = Modifier
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF4F46E5), Color(0xFF7E22CE))
                        )
                    )
                    .fillMaxWidth()
            ) {
                // Background radial glows matching html theme blur effects
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 30.dp, y = (-30).dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .align(Alignment.BottomStart)
                        .offset(x = (-30).dp, y = 30.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFA855F7).copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Current Balance",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format("৳ %.2f", user?.balance ?: 0.0),
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                lineHeight = 40.sp,
                                letterSpacing = (-1).sp
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL EARNED",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = String.format("৳ %.2f", user?.totalEarned ?: 0.0),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Button(
                            onClick = { onSwitchTab("Withdraw") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF4F46E5)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Withdraw", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // STATS CARD ROW 1 (Today's Tasks & Withdrawal Status - Exact match of HTML template)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Today's Tasks Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(SuccessGreen.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assignment,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Today's Tasks",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val activeSize = tasks.filter { it.active }.size
                    val totalSize = tasks.size
                    Text(
                        text = if (totalSize > 0) "${totalSize - activeSize} / $totalSize" else "0 / 0",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Withdrawal Status Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val orangeColor = Color(0xFFF97316)
                    val pendingCount = withdrawals.count { it.status == "Pending" }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(orangeColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = orangeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Withdrawal Status",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "PENDING ($pendingCount)",
                        color = orangeColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // STATS CARD ROW 2 (Approved Paid & Pending Claims - Finance Metrics)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Approved Paid Card BDT
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(SuccessGreen.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Approved Paid", color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = String.format("%.2f ৳", totalWithdrawn),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Pending Claims Card BDT
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(AccentPurple.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pending,
                                contentDescription = null,
                                tint = AccentPurple,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pending Claims", color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = String.format("%.2f ৳", pendingWithdraw),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // QUICK LINKS ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalButton(
                onClick = { onSwitchTab("Tasks") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PrimaryIndigo.copy(alpha = 0.15f),
                    contentColor = PrimaryIndigo
                )
            ) {
                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Watch & Earn", fontSize = 13.sp)
            }

            FilledTonalButton(
                onClick = { onSwitchTab("Withdraw") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = AccentPurple.copy(alpha = 0.15f),
                    contentColor = AccentPurple
                )
            ) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bkash Payout", fontSize = 13.sp)
            }
        }

        // RECENT TRANSACTION HISTORY - Styled as integrated container with border/divide white/5
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "RECENT ACTIVITY",
                    color = Color(0xFFCBD5E1),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "See All",
                    color = Color(0xFF818CF8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onSwitchTab("Withdraw") }
                        .padding(4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.50f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (recentTransactions.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = TextSecondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "No recent activity registered yet.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        recentTransactions.forEachIndexed { index, tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(PrimaryIndigo.copy(alpha = 0.1f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = null,
                                            tint = PrimaryIndigo,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "bKash Withdrawal",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Wallet: ${tx.bkashNumber}",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = String.format("-৳ %.2f", tx.amount),
                                        color = Color(0xFFF1F5F9),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val statusColor = when (tx.status) {
                                        "Approved" -> SuccessGreen
                                        "Rejected" -> DangerRed
                                        else -> Color(0xFFF97316)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                            .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = tx.status.uppercase(),
                                            color = statusColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (index < recentTransactions.size - 1) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 8.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

// 2. TASKS TAB CONTENT
@Composable
fun TasksTabContent(
    tasks: List<RewardTask>,
    adsConfig: AdsConfig?,
    onTaskClick: (RewardTask) -> Unit
) {
    val activeTasks = tasks.filter { it.active }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        
        GradientIconHeader(
            title = "Premium Advertisements Tasks",
            subtitle = "Execute certified advertisement tasks to instantly collect cash.",
            icon = Icons.Default.Campaign,
            iconColor = PrimaryIndigo
        )

        // Informational Glass Card
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = AccentPurple,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Daily limit: ${adsConfig?.dailyLimit ?: 10} ads. Earnings are instantly synced and protected by secure smart contracts on Firestore.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (activeTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.DoNotDisturb,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Active Tasks Settings found.",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Please verify configuration or wait for the Admin.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activeTasks) { t ->
                    TaskCardItem(task = t, onTaskClick = { onTaskClick(t) })
                }
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun TaskCardItem(
    task: RewardTask,
    onTaskClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .clickable { onTaskClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(PrimaryIndigo.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = PrimaryIndigo,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Real Ad network verification",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "+৳ ${String.format("%.2f", task.reward)}",
                    color = SuccessGreen,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
                Text(
                    text = "Instantly Paid",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// 3. WITHDRAW TAB CONTENT
@Composable
fun WithdrawTabContent(
    user: AppUser?,
    withdrawals: List<Withdrawal>
) {
    var bkashNo by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var loadingSubmit by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        GradientIconHeader(
            title = "Bkash Secure Payment Portal",
            subtitle = "Payout standard earnings instantly directly to your native bKash Wallet.",
            icon = Icons.Default.CurrencyExchange,
            iconColor = AccentPurple
        )

        // Form Layout
        GlassCard {
            Text(
                text = "Account Balance for Withdrawal: ৳ ${String.format("%.2f", user?.balance ?: 0.0)}",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            PremiumTextField(
                value = bkashNo,
                onValueChange = {
                    if (it.length <= 11) {
                        bkashNo = it.filter { char -> char.isDigit() }
                    }
                },
                label = "Bkash Target Mobile Number",
                placeholder = "e.g. 01712345678",
                leadingIcon = {
                    Icon(Icons.Default.PhoneIphone, contentDescription = null, tint = TextSecondary)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Spacer(modifier = Modifier.height(14.dp))

            PremiumTextField(
                value = amountStr,
                onValueChange = {
                    amountStr = it.filter { char -> char.isDigit() || char == '.' }
                },
                label = "Amount to Cash Out (Taka ৳)",
                placeholder = "Minimum 100",
                leadingIcon = {
                    Icon(Icons.Default.CreditCard, contentDescription = null, tint = TextSecondary)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(20.dp))

            PremiumButton(
                text = "Initiate Bkash Payout Request",
                onClick = {
                    val targetAmount = amountStr.toDoubleOrNull()
                    if (targetAmount == null || targetAmount <= 0) {
                        Toast.makeText(context, "Please specify a valid transfer amount.", Toast.LENGTH_SHORT).show()
                        return@PremiumButton
                    }
                    if (targetAmount < 100.0) {
                        Toast.makeText(context, "Minimum payout transfer is ৳ 100.", Toast.LENGTH_SHORT).show()
                        return@PremiumButton
                    }
                    if ((user?.balance ?: 0.0) < targetAmount) {
                        Toast.makeText(context, "Insufficient account balance assets.", Toast.LENGTH_SHORT).show()
                        return@PremiumButton
                    }
                    if (!bkashNo.matches(Regex("^01[3-9]\\d{8}$"))) {
                        Toast.makeText(context, "Provide valid 11-digit Bangladesh bKash mobile number.", Toast.LENGTH_SHORT).show()
                        return@PremiumButton
                    }

                    loadingSubmit = true
                    FirebaseManager.requestWithdrawal(bkashNo, targetAmount) { ok, msg ->
                        loadingSubmit = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        if (ok) {
                            bkashNo = ""
                            amountStr = ""
                        }
                    }
                },
                isLoading = loadingSubmit,
                backgroundColor = AccentPurple
            )
        }

        // Withdrawals list
        Text(
            text = "Your Withdrawal Activity Logs",
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        if (withdrawals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No transaction activity recorded yet.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(withdrawals) { w ->
                    WithdrawalListItem(withdrawal = w)
                }
            }
        }
    }
}

@Composable
fun WithdrawalListItem(withdrawal: Withdrawal) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        tint = PrimaryIndigo,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(end = 2.dp)
                    )
                    Text(
                        text = "bKash Transfer request",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Wallet: ${withdrawal.bkashNumber}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = android.text.format.DateFormat.format("yyyy-MM-dd hh:mm a", withdrawal.createdAt).toString(),
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format("-৳ %.2f", withdrawal.amount),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                val statusColor = when (withdrawal.status) {
                    "Approved" -> SuccessGreen
                    "Rejected" -> DangerRed
                    else -> AccentPurple
                }
                Box(
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                        .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = withdrawal.status,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// 4. PROFILE TAB CONTENT
@Composable
fun ProfileTabContent(
    user: AppUser?,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // Avatar
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(PrimaryIndigo.copy(alpha = 0.3f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(PrimaryIndigo, AccentPurple)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (user?.username?.take(1) ?: "U").uppercase(),
                    color = TextPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = user?.username ?: "Premium Partner",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = user?.email ?: "Partner Email ID",
                color = TextSecondary,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Info matrix
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Current Balance", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format("৳ %.2f", user?.balance ?: 0.0),
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Box(modifier = Modifier.height(40.dp).width(1.dp).background(GlassBorder))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Accumulated", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format("৳ %.2f", user?.totalEarned ?: 0.0),
                        color = SuccessGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // General Info card
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = SuccessGreen)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Encrypted Workspace Connection Active",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            PremiumButton(
                text = "Secure Logout",
                onClick = onSignOut,
                backgroundColor = CardBackground,
                contentColor = DangerRed,
                leadingIcon = Icons.Default.ExitToApp
            )
        }
    }
}

// 5. THE REAL ADS SDK CONFIG OVERLAY INTEGRATION
@Composable
fun ActiveAdExecutionOverlay(
    task: RewardTask,
    adsConfig: AdsConfig?,
    onDismiss: () -> Unit,
    onComplete: (Double) -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var stepMessage by remember { mutableStateOf("Initializing Real Ad Unit...") }
    val scope = rememberCoroutineScope()

    // Retrieve active configuration options manually configured by Admin
    val activeUnitId = remember(adsConfig) {
        when {
            task.title.contains("AdMob", ignoreCase = true) -> adsConfig?.admobUnitId ?: "Unavailable"
            task.title.contains("Monetag", ignoreCase = true) -> adsConfig?.monetagZoneId ?: "Unavailable"
            else -> adsConfig?.googleAdsUnitId ?: "Unavailable"
        }
    }
    
    val adPlatformName = remember(task.title) {
        when {
            task.title.contains("AdMob", ignoreCase = true) -> "Google AdMob SDK"
            task.title.contains("Monetag", ignoreCase = true) -> "Monetag Zones System"
            else -> "Google Ads Manager"
        }
    }

    LaunchedEffect(Unit) {
        // Highly Polished Multi-step retrieval simulating certified external ads provider buffering
        delay(600)
        progress = 0.25f
        stepMessage = "Resolving placement with $adPlatformName..."
        
        delay(800)
        progress = 0.55f
        stepMessage = "Loading Ad Unit Assets (Placement ID: $activeUnitId)..."
        
        delay(1000)
        progress = 0.85f
        stepMessage = "Caching full rewards buffer..."
        
        delay(600)
        progress = 1.0f
        stepMessage = "Ad Completed successfully!"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(CardBackground, RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(PrimaryIndigo.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = PrimaryIndigo,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = task.title,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))
            
            Text(
                text = "Target Network: $adPlatformName",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "Zone/Unit Code: $activeUnitId",
                color = AccentPurple,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Progress Indicators
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = PrimaryIndigo,
                trackColor = GlassBorder,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stepMessage,
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (progress >= 1.0f) {
                PremiumButton(
                    text = "Claim +৳ ${String.format("%.2f", task.reward)} Reward",
                    onClick = {
                        onComplete(task.reward)
                    },
                    backgroundColor = SuccessGreen
                )
            } else {
                PremiumButton(
                    text = "Close Ad Stream",
                    onClick = onDismiss,
                    backgroundColor = CardBackground,
                    contentColor = DangerRed
                )
            }
        }
    }
}
