package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiService
import com.example.data.PokerDatabase
import com.example.data.PokerRepository
import com.example.data.Transaction
import com.example.data.UserProfile
import com.example.engine.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class PokerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PokerRepository
    val userProfile: StateFlow<UserProfile?>
    val transactions: StateFlow<List<Transaction>>

    // Game Table States
    var players by mutableStateOf<List<PokerPlayer>>(emptyList())
    var communityCards by mutableStateOf<List<Card>>(emptyList())
    var pot by mutableStateOf(0L)
    var currentHighestBet by mutableStateOf(0L)
    var round by mutableStateOf(GameRound.ENDED)
    var gameLog by mutableStateOf<List<String>>(emptyList())
    var activeMessage by mutableStateOf("برای شروع بازی دکمه شروع دست را بزنید")
    var isUserTurn by mutableStateOf(false)
    var showShowdownResults by mutableStateOf(false)
    var winnerAnnouncement by mutableStateOf("")

    // Active Deck
    private var deck = mutableListOf<Card>()
    private var currentPlayerTurnIndex = 0
    private var dealerIndex = 0
    private var turnsInThisRound = 0

    // Store & In-App Purchase Simulation States
    var showPaymentSheet by mutableStateOf(false)
    var selectedItemToBuy by mutableStateOf<IapItem?>(null)
    var paymentProcessing by mutableStateOf(false)
    var paymentReceipt by mutableStateOf<Transaction?>(null)

    // Simulated Ads States
    var rewardedVideoActive by mutableStateOf(false)
    var rewardedTimerSeconds by mutableStateOf(0)
    var lastAdRewardAmount by mutableStateOf(0L)

    // AI strategy coaching & Marketing advisory States
    var isAdvisorThinking by mutableStateOf(false)
    var advisorResponse by mutableStateOf("")
    var selectedCoachHandInfo by mutableStateOf("")

    init {
        val pokerDao = PokerDatabase.getDatabase(application).pokerDao()
        repository = PokerRepository(pokerDao)
        userProfile = repository.userProfile.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
        transactions = repository.transactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Initialize user profile in Database if not present
        viewModelScope.launch {
            delay(500)
            if (userProfile.value == null) {
                repository.updateProfile(UserProfile())
            }
        }

        initializePlayers()
    }

    private fun initializePlayers() {
        players = listOf(
            PokerPlayer(id = 0, name = "شما", chips = 25000L, isAi = false, avatarColorHex = "#FF5252"),
            PokerPlayer(id = 1, name = "الکس (تهاجمی)", chips = 20000L, isAi = true, personality = "Aggressive", avatarColorHex = "#2196F3"),
            PokerPlayer(id = 2, name = "کریس (محافظه‌کار)", chips = 24000L, isAi = true, personality = "Tight", avatarColorHex = "#4CAF50"),
            PokerPlayer(id = 3, name = "بیلی (بلوف‌زن)", chips = 18000L, isAi = true, personality = "Bluffer", avatarColorHex = "#9C27B0")
        )
    }

    // --- GAME ACTIONS ---

    fun startNewHand() {
        viewModelScope.launch {
            val profile = userProfile.value ?: UserProfile()
            var userChips = profile.chips

            // If user ran out of chips, give them 5,000 complimentary chips
            if (userChips < 200L) {
                userChips = 5000L
                repository.updateProfile(profile.copy(chips = userChips))
                addLog("کمک هزینه ورودی ۵,۰۰۰ چیپ به شما اهدا شد!")
            }

            // Sync players chip count with database value
            val updatedPlayers = players.map {
                if (it.id == 0) it.copy(chips = userChips, isFolded = false, isAllIn = false, currentBet = 0L)
                else {
                    // Give AI chips if they are broke
                    val chips = if (it.chips < 200L) 15000L else it.chips
                    it.copy(chips = chips, isFolded = false, isAllIn = false, currentBet = 0L)
                }
            }
            players = updatedPlayers

            // Reset deck and community cards
            deck = PokerEngine.createDeck()
            PokerEngine.shuffleDeck(deck)
            communityCards = emptyList()
            pot = 0L
            currentHighestBet = 0L
            showShowdownResults = false
            winnerAnnouncement = ""
            gameLog = emptyList()

            // Deal hole cards
            for (p in players) {
                p.holeCards = listOf(deck.removeAt(0), deck.removeAt(0))
            }

            // Post Blinds
            val sbAmount = 100L
            val bbAmount = 200L

            // Small Blind (Player 1)
            players[1].chips -= sbAmount
            players[1].currentBet = sbAmount
            pot += sbAmount

            // Big Blind (Player 2)
            players[2].chips -= bbAmount
            players[2].currentBet = bbAmount
            pot += bbAmount

            currentHighestBet = bbAmount
            round = GameRound.PRE_FLOP
            turnsInThisRound = 0

            // Under the gun (Player 3) acts first in Pre-flop
            currentPlayerTurnIndex = 3
            addLog("دست جدید شروع شد. بلایند کوچک ۱۰۰ و بلایند بزرگ ۲۰۰ چیپ پرداخت شد.")
            
            // Start turn flow
            processCurrentTurn()
        }
    }

    private fun processCurrentTurn() {
        val activePlayers = players.filter { !it.isFolded && !it.isAllIn }
        
        // If only one player is left, they win the pot!
        if (activePlayers.size == 1) {
            handleSinglePlayerWin(activePlayers[0])
            return
        }

        // Check if current round betting is completed
        val nonFolded = players.filter { !it.isFolded }
        val allMatched = nonFolded.all { it.currentBet == currentHighestBet || it.isAllIn }

        if (allMatched && turnsInThisRound >= nonFolded.size) {
            advanceRound()
            return
        }

        val currentPlayer = players[currentPlayerTurnIndex]
        if (currentPlayer.isFolded || currentPlayer.isAllIn) {
            moveToNextPlayer()
            return
        }

        if (!currentPlayer.isAi) {
            isUserTurn = true
            activeMessage = "نوبت شماست! تصمیم بگیرید."
        } else {
            isUserTurn = false
            activeMessage = "نوبت ${currentPlayer.name} است..."
            viewModelScope.launch {
                delay(1500) // Artificial thinking delay
                executeAiDecision(currentPlayer)
            }
        }
    }

    private fun executeAiDecision(ai: PokerPlayer) {
        val decision = PokerEngine.makeDecision(ai, currentHighestBet, pot, communityCards)
        val action = decision.first
        val amount = decision.second

        when (action) {
            "FOLD" -> {
                ai.isFolded = true
                addLog("${ai.name} کارت‌های خود را ریخت (Fold).")
            }
            "CHECK" -> {
                addLog("${ai.name} بازی را رد کرد (Check).")
            }
            "CALL" -> {
                val callAmount = amount.coerceAtMost(ai.chips)
                ai.chips -= callAmount
                ai.currentBet += callAmount
                pot += callAmount
                if (ai.chips == 0L) ai.isAllIn = true
                addLog("${ai.name} شرط را قبول کرد (Call) با ${callAmount} چیپ.")
            }
            "RAISE", "BET" -> {
                val raiseAmount = amount.coerceAtMost(ai.chips)
                ai.chips -= raiseAmount
                ai.currentBet += raiseAmount
                pot += raiseAmount
                currentHighestBet = ai.currentBet
                if (ai.chips == 0L) ai.isAllIn = true
                addLog("${ai.name} شرط را به ${ai.currentBet} افزایش داد (Raise).")
            }
        }

        moveToNextPlayer()
    }

    fun executeUserAction(action: String, raiseAmount: Long = 0L) {
        if (!isUserTurn) return
        isUserTurn = false

        val user = players[0]
        val totalToCall = currentHighestBet - user.currentBet

        when (action) {
            "FOLD" -> {
                user.isFolded = true
                addLog("شما کارت‌های خود را ریختید (Fold).")
            }
            "CHECK" -> {
                if (totalToCall == 0L) {
                    addLog("شما بازی را رد کردید (Check).")
                } else {
                    // Cannot check, force call
                    val callAmount = totalToCall.coerceAtMost(user.chips)
                    user.chips -= callAmount
                    user.currentBet += callAmount
                    pot += callAmount
                    if (user.chips == 0L) user.isAllIn = true
                    addLog("شما شرط را با ${callAmount} چیپ قبول کردید (Call).")
                }
            }
            "CALL" -> {
                val callAmount = totalToCall.coerceAtMost(user.chips)
                user.chips -= callAmount
                user.currentBet += callAmount
                pot += callAmount
                if (user.chips == 0L) user.isAllIn = true
                addLog("شما شرط را با ${callAmount} چیپ قبول کردید (Call).")
            }
            "RAISE" -> {
                val finalRaise = (totalToCall + raiseAmount).coerceAtMost(user.chips)
                user.chips -= finalRaise
                user.currentBet += finalRaise
                pot += finalRaise
                currentHighestBet = user.currentBet
                if (user.chips == 0L) user.isAllIn = true
                addLog("شما شرط را به ${user.currentBet} چیپ افزایش دادید (Raise).")
            }
        }

        // Save updated chips to db immediately
        saveUserChips(user.chips)
        moveToNextPlayer()
    }

    private fun moveToNextPlayer() {
        turnsInThisRound++
        currentPlayerTurnIndex = (currentPlayerTurnIndex + 1) % players.size
        processCurrentTurn()
    }

    private fun advanceRound() {
        turnsInThisRound = 0
        // Clear current bets for next betting round
        for (p in players) {
            p.currentBet = 0L
        }
        currentHighestBet = 0L

        when (round) {
            GameRound.PRE_FLOP -> {
                // Deal Flop (3 cards)
                communityCards = listOf(deck.removeAt(0), deck.removeAt(0), deck.removeAt(0))
                round = GameRound.FLOP
                currentPlayerTurnIndex = 0 // Small blind acts first in post-flop, but we start at user (0) for ease
                addLog("مرحله فلاپ (Flop) صادر شد: سه کارت روی میز قرار گرفت.")
                processCurrentTurn()
            }
            GameRound.FLOP -> {
                // Deal Turn (1 card)
                communityCards = communityCards + deck.removeAt(0)
                round = GameRound.TURN
                currentPlayerTurnIndex = 0
                addLog("مرحله ترن (Turn) صادر شد: کارت چهارم روی میز قرار گرفت.")
                processCurrentTurn()
            }
            GameRound.TURN -> {
                // Deal River (1 card)
                communityCards = communityCards + deck.removeAt(0)
                round = GameRound.RIVER
                currentPlayerTurnIndex = 0
                addLog("مرحله ریور (River) صادر شد: کارت پنجم روی میز قرار گرفت.")
                processCurrentTurn()
            }
            GameRound.RIVER -> {
                evaluateAndEndHand()
            }
            else -> {}
        }
    }

    private fun evaluateAndEndHand() {
        round = GameRound.SHOWDOWN
        isUserTurn = false
        activeMessage = "نمایش کارت‌ها (Showdown)!"

        val activePlayers = players.filter { !it.isFolded }
        val evaluatedResults = activePlayers.map {
            val result = PokerEngine.evaluateHand(it.holeCards + communityCards)
            it to result
        }

        // Find the best hand priority & tie breaker
        val bestHand = evaluatedResults.maxWithOrNull(
            compareBy<Pair<PokerPlayer, HandResult>> { it.second.rank.priority }
                .thenBy { it.second.tieBreakerScore }
        )

        val winners = evaluatedResults.filter {
            it.second.rank.priority == bestHand?.second?.rank?.priority &&
                    it.second.tieBreakerScore == bestHand.second.tieBreakerScore
        }

        val share = pot / winners.size
        val winnerNames = winners.map { it.first.name }

        // Distribute pot
        for (w in winners) {
            w.first.chips += share
        }

        winnerAnnouncement = if (winners.size > 1) {
            "تساوی! برندگان: ${winnerNames.joinToString()} با ترکیب ${winners[0].second.rank.labelFa} (${share} چیپ برای هر نفر)"
        } else {
            "برنده دست: ${winners[0].first.name} با ترکیب ${winners[0].second.rank.labelFa} (+${share} چیپ)"
        }

        addLog("نمایش نهایی: $winnerAnnouncement")

        // Sync user's chips to DB & increment wins/losses
        viewModelScope.launch {
            val profile = userProfile.value ?: UserProfile()
            val userIsWinner = winners.any { it.first.id == 0 }
            
            val updatedProfile = profile.copy(
                chips = players[0].chips,
                wins = if (userIsWinner) profile.wins + 1 else profile.wins,
                losses = if (!userIsWinner && !players[0].isFolded) profile.losses + 1 else profile.losses,
                isFirstTime = false
            )
            repository.updateProfile(updatedProfile)
        }

        showShowdownResults = true
    }

    private fun handleSinglePlayerWin(winner: PokerPlayer) {
        round = GameRound.SHOWDOWN
        winner.chips += pot
        winnerAnnouncement = "همه ریختند (Fold) و ${winner.name} کل پات (${pot} چیپ) را برد!"
        addLog(winnerAnnouncement)

        // Sync user state
        viewModelScope.launch {
            val profile = userProfile.value ?: UserProfile()
            val userIsWinner = winner.id == 0
            val updatedProfile = profile.copy(
                chips = players[0].chips,
                wins = if (userIsWinner) profile.wins + 1 else profile.wins
            )
            repository.updateProfile(updatedProfile)
        }

        showShowdownResults = true
    }

    private fun saveUserChips(amount: Long) {
        viewModelScope.launch {
            val profile = userProfile.value ?: UserProfile()
            repository.updateProfile(profile.copy(chips = amount))
        }
    }

    private fun addLog(message: String) {
        gameLog = gameLog + message
    }

    // --- COACH & ADVISOR ACTIONS (GEMINI INTEGRATION) ---

    fun askAiCoach(question: String, systemPrompt: String) {
        viewModelScope.launch {
            isAdvisorThinking = true
            advisorResponse = "هوش مصنوعی در حال تحلیل و تفکر است..."
            val response = GeminiService.generateResponse(question, systemPrompt)
            advisorResponse = response
            isAdvisorThinking = false
        }
    }

    fun getRealTimeHandAnalysis() {
        val userCards = players.getOrNull(0)?.holeCards ?: emptyList()
        if (userCards.size < 2) {
            advisorResponse = "لطفاً ابتدا دکمه شروع دست را بزنید تا کارت داشته باشید."
            return
        }

        val prompt = """
            کارت‌های دست من: ${userCards.joinToString { it.toString() }}
            کارت‌های مشترک روی میز: ${communityCards.joinToString { it.toString() }}
            پات فعلی بازی: $pot چیپ
            موقعیت فعلی بازی: $round
            
            به عنوان یک مربی پوکر تراز اول حرفه‌ای، دست من را تحلیل ریاضی و روانشناسی کن. شانس حدودی برد من را تخمین بزن و راهنمایی کن که آیا بهتر است فولد کنم، کال کنم یا ریز بدهم؟ با دلایل استراتژیک توضیح بده.
        """.trimIndent()

        askAiCoach(
            prompt,
            "شما مربی اختصاصی پوکر مربی برتر هستید که با استراتژی‌های پیشرفته ریاضی و نظریه بازی‌ها بازیکنان را راهنمایی می‌کنید. به زبان فارسی پاسخ دهید."
        )
    }

    // --- IN-APP PURCHASE SIMULATION ---

    fun purchaseItem(item: IapItem) {
        selectedItemToBuy = item
        showPaymentSheet = true
        paymentReceipt = null
        paymentProcessing = false
    }

    fun confirmPayment(cardNumber: String, cardHolder: String) {
        val item = selectedItemToBuy ?: return
        viewModelScope.launch {
            paymentProcessing = true
            delay(2500) // Simulate gateway call delay

            val receipt = Transaction(
                itemName = item.name,
                price = item.priceString,
                receiptId = "PM-" + UUID.randomUUID().toString().take(8).uppercase()
            )

            // Apply purchase
            val profile = userProfile.value ?: UserProfile()
            val updatedProfile = when {
                item.chipsReward > 0 -> profile.copy(chips = profile.chips + item.chipsReward)
                item.id == "ad_free" -> profile.copy(adFree = true)
                item.id.startsWith("vip_") -> {
                    val level = when (item.id) {
                        "vip_bronze" -> 1
                        "vip_silver" -> 2
                        "vip_gold" -> 3
                        else -> 0
                    }
                    profile.copy(vipLevel = level)
                }
                else -> profile
            }

            repository.updateProfile(updatedProfile)
            repository.addTransaction(receipt)

            // Update user player chips on the table if game is running
            players = players.map {
                if (it.id == 0) it.copy(chips = updatedProfile.chips)
                else it
            }

            paymentReceipt = receipt
            paymentProcessing = false
        }
    }

    // --- REWARDED ADS SIMULATION ---

    fun triggerRewardedVideo() {
        val profile = userProfile.value ?: UserProfile()
        if (profile.adFree) {
            // Instantly reward ad-free users
            viewModelScope.launch {
                rewardedVideoActive = true
                rewardedTimerSeconds = 0
                delay(500)
                grantAdReward()
            }
            return
        }

        viewModelScope.launch {
            rewardedVideoActive = true
            rewardedTimerSeconds = 5 // 5 second visual timer simulation
            lastAdRewardAmount = 5000L

            while (rewardedTimerSeconds > 0) {
                delay(1000)
                rewardedTimerSeconds--
            }

            grantAdReward()
        }
    }

    private suspend fun grantAdReward() {
        val profile = userProfile.value ?: UserProfile()
        val newBalance = profile.chips + 5000L
        repository.updateProfile(profile.copy(chips = newBalance))
        
        // Sync player visual chips
        players = players.map {
            if (it.id == 0) it.copy(chips = newBalance)
            else it
        }

        rewardedVideoActive = false
        addLog("تماشای تبلیغ کامل شد! ۵,۰۰۰ چیپ جایزه گرفتید.")
    }
}

// In-App Purchase Items Data Model
data class IapItem(
    val id: String,
    val name: String,
    val description: String,
    val priceString: String,
    val chipsReward: Long = 0L,
    val iconName: String
)

val iapItemsList = listOf(
    IapItem("chips_mini", "کیسه چیپ مبتدی", "شامل ۱۰,۰۰۰ چیپ بازی اضافه", "$0.99", 10000L, "currency_exchange"),
    IapItem("chips_pro", "صندوق چیپ حرفه‌ای", "شامل ۱۰۰,۰۰۰ چیپ بازی اضافه", "$4.99", 100000L, "database"),
    IapItem("chips_whale", "خزانه چیپ اعجوبه", "شامل ۱,۰۰۰,۰۰۰ چیپ بازی بزرگ", "$19.99", 1000000L, "workspace_premium"),
    IapItem("vip_gold", "کارت طلایی VIP", "فعالسازی سطح طلایی و هدیه ۵۰k چیپ هفتگی", "$9.99", 50000L, "workspace_premium"),
    IapItem("ad_free", "بسته حذف کامل تبلیغات", "حذف کامل تمامی بنرها و دریافت جوایز بدون تماشای ویدیو", "$2.99", 0L, "block")
)
