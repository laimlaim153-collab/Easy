package com.example.data

data class AppUser(
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val balance: Double = 0.0,
    val totalEarned: Double = 0.0,
    val createdAt: Long = 0L
)

data class Withdrawal(
    val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userUsername: String = "",
    val bkashNumber: String = "",
    val amount: Double = 0.0,
    val status: String = "Pending", // "Pending", "Approved", "Rejected"
    val createdAt: Long = 0L
)

data class RewardTask(
    val id: String = "",
    val title: String = "",
    val reward: Double = 0.0,
    val active: Boolean = true
)

data class AdsConfig(
    val admobUnitId: String = "",
    val googleAdsUnitId: String = "",
    val monetagZoneId: String = "",
    val dailyLimit: Int = 10
)
