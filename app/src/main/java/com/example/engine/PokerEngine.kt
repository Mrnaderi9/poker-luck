package com.example.engine

import kotlin.random.Random

enum class Suit(val symbol: String, val colorRed: Boolean) {
    HEARTS("♥", true),
    DIAMONDS("♦", true),
    CLUBS("♣", false),
    SPADES("♠", false)
}

enum class Rank(val value: Int, val display: String) {
    TWO(2, "2"),
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K"),
    ACE(14, "A")
}

data class Card(val rank: Rank, val suit: Suit) {
    override fun toString(): String = "${rank.display}${suit.symbol}"
}

enum class GameRound {
    PRE_FLOP, FLOP, TURN, RIVER, SHOWDOWN, ENDED
}

data class PokerPlayer(
    val id: Int,
    val name: String,
    var chips: Long,
    var holeCards: List<Card> = emptyList(),
    var currentBet: Long = 0L,
    var isFolded: Boolean = false,
    var isAllIn: Boolean = false,
    val isAi: Boolean = true,
    val personality: String = "Balanced",
    val avatarColorHex: String = "#FF9800"
)

enum class HandRank(val priority: Int, val labelFa: String, val labelEn: String) {
    HIGH_CARD(1, "کارت بالا", "High Card"),
    ONE_PAIR(2, "یک جفت", "One Pair"),
    TWO_PAIR(3, "دو جفت", "Two Pair"),
    THREE_OF_A_KIND(4, "سه تای همسان", "Three of a Kind"),
    STRAIGHT(5, "ردیف (استریت)", "Straight"),
    FLUSH(6, "رنگ (فلاش)", "Flush"),
    FULL_HOUSE(7, "فول هاس", "Full House"),
    FOUR_OF_A_KIND(8, "کاره (چهار تا)", "Four of a Kind"),
    STRAIGHT_FLUSH(9, "سیمرغ (استریت فلاش)", "Straight Flush"),
    ROYAL_FLUSH(10, "رویال فلاش", "Royal Flush")
}

data class HandResult(
    val rank: HandRank,
    val description: String,
    val tieBreakerScore: Int
)

object PokerEngine {

    fun createDeck(): MutableList<Card> {
        val deck = mutableListOf<Card>()
        for (suit in Suit.values()) {
            for (rank in Rank.values()) {
                deck.add(Card(rank, suit))
            }
        }
        return deck
    }

    fun shuffleDeck(deck: MutableList<Card>) {
        deck.shuffle()
    }

    // Evaluate the best 5-card hand from up to 7 cards (2 hole + 5 community)
    fun evaluateHand(cards: List<Card>): HandResult {
        if (cards.size < 5) {
            return HandResult(HandRank.HIGH_CARD, "نامشخص", 0)
        }

        // Generate all combinations of 5 cards from the list
        val combinations = mutableListOf<List<Card>>()
        generateCombinations(cards, 5, 0, mutableListOf(), combinations)

        var bestResult: HandResult? = null

        for (combo in combinations) {
            val result = evaluate5CardHand(combo)
            if (bestResult == null || result.rank.priority > bestResult.rank.priority ||
                (result.rank.priority == bestResult.rank.priority && result.tieBreakerScore > bestResult.tieBreakerScore)
            ) {
                bestResult = result
            }
        }

        return bestResult ?: HandResult(HandRank.HIGH_CARD, "کارت بالا", 0)
    }

    private fun generateCombinations(
        cards: List<Card>,
        len: Int,
        start: Int,
        current: MutableList<Card>,
        result: MutableList<List<Card>>
    ) {
        if (current.size == len) {
            result.add(current.toList())
            return
        }
        for (i in start until cards.size) {
            current.add(cards[i])
            generateCombinations(cards, len, i + 1, current, result)
            current.removeAt(current.size - 1)
        }
    }

