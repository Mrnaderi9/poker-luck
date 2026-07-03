package com.example.data

import kotlinx.coroutines.flow.Flow

class PokerRepository(private val pokerDao: PokerDao) {
    val userProfile: Flow<UserProfile?> = pokerDao.getUserProfile()
    val transactions: Flow<List<Transaction>> = pokerDao.getAllTransactions()

    suspend fun updateProfile(profile: UserProfile) {
        pokerDao.saveUserProfile(profile)
    }

    suspend fun addTransaction(transaction: Transaction) {
        pokerDao.insertTransaction(transaction)
    }
}
