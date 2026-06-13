package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FirebaseManager
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.UserDashboard
import com.example.ui.screens.AdminDashboard
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize programmatic Firebase config matching provided details
        FirebaseManager.initFirebase(applicationContext)
        
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    RewardAppNavigation()
                }
            }
        }
    }
}

@Composable
fun RewardAppNavigation() {
    val authUid by FirebaseManager.authState.collectAsStateWithLifecycle()
    val currentUser by FirebaseManager.currentUserState.collectAsStateWithLifecycle()
    var showAdminView by remember { mutableStateOf(false) }

    // Hard reset back to user view if user signs out
    LaunchedEffect(authUid) {
        if (authUid == null) {
            showAdminView = false
        }
    }

    if (authUid == null) {
        AuthScreen(
            onAuthSuccess = {
                // Resolved automatically via real-time AuthStateListener callback in FirebaseManager
            }
        )
    } else {
        val isAdmin = currentUser?.email == FirebaseManager.ADMIN_EMAIL
        
        if (showAdminView && isAdmin) {
            AdminDashboard(
                onExitAdmin = { showAdminView = false }
            )
        } else {
            UserDashboard(
                onSignOut = {
                    FirebaseManager.logout()
                },
                onNavigateToAdmin = {
                    showAdminView = true
                },
                showAdminEntrance = isAdmin
            )
        }
    }
}