    private fun evaluate5CardHand(fiveCards: List<Card>): HandResult {
        val sorted = fiveCards.sortedBy { it.rank.value }
        val isFlush = sorted.all { it.suit == sorted[0].suit }
        
        // Check for straight
        var isStraight = false
        var isAceLowStraight = false
        if (sorted[4].rank == Rank.ACE && sorted[0].rank == Rank.TWO &&
            sorted[1].rank == Rank.THREE && sorted[2].rank == Rank.FOUR && sorted[3].rank == Rank.FIVE) {
            isStraight = true
            isAceLowStraight = true
        } else {
            isStraight = true
            for (i in 0 until 4) {
                if (sorted[i + 1].rank.value != sorted[i].rank.value + 1) {
                    isStraight = false
                    break
                }
            }
        }

        // Group cards by rank
        val groups = sorted.groupBy { it.rank }.values.sortedByDescending { it.size }

        // Tie breaker score based on card ranks
        val tieBreakerScore = calculateTieBreaker(sorted, groups, isAceLowStraight)

        if (isFlush && isStraight) {
            if (sorted[4].rank == Rank.ACE && !isAceLowStraight) {
                return HandResult(HandRank.ROYAL_FLUSH, "رویال فلاش طلایی", tieBreakerScore)
            }
            return HandResult(HandRank.STRAIGHT_FLUSH, "استریت فلاش رویایی", tieBreakerScore)
        }

        if (groups[0].size == 4) {
            return HandResult(HandRank.FOUR_OF_A_KIND, "کاره از ${groups[0][0].rank.display}", tieBreakerScore)
        }

        if (groups[0].size == 3 && groups.size > 1 && groups[1].size >= 2) {
            return HandResult(HandRank.FULL_HOUSE, "فول هاس از سه تا ${groups[0][0].rank.display} و دو تا ${groups[1][0].rank.display}", tieBreakerScore)
        }

        if (isFlush) {
            return HandResult(HandRank.FLUSH, "رنگ با کارتهای ${sorted.reversed().joinToString { it.rank.display }}", tieBreakerScore)
        }

        if (isStraight) {
            val highCardDisplay = if (isAceLowStraight) "5" else sorted[4].rank.display
            return HandResult(HandRank.STRAIGHT, "استریت تا کارت $highCardDisplay", tieBreakerScore)
        }

        if (groups[0].size == 3) {
            return HandResult(HandRank.THREE_OF_A_KIND, "سه تایی از ${groups[0][0].rank.display}", tieBreakerScore)
        }

        if (groups[0].size == 2 && groups.size > 1 && groups[1].size == 2) {
            return HandResult(HandRank.TWO_PAIR, "دو جفت: ${groups[0][0].rank.display} و ${groups[1][0].rank.display}", tieBreakerScore)
        }

        if (groups[0].size == 2) {
            return HandResult(HandRank.ONE_PAIR, "یک جفت از ${groups[0][0].rank.display}", tieBreakerScore)
        }

        return HandResult(HandRank.HIGH_CARD, "کارت بالا: ${sorted[4].rank.display}", tieBreakerScore)
    }

    private fun calculateTieBreaker(sorted: List<Card>, groups: List<List<Card>>, isAceLowStraight: Boolean): Int {
        var score = 0
        // Custom base scaling so stronger cards break ties
        // Groups sorted by size first, then by rank value
        val sortedGroups = groups.sortedWith(compareByDescending<List<Card>> { it.size }.thenByDescending { it[0].rank.value })
        
        var multiplier = 1000000
        for (g in sortedGroups) {
            val v = if (isAceLowStraight && g[0].rank == Rank.ACE) 1 else g[0].rank.value
            score += v * multiplier
            multiplier /= 15
        }
        return score
    }

    // AI Opponent Strategy
    fun makeDecision(
        aiPlayer: PokerPlayer,
        currentHighestBet: Long,
        pot: Long,
        communityCards: List<Card>
    ): Pair<String, Long> {
        val totalToCall = currentHighestBet - aiPlayer.currentBet
        
        if (totalToCall <= 0) {
            // Check or Bet
            val handStrength = calculateRoughStrength(aiPlayer.holeCards, communityCards)
            return when {
                handStrength >= 6 && aiPlayer.chips > 0 -> {
                    val betAmount = (pot / 2).coerceIn(100L, aiPlayer.chips)
                    Pair("BET", betAmount)
                }
                else -> Pair("CHECK", 0L)
            }
        } else {
            // Call, Raise, or Fold
            val handStrength = calculateRoughStrength(aiPlayer.holeCards, communityCards)
            val potOdds = totalToCall.toFloat() / (pot + totalToCall)
            
            // Adjust threshold by personality
            val callThreshold = when (aiPlayer.personality) {
                "Aggressive" -> 2.5f
                "Tight" -> 4.5f
                "Bluffer" -> 1.5f
                else -> 3.5f // Balanced
            }

            return when {
                handStrength >= callThreshold * 1.8 && aiPlayer.chips > totalToCall && Random.nextFloat() > 0.4 -> {
                    // Raise
                    val raiseAmount = totalToCall + (pot / 4).coerceIn(100L, aiPlayer.chips - totalToCall)
                    Pair("RAISE", raiseAmount)
                }
                handStrength >= callThreshold || totalToCall < (aiPlayer.chips / 10) -> {
                    // Call
                    val callAmount = totalToCall.coerceAtMost(aiPlayer.chips)
                    Pair("CALL", callAmount)
                }
                else -> {
                    // Fold
                    Pair("FOLD", 0L)
                }
            }
        }
    }

    private fun calculateRoughStrength(holeCards: List<Card>, communityCards: List<Card>): Float {
        if (holeCards.size < 2) return 0f
        
        val allCards = holeCards + communityCards
        if (allCards.size < 5) {
            // Evaluated on hole cards only (Pre-flop)
            val h1 = holeCards[0]
            val h2 = holeCards[1]
            var score = (h1.rank.value + h2.rank.value).toFloat() / 3f
            if (h1.rank == h2.rank) score += 4f // Pocket Pair
            if (h1.suit == h2.suit) score += 1.5f // Suited
            if (Math.abs(h1.rank.value - h2.rank.value) == 1) score += 1f // Connected
            return score
        } else {
            // Post-flop evaluation
            val result = evaluateHand(allCards)
            return (result.rank.priority * 2.2f) + (result.tieBreakerScore / 10000000f)
        }
    }
}
