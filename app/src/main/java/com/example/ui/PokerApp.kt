package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Transaction
import com.example.engine.*
import com.example.ui.theme.*
import com.example.viewmodel.PokerViewModel
import com.example.viewmodel.iapItemsList
import kotlinx.coroutines.delay

@Composable
fun PokerApp(viewModel: PokerViewModel) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) }

    // State for user custom strategy input
    var userCustomQuestion by remember { mutableStateOf("") }

    // Interstitial Ad active state
    var interstitialAdActive by remember { mutableStateOf(false) }

    // Standard pre-defined marketing strategy questions
    val marketingQuestions = listOf(
        "چگونه بازی خود را در مارکت‌ها سئو (ASO) کنیم تا ورودی ارگانیک پوکر بگیریم؟",
        "بهترین مدل‌های درآمدزایی درون‌برنامه‌ای (IAP) برای یک بازی پوکر چیست؟",
        "طراحی سیستم ارجاع ویروسی (Viral Referral Loops) برای جذب بازیکنان جدید بدون هزینه تبلیغات",
        "چگونه با اینفلوئنسرها و استریمرهای گیمینگ برای لانچ بازی پوکر همکاری کنیم؟",
        "راه‌کارهای نگه‌داشت کاربر (Retention) در بازی‌های کازینویی و پوکر"
    )

    // Layout forced to RTL for perfect Persian layout support!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            bottomBar = {
                Column {
                    // Simulated Banner Ad
                    if (userProfile?.adFree != true) {
                        SimulatedBannerAd()
                    }

                    // Navigation bar with elegant Material 3 style
                    NavigationBar(
                        containerColor = DarkSlateSurface,
                        tonalElevation = 8.dp
                    ) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Default.SportsEsports, contentDescription = "Game Table") },
                            label = { Text("میز بازی", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CasinoGold,
                                selectedTextColor = CasinoGold,
                                indicatorColor = DarkSlateSurfaceVariant
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Default.Psychology, contentDescription = "AI Coach") },
                            label = { Text("مربی و بازاریابی", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CasinoGold,
                                selectedTextColor = CasinoGold,
                                indicatorColor = DarkSlateSurfaceVariant
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            icon = { Icon(Icons.Default.Storefront, contentDescription = "Store") },
                            label = { Text("فروشگاه", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CasinoGold,
                                selectedTextColor = CasinoGold,
                                indicatorColor = DarkSlateSurfaceVariant
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            icon = { Icon(Icons.Default.MonetizationOn, contentDescription = "Monetization") },
                            label = { Text("کسب درآمد", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CasinoGold,
                                selectedTextColor = CasinoGold,
                                indicatorColor = DarkSlateSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkSlateBg)
                    .padding(paddingValues)
            ) {
                // Main Tab Switcher
                when (activeTab) {
                    0 -> GameTableScreen(viewModel) { activeTab = it }
                    1 -> AiCoachScreen(viewModel, marketingQuestions, userCustomQuestion) { userCustomQuestion = it }
                    2 -> StoreScreen(viewModel, transactions)
                    3 -> MonetizationScreen(viewModel) { interstitialAdActive = true }
                }

                // --- FLOATING POPUPS & SIMULATIONS ---

                // Simulated In-App Payment Sheet
                if (viewModel.showPaymentSheet) {
                    SimulatedPaymentSheet(viewModel)
                }

                // Simulated Rewarded Video Ad
                if (viewModel.rewardedVideoActive) {
                    SimulatedRewardedAd(viewModel)
                }

                // Simulated Interstitial Ad
                if (interstitialAdActive) {
                    SimulatedInterstitialAd { interstitialAdActive = false }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 1: THE LUXURY POKER GAME TABLE
// ==========================================
@Composable
fun GameTableScreen(viewModel: PokerViewModel, onTabChange: (Int) -> Unit) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    var raiseAmountSelected by remember { mutableStateOf(200L) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(16.dp)
    ) {
        // Top Header Info
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Stars,
                        contentDescription = "Chips icon",
                        tint = CasinoGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "موجودی: ${userProfile?.chips ?: 0} چیپ",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (userProfile?.vipLevel ?: 0 > 0) {
                    val vipLabel = when (userProfile?.vipLevel) {
                        1 -> "برنزی"
                        2 -> "نقره‌ای"
                        3 -> "طلایی"
                        else -> ""
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CasinoGold),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "عضو VIP $vipLabel",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Beautiful Interactive Casino Table Felt Area
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .border(5.dp, CasinoGold, RoundedCornerShape(32.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CasinoFeltDark, CasinoFeltDeep)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // AI Opponent Positions
                // AI 1 - Top Left
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                ) {
                    OpponentNode(viewModel.players.getOrNull(1))
                }

                // AI 2 - Top Center
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    OpponentNode(viewModel.players.getOrNull(2))
                }

                // AI 3 - Top Right
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    OpponentNode(viewModel.players.getOrNull(3))
                }

                // Pot Card in Center
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0x33000000)),
                        border = BorderStroke(1.dp, CasinoGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "کل پات بازی",
                                fontSize = 11.sp,
                                color = CasinoGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${viewModel.pot} چیپ",
                                fontSize = 18.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Community Cards
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (viewModel.communityCards.isEmpty()) {
                            Text(
                                text = "منتظر شروع دست...",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        } else {
                            viewModel.communityCards.forEach { card ->
                                RenderCard(card)
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                        }
                    }
                }

                // User Cards and Info at the Bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    val user = viewModel.players.getOrNull(0)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            user?.holeCards?.forEach { card ->
                                RenderCard(card)
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                        }
                        if (user != null && user.currentBet > 0) {
                            Text(
                                text = "شرط فعلی شما: ${user.currentBet} چیپ",
                                fontSize = 11.sp,
                                color = CasinoGoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Active Turn Status Messages
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (viewModel.isUserTurn) Color.Green else Color.Gray)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = viewModel.activeMessage,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Button to trigger AI Coach analysis
                    if (viewModel.round != GameRound.ENDED && viewModel.round != GameRound.SHOWDOWN) {
                        Button(
                            onClick = {
                                onTabChange(1)
                                viewModel.getRealTimeHandAnalysis()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.SupportAgent, contentDescription = "Coach", modifier = Modifier.size(16.dp), tint = Color.Black)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("راهنمای هوش مصنوعی", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Action controls for user
        item {
            if (viewModel.isUserTurn) {
                val user = viewModel.players[0]
                val toCall = viewModel.currentHighestBet - user.currentBet

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Slider or Quick buttons for raising
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("میزان افزایش شرط: $raiseAmountSelected چیپ", fontSize = 12.sp, color = Color.LightGray)
                        Row {
                            Button(
                                onClick = { raiseAmountSelected = (raiseAmountSelected + 100).coerceAtMost(user.chips - toCall) },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSlateSurfaceVariant),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("+۱۰۰", fontSize = 11.sp, color = Color.White)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Button(
                                onClick = { raiseAmountSelected = (raiseAmountSelected - 100).coerceAtLeast(100) },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSlateSurfaceVariant),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("-۱۰۰", fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // FOLD
                        Button(
                            onClick = { viewModel.executeUserAction("FOLD") },
                            colors = ButtonDefaults.buttonColors(containerColor = CardRed),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fold_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("فولد (Fold)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        // CHECK or CALL
                        val callLabel = if (toCall == 0L) "چک (Check)" else "کال (${toCall} چیپ)"
                        Button(
                            onClick = {
                                if (toCall == 0L) viewModel.executeUserAction("CHECK")
                                else viewModel.executeUserAction("CALL")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CasinoGreen),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("call_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(callLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        // RAISE
                        Button(
                            onClick = {
                                viewModel.executeUserAction("RAISE", raiseAmountSelected)
                                raiseAmountSelected = 200L // reset
                            },
                            enabled = user.chips > toCall,
                            colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("raise_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("ریز (Raise)", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 12.sp)
                        }
                    }
                }
            } else if (viewModel.round == GameRound.SHOWDOWN || viewModel.round == GameRound.ENDED) {
                // Deal button when game is over
                Button(
                    onClick = { viewModel.startNewHand() },
                    colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("deal_hand_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Refresh, contentDescription = "Play", tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "پخش دست جدید (شروع بازی)",
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Showdown results popup overlay inside layout
        if (viewModel.showShowdownResults) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131A1D)),
                    border = BorderStroke(2.dp, CasinoGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "🏆 نتیجه دست نهایی 🏆",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = CasinoGold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = viewModel.winnerAnnouncement,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Show everyone's cards
                        viewModel.players.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${p.name} (${p.chips} چیپ)",
                                    fontSize = 12.sp,
                                    color = if (p.id == 0) CasinoGoldLight else Color.LightGray,
                                    fontWeight = if (p.id == 0) FontWeight.Bold else FontWeight.Normal
                                )
                                Row {
                                    if (p.isFolded) {
                                        Text("کارت ریخت (Fold)", color = Color.Gray, fontSize = 11.sp)
                                    } else {
                                        p.holeCards.forEach { card ->
                                            RenderCard(card, sizeScale = 0.8f)
                                            Spacer(modifier = Modifier.width(2.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scrolling game events log below table
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                Text(
                    "گزارش زنده بازی",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CasinoGold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    if (viewModel.gameLog.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("در انتظار شروع رویدادها...", fontSize = 12.sp, color = Color.Gray)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            reverseLayout = true
                        ) {
                            items(viewModel.gameLog.reversed()) { log ->
                                Text(
                                    text = "• $log",
                                    fontSize = 11.sp,
                                    color = Color.LightGray,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpponentNode(player: PokerPlayer?) {
    if (player == null) return
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Avatar circle
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(android.graphics.Color.parseColor(player.avatarColorHex))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.name.take(1),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = player.name.split(" ")[0],
            fontSize = 9.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (player.isFolded) "کارت ریخت" else "${player.chips}",
            fontSize = 9.sp,
            color = if (player.isFolded) Color.Gray else CasinoGoldLight
        )
    }
}

@Composable
fun RenderCard(card: Card, sizeScale: Float = 1.0f) {
    val w = (32 * sizeScale).dp
    val h = (46 * sizeScale).dp
    val fontSize = (14 * sizeScale).sp
    val suitSize = (16 * sizeScale).sp

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .width(w)
            .height(h),
        shape = RoundedCornerShape(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = card.rank.display,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = if (card.suit.colorRed) CardRed else CardBlack,
                lineHeight = 14.sp
            )
            Text(
                text = card.suit.symbol,
                fontSize = suitSize,
                color = if (card.suit.colorRed) CardRed else CardBlack,
                lineHeight = 16.sp
            )
        }
    }
}


// ==========================================
// SCREEN 2: AI STRATEGY & MARKETING MASTERCLASS
// ==========================================
@Composable
fun AiCoachScreen(
    viewModel: PokerViewModel,
    marketingQuestions: List<String>,
    customQuestion: String,
    onCustomQuestionChange: (String) -> Unit
) {
    var modeSelected by remember { mutableStateOf(0) } // 0: Coach, 1: Marketing

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Toggle header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { modeSelected = 0 },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (modeSelected == 0) CasinoGold else DarkSlateSurface
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "مربی هوش مصنوعی بازی",
                        fontSize = 12.sp,
                        color = if (modeSelected == 0) Color.Black else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { modeSelected = 1 },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (modeSelected == 1) CasinoGold else DarkSlateSurface
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "استراتژی بازاریابی پوکر",
                        fontSize = 12.sp,
                        color = if (modeSelected == 1) Color.Black else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (modeSelected == 0) {
            // Coach Mode
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SupportAgent, contentDescription = "Coach logo", tint = CasinoGold, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("آنالیزور هوشمند مربی برتر", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "با استفاده از مدل قدرتمند Gemini-3.1-Pro تفکر سطح بالا (HIGH Thinking)، دست شما، کارت‌های روی میز و احتمالات برد ریاضی بلافاصله پردازش و تحلیل حرفه‌ای می‌شود.",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { viewModel.getRealTimeHandAnalysis() },
                            colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("تحلیل فوری دست فعلی من", fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
            }
        } else {
            // Marketing Mode
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Campaign, contentDescription = "Marketing logo", tint = CasinoGold, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("کارگاه رشد و بازاریابی بازی پوکر", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "برای انتشار و سودآوری بازی خود چه برنامه‌ای دارید؟ یکی از سوالات تخصصی زیر را انتخاب کنید تا استراتژی بازاریابی، سئو و روش درآمدزایی بهینه‌سازی شده برای مارکت‌های جهانی و ایرانی توسط هوش مصنوعی با استدلال عمیق استخراج شود:",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Predefined questions list
                        marketingQuestions.forEach { q ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = DarkSlateSurfaceVariant),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        viewModel.askAiCoach(
                                            question = "در مورد پروژه بازی پوکر ما، تحلیل کن: $q",
                                            systemPrompt = "شما یک مشاور ارشد مارکتینگ و رشد محصولات گیمینگ (کازینو و پوکر موبایل) هستید. پاسخ بسیار دقیق، ساختاریافته، قدم به قدم و کاملا به زبان فارسی ارائه دهید."
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.HelpOutline, contentDescription = "Help Icon", tint = CasinoGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(q, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            // Custom user question input
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("طرح سوال سفارشی بازاریابی شما:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CasinoGold)
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = customQuestion,
                            onValueChange = onCustomQuestionChange,
                            placeholder = { Text("مثال: چگونه با نرخ ریزش کاربران مقابله کنیم؟", fontSize = 12.sp, color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CasinoGold,
                                unfocusedBorderColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                if (customQuestion.isNotBlank()) {
                                    viewModel.askAiCoach(customQuestion, "شما مشاور بازاریابی محصولات کازینویی هستید. پاسخ دقیق به فارسی دهید.")
                                }
                            },
                            enabled = customQuestion.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("بپرسید", fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        // Response Render Card
        item {
            if (viewModel.isAdvisorThinking || viewModel.advisorResponse.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                    border = BorderStroke(1.dp, CasinoGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TipsAndUpdates, contentDescription = "Advisor response icon", tint = CasinoGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("پاسخ و تحلیل مشاور هوشمند", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            if (viewModel.isAdvisorThinking) {
                                CircularProgressIndicator(
                                    color = CasinoGold,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = Color.Gray.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = viewModel.advisorResponse,
                            fontSize = 12.sp,
                            color = Color.White,
                            lineHeight = 20.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// SCREEN 3: STORE & IN-APP PURCHASE SIMULATION
// ==========================================
@Composable
fun StoreScreen(viewModel: PokerViewModel, transactionsList: List<Transaction>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Shop banner header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                border = BorderStroke(1.dp, CasinoGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = "VIP store", tint = CasinoGold, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("کلوپ VIP و فروشگاه چیپ", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("خرید بسته‌های ویژه با فاکتورهای پرداخت کاملا شبیه‌سازی‌شده درون‌برنامه‌ای", fontSize = 11.sp, color = Color.LightGray, textAlign = TextAlign.Center)
                }
            }
        }

        // Shop items grids inside lazy column
        items(iapItemsList) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CasinoGold.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val vectorIcon = when (item.iconName) {
                                "currency_exchange" -> Icons.Default.CurrencyExchange
                                "database" -> Icons.Default.Storage
                                "workspace_premium" -> Icons.Default.WorkspacePremium
                                "block" -> Icons.Default.Block
                                else -> Icons.Default.AddCard
                            }
                            Icon(vectorIcon, contentDescription = "Item icon", tint = CasinoGold, modifier = Modifier.size(22.dp))
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(item.description, fontSize = 10.sp, color = Color.LightGray)
                        }
                    }

                    Button(
                        onClick = { viewModel.purchaseItem(item) },
                        colors = ButtonDefaults.buttonColors(containerColor = CasinoGreen),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("buy_${item.id}")
                    ) {
                        Text(item.priceString, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Purchases Log
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                Text(
                    "سابقه خریدهای شما (Room DB)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CasinoGold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (transactionsList.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("هنوز خریدی ثبت نکرده‌اید.", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            transactionsList.forEach { tx ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(tx.itemName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text("شناسه فاکتور: ${tx.receiptId}", fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Text(tx.price, fontSize = 12.sp, color = CasinoGoldLight, fontWeight = FontWeight.Bold)
                                }
                                Divider(color = Color.Gray.copy(alpha = 0.1f))
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// SCREEN 4: MONETIZATION & ADS CENTER
// ==========================================
@Composable
fun MonetizationScreen(viewModel: PokerViewModel, triggerInterstitial: () -> Unit) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Explanatory Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                border = BorderStroke(1.dp, CasinoGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Campaign, contentDescription = "Ad banner icon", tint = CasinoGold, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("پیاده‌سازی راه‌کارهای کسب درآمد از تبلیغات", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "این بخش برای شما به عنوان سازنده، کدهای شبیه‌ساز روش‌های مختلف درآمدزایی تبلیغاتی را فراهم کرده است. تماشای تبلیغات ویدیویی جایزه‌دار (Rewarded Ad) مستقیماً بالانس چیپ کاربران را افزایش می‌دهد:",
                        fontSize = 11.sp,
                        color = Color.LightGray,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Action Ad Boxes
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ویدیو تبلیغاتی جایزه‌دار (Rewarded Ad)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("کاربران با دیدن یک ویدیوی کوتاه ۵ ثانیه‌ای، ۵,۰۰۰ چیپ رایگان هدیه می‌گیرند.", fontSize = 10.sp, color = Color.LightGray, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))

                    Button(
                        onClick = { viewModel.triggerRewardedVideo() },
                        colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.OndemandVideo, contentDescription = "Video Ad Icon", tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تماشای ویدیو جایزه‌دار (+۵,۰۰۰ چیپ)", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("تبلیغ بین‌صفحه‌ای (Interstitial Ad)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("این نوع تبلیغات تمام‌صفحه معمولاً بین اتمام هر دست بازی و شروع دست بعدی برای کاربران نسخه رایگان به نمایش گذاشته می‌شود.", fontSize = 10.sp, color = Color.LightGray, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))

                    Button(
                        onClick = { triggerInterstitial() },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSlateSurfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Slideshow, contentDescription = "Interstitial icon", tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("نمایش دمو تبلیغ تمام‌صفحه", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSlateSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("بنر تبلیغاتی پایینی (Banner Ad)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            text = if (userProfile?.adFree == true) "غیرفعال (عضو بدون تبلیغات)" else "درحال نمایش در پایین صفحه",
                            fontSize = 10.sp,
                            color = if (userProfile?.adFree == true) CardRed else CasinoGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Icon(
                        if (userProfile?.adFree == true) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Banner status icon",
                        tint = if (userProfile?.adFree == true) CardRed else CasinoGold
                    )
                }
            }
        }
    }
}


// ==========================================
// DETAILED POPUP: SIMULATED IN-APP PURCHASE BILLING GATEWAY
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulatedPaymentSheet(viewModel: PokerViewModel) {
    val item = viewModel.selectedItemToBuy ?: return
    var cardNumber by remember { mutableStateOf("6037-9911-2233-4455") }
    var cardHolder by remember { mutableStateOf("کاربر مربی برتر") }
    var cardCvv by remember { mutableStateOf("123") }

    Dialog(onDismissRequest = { if (!viewModel.paymentProcessing) viewModel.showPaymentSheet = false }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A1D)),
            border = BorderStroke(2.dp, CasinoGold),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "💳 درگاه پرداخت شبیه‌سازی‌شده",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = CasinoGold
                )
                Text("شبیه‌سازی ارتباط با خدمات بانکی پرداخت درون‌برنامه‌ای", fontSize = 11.sp, color = Color.LightGray)

                Spacer(modifier = Modifier.height(14.dp))

                if (viewModel.paymentReceipt == null) {
                    // Billing form
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CasinoFeltDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("آیتم سفارش:", fontSize = 11.sp, color = Color.LightGray)
                            Text(item.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("قیمت نهایی: ${item.priceString}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = CasinoGoldLight)
                        }
                    }

                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it },
                        label = { Text("شماره کارت بانکی شبیه‌ساز", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            focusedBorderColor = CasinoGold,
                            unfocusedBorderColor = Color.Gray
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cardCvv,
                            onValueChange = { cardCvv = it },
                            label = { Text("CVV2", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                focusedBorderColor = CasinoGold,
                                unfocusedBorderColor = Color.Gray
                            )
                        )
                        OutlinedTextField(
                            value = cardHolder,
                            onValueChange = { cardHolder = it },
                            label = { Text("نام دارنده کارت", fontSize = 11.sp) },
                            modifier = Modifier.weight(2.0f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                focusedBorderColor = CasinoGold,
                                unfocusedBorderColor = Color.Gray
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (viewModel.paymentProcessing) {
                        CircularProgressIndicator(color = CasinoGold, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("در حال پردازش تراکنش و تایید فاکتور...", fontSize = 11.sp, color = Color.LightGray)
                    } else {
                        Button(
                            onClick = { viewModel.confirmPayment(cardNumber, cardHolder) },
                            colors = ButtonDefaults.buttonColors(containerColor = CasinoGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("pay_confirm_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("پرداخت و شارژ حساب (${item.priceString})", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // Success Receipt view
                    val receipt = viewModel.paymentReceipt!!
                    Icon(Icons.Default.CheckCircle, contentDescription = "Success icon", tint = CasinoGreen, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("پرداخت با موفقیت انجام شد!", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("تراکنش در پایگاه داده محلی (Room) ثبت گردید.", fontSize = 10.sp, color = Color.LightGray)

                    Spacer(modifier = Modifier.height(14.dp))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSlateSurfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("محصول خریداری‌شده:", fontSize = 11.sp, color = Color.LightGray)
                                Text(receipt.itemName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("مبلغ پرداخت شده:", fontSize = 11.sp, color = Color.LightGray)
                                Text(receipt.price, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CasinoGoldLight)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("شناسه پیگیری تراکنش:", fontSize = 11.sp, color = Color.LightGray)
                                Text(receipt.receiptId, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.showPaymentSheet = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("بستن فاکتور", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
            }
        }
    }
}


// ==========================================
// REWARDED VIDEO AD POPUP DIALOG
// ==========================================
@Composable
fun SimulatedRewardedAd(viewModel: PokerViewModel) {
    Dialog(onDismissRequest = { /* Prevent dismiss during ad play */ }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black),
            border = BorderStroke(2.dp, CasinoGold),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF212121)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            "تبلیغات حامی بازی",
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = if (viewModel.rewardedTimerSeconds > 0) "بستن پس از ${viewModel.rewardedTimerSeconds} ثانیه" else "جایزه آزاد شد!",
                        fontSize = 11.sp,
                        color = CasinoGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                // Elegant Spinning video logo
                Icon(
                    Icons.Default.OndemandVideo,
                    contentDescription = "Video playing logo",
                    tint = CasinoGold,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    "پوکر آنلاین تورتمنت برتر میلیونرها",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    "بزرگترین کازینوی مجازی کشور با هزاران میز فعال، همین حالا به جمع بازیکنان بپیوندید!",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )

                if (viewModel.rewardedTimerSeconds > 0) {
                    LinearProgressIndicator(
                        progress = { (5 - viewModel.rewardedTimerSeconds) / 5f },
                        color = CasinoGold,
                        trackColor = Color.Gray.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Button(
                        onClick = { viewModel.rewardedVideoActive = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CasinoGreen),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("بستن و دریافت ۵,۰۰۰ چیپ رایگان 💰", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ==========================================
// INTERSTITIAL FULL-SCREEN AD
// ==========================================
@Composable
fun SimulatedInterstitialAd(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF070B0E)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("تبلیغات تمام‌صفحه بین‌صفحه‌ای", fontSize = 10.sp, color = Color.Gray)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close ad", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Icon(Icons.Default.Stars, contentDescription = "Ad star logo", tint = CasinoGold, modifier = Modifier.size(48.dp))

                Spacer(modifier = Modifier.height(12.dp))

                Text("پکیج استثنایی VIP مربی پوکر", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(
                    "با فعالسازی عضویت طلایی، از مربی تمام‌وقت هوش مصنوعی بدون تبلیغات استفاده کنید و روزانه هدیه بالانس طلایی دریافت کنید!",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CasinoGold),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("متوجه شدم (رد کردن تبلیغ)", fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        }
    }
}


// ==========================================
// BOTTOM SIMULATED BANNER AD
// ==========================================
@Composable
fun SimulatedBannerAd() {
    val bannerAds = listOf(
        "تورتمنت بزرگ پوکر میلیونرها - ورودی کاملا رایگان با ۱,۰۰۰,۰۰۰ تومان جایزه نقدی!",
        "تا ۵۰۰٪ بونوس شارژ اولیه خوش‌آمدگویی در پوکر مستر طلایی!",
        "مربی شخصی پوکر من را همین امروز از کافه‌بازار دانلود کنید!"
    )
    var currentAdIndex by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(8000) // Rotate banner ads every 8s
            currentAdIndex = (currentAdIndex + 1) % bannerAds.size
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF131A1D))
            .border(BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.3f)))
            .padding(vertical = 8.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CasinoGold),
            shape = RoundedCornerShape(2.dp)
        ) {
            Text(
                "تبلیغ",
                fontSize = 9.sp,
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = bannerAds[currentAdIndex],
            fontSize = 10.sp,
            color = Color.LightGray,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            lineHeight = 12.sp
        )
    }
}
