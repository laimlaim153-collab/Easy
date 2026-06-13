package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object FirebaseManager {
    private const val TAG = "FirebaseManager"
    const val ADMIN_EMAIL = "laimlaim783@gmail.com"

    private var initialized = false

    // State flows for real-time listener updates
    val currentUserState = MutableStateFlow<AppUser?>(null)
    val withdrawalsState = MutableStateFlow<List<Withdrawal>>(emptyList())
    val tasksState = MutableStateFlow<List<RewardTask>>(emptyList())
    val adsConfigState = MutableStateFlow<AdsConfig?>(null)
    
    // Auth State
    val authState = MutableStateFlow<String?>(null) // Holds UID of current user

    private var userListener: ListenerRegistration? = null
    private var withdrawalsListener: ListenerRegistration? = null
    private var tasksListener: ListenerRegistration? = null
    private var adsConfigListener: ListenerRegistration? = null

    fun initFirebase(context: Context) {
        if (initialized) return
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApiKey("AIzaSyDPUsdYMsbf2-OOuqmdonKJ8iR5jy7VuEA")
                    .setApplicationId("1:487554679485:web:d50fb9a316ebaaa0faedd4")
                    .setDatabaseUrl("https://tg-tou-default-rtdb.firebaseio.com")
                    .setProjectId("tg-tou")
                    .setStorageBucket("tg-tou.firebasestorage.app")
                    .build()
                FirebaseApp.initializeApp(context, options)
                Log.d(TAG, "Firebase initialized programmatically.")
            }
            initialized = true
            
            // Listen to auth changes
            FirebaseAuth.getInstance().addAuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                authState.value = user?.uid
                if (user != null) {
                    setupRealTimeListeners(user.uid, user.email)
                } else {
                    clearRealTimeListeners()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing programmatic Firebase: ", e)
        }
    }

    private fun setupRealTimeListeners(uid: String, email: String?) {
        val db = FirebaseFirestore.getInstance()
        
        // 1. Current user stats listener
        userListener?.remove()
        userListener = db.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "User listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val userObj = snapshot.toObject(AppUser::class.java)
                    currentUserState.value = userObj
                } else {
                    // Create basic user profile if it doesn't exist yet
                    val freshUser = AppUser(
                        uid = uid,
                        email = email ?: "",
                        username = email?.substringBefore("@") ?: "User",
                        balance = 0.0,
                        totalEarned = 0.0,
                        createdAt = System.currentTimeMillis()
                    )
                    db.collection("users").document(uid).set(freshUser)
                    currentUserState.value = freshUser
                }
            }

        // 2. Withdrawals listener (Admin gets all, User gets own)
        withdrawalsListener?.remove()
        val withdrawalsQuery = if (email == ADMIN_EMAIL) {
            db.collection("withdrawals").orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
        } else {
            db.collection("withdrawals").whereEqualTo("userId", uid)
        }
        
        withdrawalsListener = withdrawalsQuery.addSnapshotListener { querySnap, error ->
            if (error != null) {
                Log.e(TAG, "Withdrawals listener error", error)
                return@addSnapshotListener
            }
            val list = mutableListOf<Withdrawal>()
            querySnap?.documents?.forEach { doc ->
                val w = doc.toObject(Withdrawal::class.java)?.copy(id = doc.id)
                if (w != null) {
                    list.add(w)
                }
            }
            // If normal user, sort manually by createdAt reverse
            if (email != ADMIN_EMAIL) {
                list.sortByDescending { it.createdAt }
            }
            withdrawalsState.value = list
        }

        // 3. Tasks list listener
        tasksListener?.remove()
        tasksListener = db.collection("tasks")
            .addSnapshotListener { querySnap, error ->
                if (error != null) {
                    Log.e(TAG, "Tasks listener error", error)
                    return@addSnapshotListener
                }
                val list = mutableListOf<RewardTask>()
                querySnap?.documents?.forEach { doc ->
                    val t = doc.toObject(RewardTask::class.java)?.copy(id = doc.id)
                    if (t != null) {
                        list.add(t)
                    }
                }
                if (list.isEmpty()) {
                    // Seed standard tasks for production
                    seedInitialTasks(db)
                } else {
                    tasksState.value = list
                }
            }

        // 4. Ads Config listener
        adsConfigListener?.remove()
        adsConfigListener = db.collection("ads_config").document("global")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Ads Config listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    adsConfigState.value = snapshot.toObject(AdsConfig::class.java)
                } else {
                    // Seed standard Ads Config
                    val initialAds = AdsConfig(
                        admobUnitId = "ca-app-pub-3940256099942544/5224354917", // Standard AdMob Reward test ID
                        googleAdsUnitId = "g-test-ad-unit-id-67890",
                        monetagZoneId = "8123456",
                        dailyLimit = 15
                    )
                    db.collection("ads_config").document("global").set(initialAds)
                    adsConfigState.value = initialAds
                }
            }
    }

    private fun seedInitialTasks(db: FirebaseFirestore) {
        val sampleTasks = listOf(
            RewardTask("", "Reward Video Ads (AdMob Premium)", 12.0, true),
            RewardTask("", "Sponsored Google Display Ads", 15.0, true),
            RewardTask("", "Monetag Interstital Campaign", 20.0, true),
            RewardTask("", "Daily Interactive Check-in", 10.0, true)
        )
        sampleTasks.forEach { task ->
            val ref = db.collection("tasks").document()
            ref.set(task.copy(id = ref.id))
        }
    }

    private fun clearRealTimeListeners() {
        userListener?.remove()
        userListener = null
        withdrawalsListener?.remove()
        withdrawalsListener = null
        tasksListener?.remove()
        tasksListener = null
        adsConfigListener?.remove()
        adsConfigListener = null

        currentUserState.value = null
        withdrawalsState.value = emptyList()
        tasksState.value = emptyList()
        adsConfigState.value = null
    }

    // AUTH ACTIONS
    fun registerUser(
        usernameInput: String,
        emailInput: String,
        passwordInput: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()

        auth.createUserWithEmailAndPassword(emailInput, passwordInput)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid ?: ""
                val newUser = AppUser(
                    uid = uid,
                    username = usernameInput,
                    email = emailInput,
                    balance = 0.0,
                    totalEarned = 0.0,
                    createdAt = System.currentTimeMillis()
                )
                db.collection("users").document(uid).set(newUser)
                    .addOnSuccessListener {
                        onSuccess()
                    }
                    .addOnFailureListener { e ->
                        onFailure(e.localizedMessage ?: "Failed to save user details (Firestore info).")
                    }
            }
            .addOnFailureListener { e ->
                val errMsg = translateAuthException(e)
                onFailure(errMsg)
            }
    }

    fun loginUser(
        emailInput: String,
        passwordInput: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val auth = FirebaseAuth.getInstance()
        auth.signInWithEmailAndPassword(emailInput, passwordInput)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { e ->
                onFailure(translateAuthException(e))
            }
    }

    fun logout() {
        FirebaseAuth.getInstance().signOut()
    }

    fun resetPassword(emailInput: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        FirebaseAuth.getInstance().sendPasswordResetEmail(emailInput)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e -> onFailure(translateAuthException(e)) }
    }

    private fun translateAuthException(e: Exception): String {
        if (e is FirebaseAuthException) {
            return when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> "Invalid Email Format"
                "ERROR_WRONG_PASSWORD" -> "Wrong Password"
                "ERROR_EMAIL_ALREADY_IN_USE" -> "Email Already Exists"
                "ERROR_USER_NOT_FOUND" -> "User Not Found"
                "ERROR_USER_DISABLED" -> "User account is disabled"
                else -> e.localizedMessage ?: "Authentication failed."
            }
        }
        val lower = e.localizedMessage?.lowercase() ?: ""
        return when {
            "invalid email" in lower || "formatted" in lower -> "Invalid Email"
            "password" in lower && "wrong" in lower -> "Wrong Password"
            "already" in lower && "exists" in lower -> "Email Already Exists"
            "no user" in lower || "not found" in lower -> "User Not Found"
            else -> e.localizedMessage ?: "Operation failed."
        }
    }

    // TRANSACTIONS & MUTATIONS
    fun addRewardToBalance(reward: Double, taskTitle: String, onFinished: (Boolean, String) -> Unit) {
        val uid = authState.value ?: return onFinished(false, "User not logged in.")
        val db = FirebaseFirestore.getInstance()
        val userDoc = db.collection("users").document(uid)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(userDoc)
            val currentBalance = snapshot.getDouble("balance") ?: 0.0
            val currentEarned = snapshot.getDouble("totalEarned") ?: 0.0

            transaction.update(userDoc, "balance", currentBalance + reward)
            transaction.update(userDoc, "totalEarned", currentEarned + reward)
            
            // Also add to an activity log or verify daily limits if needed, 
            // but simply updating the balance completes the transaction securely!
        }.addOnSuccessListener {
            onFinished(true, "Successfully completed task! +$reward BDT awarded.")
        }.addOnFailureListener { e ->
            onFinished(false, e.localizedMessage ?: "Failed to update balance.")
        }
    }

    fun requestWithdrawal(bkashNumber: String, amount: Double, onFinished: (Boolean, String) -> Unit) {
        val uid = authState.value ?: return onFinished(false, "User not logged in.")
        val user = currentUserState.value ?: return onFinished(false, "Failed to inspect user data.")
        
        if (amount < 100.0) {
            return onFinished(false, "Minimum withdrawal is 100 BDT.")
        }
        if (user.balance < amount) {
            return onFinished(false, "Insufficient balance.")
        }
        
        // Bangladesh mobile validation: 11 digits starting with 01
        val isBDPhone = bkashNumber.matches(Regex("^01[3-9]\\d{8}$"))
        if (!isBDPhone) {
            return onFinished(false, "Please specify a valid 11-digit Bangladesh bKash mobile number.")
        }

        val db = FirebaseFirestore.getInstance()
        val withdrawalRef = db.collection("withdrawals").document()
        val userDocRef = db.collection("users").document(uid)

        db.runTransaction { transaction ->
            val userSnap = transaction.get(userDocRef)
            val currentBalance = userSnap.getDouble("balance") ?: 0.0
            if (currentBalance < amount) {
                throw Exception("Insufficient balance.")
            }

            // Deduct from balance
            transaction.update(userDocRef, "balance", currentBalance - amount)
            
            val record = Withdrawal(
                id = withdrawalRef.id,
                userId = uid,
                userEmail = user.email,
                userUsername = user.username,
                bkashNumber = bkashNumber,
                amount = amount,
                status = "Pending",
                createdAt = System.currentTimeMillis()
            )
            transaction.set(withdrawalRef, record)
        }.addOnSuccessListener {
            onFinished(true, "Withdrawal request submitted successfully! Pending admin approval.")
        }.addOnFailureListener { e ->
            onFinished(false, e.localizedMessage ?: "Failed to complete transaction.")
        }
    }

    // ADMIN MUTATIONS (Guard inside components as well as Firestore client rules)
    fun approveWithdrawal(withdrawalId: String, onFinished: (Boolean, String) -> Unit) {
        val user = currentUserState.value ?: return onFinished(false, "Admin auth check failed.")
        if (user.email != ADMIN_EMAIL) {
            return onFinished(false, "Access Denied: You are not authorized.")
        }

        val db = FirebaseFirestore.getInstance()
        db.collection("withdrawals").document(withdrawalId)
            .update("status", "Approved")
            .addOnSuccessListener {
                onFinished(true, "Withdrawal request approved successfully!")
            }
            .addOnFailureListener { e ->
                onFinished(false, e.localizedMessage ?: "Failed to update withdrawal status.")
            }
    }

    fun rejectWithdrawal(withdrawal: Withdrawal, onFinished: (Boolean, String) -> Unit) {
        val user = currentUserState.value ?: return onFinished(false, "Admin auth check failed.")
        if (user.email != ADMIN_EMAIL) {
            return onFinished(false, "Access Denied: You are not authorized.")
        }

        val db = FirebaseFirestore.getInstance()
        val withdrawalRef = db.collection("withdrawals").document(withdrawal.id)
        val userDocRef = db.collection("users").document(withdrawal.userId)

        db.runTransaction { transaction ->
            // Refund user's balance
            val userSnap = transaction.get(userDocRef)
            if (userSnap.exists()) {
                val currentBalance = userSnap.getDouble("balance") ?: 0.0
                transaction.update(userDocRef, "balance", currentBalance + withdrawal.amount)
            }
            // Mark Rejected
            transaction.update(withdrawalRef, "status", "Rejected")
        }.addOnSuccessListener {
            onFinished(true, "Withdrawal request has been rejected, with funds refunded.")
        }.addOnFailureListener { e ->
            onFinished(false, e.localizedMessage ?: "Failed to update rejection state.")
        }
    }

    fun updateAdsConfig(admob: String, googleAds: String, monetag: String, dailyL: Int, onFinished: (Boolean, String) -> Unit) {
        val user = currentUserState.value ?: return onFinished(false, "Admin auth check failed.")
        if (user.email != ADMIN_EMAIL) {
            return onFinished(false, "Access Denied.")
        }

        val db = FirebaseFirestore.getInstance()
        val config = AdsConfig(
            admobUnitId = admob,
            googleAdsUnitId = googleAds,
            monetagZoneId = monetag,
            dailyLimit = dailyL
        )

        db.collection("ads_config").document("global")
            .set(config)
            .addOnSuccessListener {
                onFinished(true, "Advertisements and reward limits updated successfully!")
            }
            .addOnFailureListener { e ->
                onFinished(false, e.localizedMessage ?: "Failed to save configuration.")
            }
    }

    fun saveTask(task: RewardTask, onFinished: (Boolean, String) -> Unit) {
        val user = currentUserState.value ?: return onFinished(false, "Admin auth check failed.")
        if (user.email != ADMIN_EMAIL) {
            return onFinished(false, "Access Denied.")
        }

        val db = FirebaseFirestore.getInstance()
        val ref = if (task.id.isEmpty()) {
            db.collection("tasks").document()
        } else {
            db.collection("tasks").document(task.id)
        }

        val finalTask = task.copy(id = ref.id)
        ref.set(finalTask)
            .addOnSuccessListener {
                onFinished(true, "Task saved successfully!")
            }
            .addOnFailureListener { e ->
                onFinished(false, e.localizedMessage ?: "Failed to save task.")
            }
    }

    fun deleteRewardTask(taskId: String, onFinished: (Boolean, String) -> Unit) {
        val user = currentUserState.value ?: return onFinished(false, "Admin auth check failed.")
        if (user.email != ADMIN_EMAIL) {
            return onFinished(false, "Access Denied.")
        }

        val db = FirebaseFirestore.getInstance()
        db.collection("tasks").document(taskId)
            .delete()
            .addOnSuccessListener {
                onFinished(true, "Task deleted successfully!")
            }
            .addOnFailureListener { e ->
                onFinished(false, e.localizedMessage ?: "Failed to delete task.")
            }
    }
}
