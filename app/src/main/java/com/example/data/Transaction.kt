package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemName: String,
    val price: String,
    val purchaseTime: Long = System.currentTimeMillis(),
    val receiptId: String
)
