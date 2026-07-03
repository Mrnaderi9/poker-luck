package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val chips: Long = 25000L, // Starting balance 25k chips
    val wins: Int = 0,
    val losses: Int = 0,
    val vipLevel: Int = 0, // 0: Normal, 1: Bronze, 2: Silver, 3: Gold VIP
    val adFree: Boolean = false,
    val isFirstTime: Boolean = true
)
