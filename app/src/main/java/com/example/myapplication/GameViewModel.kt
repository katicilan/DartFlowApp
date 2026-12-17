package com.example.myapplication

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.lifecycle.ViewModel
import java.util.Locale
import kotlin.random.Random

data class CricketHistoryEntry(
    val player: String,
    val sector: String,
    val gainedPoints: Int,
    val addedHit: Boolean
)

data class TurnSnapshot(
    val player: String,
    val previousScore: Int,
    val addedPoints: Int,
    val previousRound: Int,
    val previousPlayerIndex: Int
)

data class DartThrow(
    val baseNumber: Int,
    val multiplier: Int
) {
    val score: Int get() = baseNumber * multiplier
}

class GameViewModel : ViewModel() {

    var showLegSummaryScreen by mutableStateOf(false)
    var lastLegWinner by mutableStateOf<String?>(null)

    var selectedInMode by mutableStateOf(InMode.STRAIGHT_IN)
    var selectedOutMode by mutableStateOf(OutMode.DOUBLE_OUT)
    var starterRule by mutableStateOf(StarterRule.ALTERNATING)
    var botDifficulty by mutableStateOf(BotDifficulty.NONE)

    var targetLegs by mutableStateOf(1)
    var targetSets by mutableStateOf(1)
    var selectedCricketVariant by mutableStateOf(CricketVariant.STANDARD)

    var cricketSectors = mutableStateListOf("20", "19", "18", "17", "16", "15", "BULL")
    var playerLegsWon = mutableStateMapOf<String, Int>()
    var playerSetsWon = mutableStateMapOf<String, Int>()
    var legWinnerMessage by mutableStateOf<String?>(null)
    var hasPlayerOpenedIn = mutableStateMapOf<String, Boolean>()
    private var legStartPlayerIndex = 0
    private var lastTurnSnapshot: TurnSnapshot? = null

    // Cricket MPR tracking
    var playerCricketMarks = mutableStateMapOf<String, Int>()
    var playerCricketRounds = mutableStateMapOf<String, Int>()

    var firebasePlayers = mutableStateListOf<Player>()
    var selectedPlayers = mutableStateListOf<String>()
    var playersScores = mutableStateMapOf<String, Int>()
    var currentPlayerIndex by mutableStateOf(0)

    var currentRound by mutableStateOf(1)
    var currentTrackedMode by mutableStateOf(DartMode.MODE_501)

    var currentDarts = mutableStateListOf<DartThrow?>(null, null, null)

    var isDoubleActive by mutableStateOf(false)
    var isTripleActive by mutableStateOf(false)

    var playerTotalPoints = mutableStateMapOf<String, Int>()
    var playerTotalThrows = mutableStateMapOf<String, Int>()

    var winnerName by mutableStateOf<String?>(null)
    var isBustTriggered by mutableStateOf(false)
    private var scoreAtStartOfTurn = 501

    var cricketStatus = mutableStateMapOf<String, Map<String, Int>>()
    private var cricketHistory = mutableStateListOf<CricketHistoryEntry>()

    companion object {
        const val BOT_NAME = "AI Bot"
        private const val PREFS_NAME = "dartflow_match_backup"
    }

    fun getMaxRounds(mode: DartMode): Int {
        return when (mode) {
            DartMode.MODE_301 -> 15
            DartMode.MODE_501 -> 15
            DartMode.MODE_701 -> 20
            DartMode.MODE_1001 -> 30
            else -> 15
        }
    }

    fun startNewGame(mode: DartMode, players: List<String>) {
        currentTrackedMode = mode
        selectedPlayers.clear()
        selectedPlayers.addAll(players)

        if (mode != DartMode.CRICKET && botDifficulty != BotDifficulty.NONE && !selectedPlayers.contains(BOT_NAME)) {
            selectedPlayers.add(BOT_NAME)
        }

        playersScores.clear()
        playerTotalPoints.clear()
        playerTotalThrows.clear()
        playerLegsWon.clear()
        playerSetsWon.clear()
        hasPlayerOpenedIn.clear()
        playerCricketMarks.clear()
        playerCricketRounds.clear()
        cricketStatus.clear()
        cricketHistory.clear()
        lastTurnSnapshot = null
        winnerName = null
        legWinnerMessage = null
        showLegSummaryScreen = false
        lastLegWinner = null
        isBustTriggered = false
        currentRound = 1

        cricketSectors.clear()
        when (selectedCricketVariant) {
            CricketVariant.STANDARD, CricketVariant.NO_SCORE -> {
                cricketSectors.addAll(listOf("20", "19", "18", "17", "16", "15", "BULL"))
            }
            CricketVariant.RANDOM -> {
                val randomSixNumbers = (1..20).shuffled().take(6).map { it.toString() }
                cricketSectors.addAll(randomSixNumbers + "BULL")
            }
        }

        val startingPoints = when (mode) {
            DartMode.MODE_301 -> 301
            DartMode.MODE_701 -> 701
            DartMode.MODE_1001 -> 1001
            DartMode.CRICKET -> 0
            else -> 501
        }

        selectedPlayers.forEach { playerName ->
            playersScores[playerName] = startingPoints
            playerTotalPoints[playerName] = 0
            playerTotalThrows[playerName] = 0
            playerLegsWon[playerName] = 0
            playerSetsWon[playerName] = 0
            hasPlayerOpenedIn[playerName] = (selectedInMode == InMode.STRAIGHT_IN)
            playerCricketMarks[playerName] = 0
            playerCricketRounds[playerName] = 0
            cricketStatus[playerName] = cricketSectors.associateWith { 0 }
        }

        legStartPlayerIndex = if (starterRule == StarterRule.RANDOM && selectedPlayers.isNotEmpty()) {
            selectedPlayers.indices.random()
        } else 0
        currentPlayerIndex = legStartPlayerIndex
        scoreAtStartOfTurn = startingPoints
        resetDarts()
    }

    fun isCurrentPlayerBot(): Boolean = getCurrentPlayer() == BOT_NAME && botDifficulty != BotDifficulty.NONE

    fun playBotTurn(context: Context) {
        if (!isCurrentPlayerBot() || winnerName != null || showLegSummaryScreen) return
        val player = BOT_NAME
        val currentScore = playersScores[player] ?: 501

        // Double-In logika za bota
        if (selectedInMode == InMode.DOUBLE_IN && hasPlayerOpenedIn[player] != true) {
            if (Random.nextDouble() < 0.45) {
                hasPlayerOpenedIn[player] = true
            } else {
                currentDarts[0] = DartThrow(0, 1)
                currentDarts[1] = DartThrow(0, 1)
                currentDarts[2] = DartThrow(0, 1)
                nextPlayer(context)
                return
            }
        }

        // Ako bot može zatvoriti
        if (currentScore <= 170 && CheckoutGuide.getCheckoutHint(currentScore, selectedOutMode) != null) {
            if (Random.nextDouble() < botDifficulty.checkoutChance) {
                playersScores[player] = 0
                playerTotalPoints[player] = (playerTotalPoints[player] ?: 0) + currentScore
                playerTotalThrows[player] = (playerTotalThrows[player] ?: 0) + 1
                handleLegWon(player, context)
                saveMatchState(context)
                return
            }
        }

        val scored = Random.nextInt(botDifficulty.minTurn, botDifficulty.maxTurn + 1)
        val remaining = currentScore - scored
        if (remaining <= 1 && selectedOutMode != OutMode.SINGLE_OUT) {
            isBustTriggered = true
        } else if (remaining < 0) {
            isBustTriggered = true
        } else {
            playersScores[player] = remaining
            currentDarts[0] = DartThrow(scored, 1)
        }
        nextPlayer(context)
    }

    fun monitorFirebasePlayers() {
        FirebaseManager.listenToPlayers { players ->
            firebasePlayers.clear()
            firebasePlayers.addAll(players)
        }
    }

    fun getCurrentPlayer(): String {
        return selectedPlayers.getOrNull(currentPlayerIndex) ?: "Gost"
    }

    fun shuffleSelectedPlayers() {
        selectedPlayers.shuffle()
    }

    fun handleNumberClick(number: Int, context: Context) {
        if (winnerName != null || isBustTriggered || isCurrentPlayerBot()) return

        val freeDartIndex = currentDarts.indexOfFirst { it == null }
        if (freeDartIndex != -1) {
            val wasDoubleUsed = isDoubleActive
            val multiplier = when {
                isDoubleActive -> 2
                isTripleActive -> 3
                else -> 1
            }

            val throwResult = DartThrow(baseNumber = number, multiplier = multiplier)
            currentDarts[freeDartIndex] = throwResult

            isDoubleActive = false
            isTripleActive = false

            val player = getCurrentPlayer()
            val isOpened = hasPlayerOpenedIn[player] ?: (selectedInMode == InMode.STRAIGHT_IN)

            if (!isOpened) {
                if (wasDoubleUsed || (number == 25 && multiplier == 2)) {
                    hasPlayerOpenedIn[player] = true
                } else {
                    return
                }
            }

            val currentScore = playersScores[player] ?: 501
            val newScore = currentScore - throwResult.score

            val isValidCheckout = when (selectedOutMode) {
                OutMode.SINGLE_OUT -> true
                OutMode.DOUBLE_OUT -> wasDoubleUsed || (number == 25 && multiplier == 2)
                OutMode.MASTER_OUT -> wasDoubleUsed || multiplier == 3 || (number == 25 && multiplier >= 2)
            }

            if (newScore == 0) {
                if (isValidCheckout) {
                    playersScores[player] = 0
                    handleLegWon(player, context)
                } else {
                    playersScores[player] = scoreAtStartOfTurn
                    isBustTriggered = true
                }
            } else if (newScore < 0 || (selectedOutMode != OutMode.SINGLE_OUT && newScore < 2)) {
                playersScores[player] = scoreAtStartOfTurn
                isBustTriggered = true
            } else {
                playersScores[player] = newScore
            }
            saveMatchState(context)
        }
    }

    private fun handleLegWon(player: String, context: Context) {
        val newLegs = (playerLegsWon[player] ?: 0) + 1
        playerLegsWon[player] = newLegs

        if (newLegs >= targetLegs) {
            val newSets = (playerSetsWon[player] ?: 0) + 1
            playerSetsWon[player] = newSets
            selectedPlayers.forEach { playerLegsWon[it] = 0 }

            if (newSets >= targetSets) {
                winnerName = player
                clearMatchState(context)
                finishGameAndUploadStats(context)
                return
            }
        }

        lastLegWinner = player
        legWinnerMessage = "$player je pobijedio leg!"
        showLegSummaryScreen = true
    }

    fun undoLastDart() {
        if (winnerName != null) return

        val lastDartIndex = currentDarts.indexOfLast { it != null }
        if (lastDartIndex != -1) {
            val lastThrow = currentDarts[lastDartIndex] ?: return
            val player = getCurrentPlayer()

            val currentScore = if (isBustTriggered) scoreAtStartOfTurn else (playersScores[player] ?: 501)
            playersScores[player] = currentScore + lastThrow.score

            currentDarts[lastDartIndex] = null
            isBustTriggered = false
        }
    }

    fun undoLastTurn(context: Context): Boolean {
        val snap = lastTurnSnapshot ?: return false
        if (winnerName != null) return false

        playersScores[snap.player] = snap.previousScore
        playerTotalPoints[snap.player] = maxOf(0, (playerTotalPoints[snap.player] ?: 0) - snap.addedPoints)
        playerTotalThrows[snap.player] = maxOf(0, (playerTotalThrows[snap.player] ?: 0) - 1)
        currentRound = snap.previousRound
        currentPlayerIndex = snap.previousPlayerIndex
        scoreAtStartOfTurn = snap.previousScore
        resetDarts()
        isBustTriggered = false
        lastTurnSnapshot = null
        saveMatchState(context)
        return true
    }

    fun handleBackAction(): Boolean {
        if (winnerName != null) return false

        if (currentTrackedMode == DartMode.CRICKET) {
            if (cricketHistory.isNotEmpty()) {
                val lastAction = cricketHistory.removeAt(cricketHistory.size - 1)
                val currentHitsMap = cricketStatus[lastAction.player]?.toMutableMap() ?: return true

                if (lastAction.addedHit) {
                    val currentHits = currentHitsMap[lastAction.sector] ?: 0
                    if (currentHits > 0) {
                        currentHitsMap[lastAction.sector] = currentHits - 1
                        cricketStatus[lastAction.player] = currentHitsMap
                    }
                    playerCricketMarks[lastAction.player] = maxOf(0, (playerCricketMarks[lastAction.player] ?: 0) - 1)
                }

                if (lastAction.gainedPoints > 0) {
                    val currentPoints = playersScores[lastAction.player] ?: 0
                    playersScores[lastAction.player] = maxOf(0, currentPoints - lastAction.gainedPoints)
                }
                return true
            }
            return false
        }

        val lastDartIndex = currentDarts.indexOfLast { it != null }
        if (lastDartIndex != -1) {
            undoLastDart()
            return true
        }
        return false
    }

    fun nextPlayer(context: Context) {
        val player = getCurrentPlayer()
        if (winnerName != null) return

        val turnTotal = currentDarts.filterNotNull().sumOf { it.score }
        val addedPoints = if (!isBustTriggered) turnTotal else 0

        lastTurnSnapshot = TurnSnapshot(
            player = player,
            previousScore = scoreAtStartOfTurn,
            addedPoints = addedPoints,
            previousRound = currentRound,
            previousPlayerIndex = currentPlayerIndex
        )

        if (!isBustTriggered) {
            playerTotalPoints[player] = (playerTotalPoints[player] ?: 0) + turnTotal
        }
        playerTotalThrows[player] = (playerTotalThrows[player] ?: 0) + 1

        resetDarts()
        isBustTriggered = false

        if (selectedPlayers.isNotEmpty()) {
            if (currentPlayerIndex == selectedPlayers.size - 1) {
                val maxRounds = getMaxRounds(currentTrackedMode)
                if (currentRound >= maxRounds) {
                    val bestPlayer = selectedPlayers.minByOrNull { playersScores[it] ?: 501 }
                    winnerName = bestPlayer
                    clearMatchState(context)
                    finishGameAndUploadStats(context)
                    return
                } else {
                    currentRound++
                }
            }
            currentPlayerIndex = (currentPlayerIndex + 1) % selectedPlayers.size
        }
        scoreAtStartOfTurn = playersScores[getCurrentPlayer()] ?: 501
        saveMatchState(context)
    }

    fun getPlayerPPT(player: String): String {
        val totalPoints = playerTotalPoints[player] ?: 0
        val totalThrows = playerTotalThrows[player] ?: 0
        if (totalThrows == 0) return "0.0"
        return String.format(Locale.US, "%.1f", totalPoints.toDouble() / totalThrows)
    }

    fun getPlayerPPD(player: String): String {
        val totalPoints = playerTotalPoints[player] ?: 0
        val totalDarts = (playerTotalThrows[player] ?: 0) * 3
        if (totalDarts == 0) return "0.0"
        return String.format(Locale.US, "%.1f", totalPoints.toDouble() / totalDarts)
    }

    fun getPlayerMPR(player: String): String {
        val marks = playerCricketMarks[player] ?: 0
        val rounds = playerCricketRounds[player] ?: 0
        if (rounds == 0) return "0.00"
        return String.format(Locale.US, "%.2f", marks.toDouble() / rounds)
    }

    fun handleCricketSectorClick(sector: String, context: Context) {
        if (winnerName != null) return

        val activePlayer = getCurrentPlayer()
        val currentHitsMap = cricketStatus[activePlayer] ?: return
        val currentHits = currentHitsMap[sector] ?: 0
        val updatedHitsMap = currentHitsMap.toMutableMap()

        if (currentHits < 3) {
            updatedHitsMap[sector] = currentHits + 1
            cricketStatus[activePlayer] = updatedHitsMap
            playerCricketMarks[activePlayer] = (playerCricketMarks[activePlayer] ?: 0) + 1

            cricketHistory.add(CricketHistoryEntry(activePlayer, sector, gainedPoints = 0, addedHit = true))
            checkCricketWinner(context)
        } else if (selectedCricketVariant != CricketVariant.NO_SCORE) {
            val numericValue = if (sector == "BULL") 25 else (sector.toIntOrNull() ?: 0)
            val anyOpponentNotClosed = selectedPlayers.any { player ->
                player != activePlayer && (cricketStatus[player]?.get(sector) ?: 0) < 3
            }

            if (anyOpponentNotClosed && numericValue > 0) {
                val currentPoints = playersScores[activePlayer] ?: 0
                playersScores[activePlayer] = currentPoints + numericValue
                playerCricketMarks[activePlayer] = (playerCricketMarks[activePlayer] ?: 0) + 1
                cricketHistory.add(CricketHistoryEntry(activePlayer, sector, gainedPoints = numericValue, addedHit = false))
                checkCricketWinner(context)
            }
        }
    }

    private fun checkCricketWinner(context: Context) {
        val activePlayer = getCurrentPlayer()
        val currentHitsMap = cricketStatus[activePlayer] ?: return
        val allSectorsClosed = cricketSectors.all { sector -> (currentHitsMap[sector] ?: 0) >= 3 }

        if (allSectorsClosed) {
            if (selectedCricketVariant == CricketVariant.NO_SCORE) {
                winnerName = activePlayer
                finishGameAndUploadStats(context)
                return
            }

            val activePlayerPoints = playersScores[activePlayer] ?: 0
            val hasHighestPoints = selectedPlayers.all { player ->
                (playersScores[player] ?: 0) <= activePlayerPoints
            }

            if (hasHighestPoints) {
                winnerName = activePlayer
                finishGameAndUploadStats(context)
            }
        }
    }

    fun nextCricketPlayer(context: Context) {
        if (winnerName != null) return
        val activePlayer = getCurrentPlayer()
        playerCricketRounds[activePlayer] = (playerCricketRounds[activePlayer] ?: 0) + 1
        cricketHistory.clear()

        if (selectedPlayers.isNotEmpty()) {
            if (currentPlayerIndex == selectedPlayers.size - 1) {
                if (currentRound >= 15) {
                    val bestPlayer = selectedPlayers.maxWithOrNull(compareBy(
                        { player -> cricketSectors.count { sector -> (cricketStatus[player]?.get(sector) ?: 0) >= 3 } },
                        { player -> playersScores[player] ?: 0 }
                    ))
                    winnerName = bestPlayer
                    finishGameAndUploadStats(context)
                    return
                } else {
                    currentRound++
                }
            }
            currentPlayerIndex = (currentPlayerIndex + 1) % selectedPlayers.size
        }
    }

    fun getSortedStandings(): List<String> {
        return selectedPlayers.sortedWith(
            compareByDescending<String> { playerSetsWon[it] ?: 0 }
                .thenByDescending { playerLegsWon[it] ?: 0 }
                .thenBy { playersScores[it] ?: Int.MAX_VALUE }
        )
    }

    fun continueToNextLeg() {
        showLegSummaryScreen = false
        legWinnerMessage = null

        val startingPoints = when (currentTrackedMode) {
            DartMode.MODE_301 -> 301
            DartMode.MODE_701 -> 701
            DartMode.MODE_1001 -> 1001
            else -> 501
        }
        selectedPlayers.forEach {
            playersScores[it] = startingPoints
            hasPlayerOpenedIn[it] = (selectedInMode == InMode.STRAIGHT_IN)
        }
        currentRound = 1

        if (selectedPlayers.isNotEmpty()) {
            legStartPlayerIndex = when (starterRule) {
                StarterRule.ALTERNATING -> (legStartPlayerIndex + 1) % selectedPlayers.size
                StarterRule.RANDOM -> selectedPlayers.indices.random()
            }
            currentPlayerIndex = legStartPlayerIndex
        }
        scoreAtStartOfTurn = startingPoints
        resetDarts()
    }

    private fun resetDarts() {
        currentDarts[0] = null
        currentDarts[1] = null
        currentDarts[2] = null
        isDoubleActive = false
        isTripleActive = false
    }

    fun saveMatchState(context: Context) {
        if (currentTrackedMode == DartMode.CRICKET || winnerName != null || selectedPlayers.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val scoresStr = selectedPlayers.joinToString(",") { "$it:${playersScores[it] ?: 0}" }
        val legsStr = selectedPlayers.joinToString(",") { "$it:${playerLegsWon[it] ?: 0}" }
        val setsStr = selectedPlayers.joinToString(",") { "$it:${playerSetsWon[it] ?: 0}" }
        prefs.edit()
            .putBoolean("has_active_match", true)
            .putString("mode", currentTrackedMode.name)
            .putString("scores", scoresStr)
            .putString("legs", legsStr)
            .putString("sets", setsStr)
            .putInt("round", currentRound)
            .putInt("player_index", currentPlayerIndex)
            .apply()
    }

    fun clearMatchState(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun finishGameAndUploadStats(context: Context) {
        selectedPlayers.forEach { playerName ->
            if (playerName == BOT_NAME) return@forEach
            val finalPPT = getPlayerPPT(playerName).toDoubleOrNull() ?: 0.0
            val isThisPlayerWinner = (playerName == winnerName)

            FirebaseManager.updatePlayerStats(playerName, finalPPT, isThisPlayerWinner) { name, newRecord ->
                sendLocalNotification(context, playerName = name, pptValue = newRecord)
            }
        }
    }

    private fun sendLocalNotification(context: Context, playerName: String, pptValue: Double) {
        val channelId = "dart_records"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Rekordi", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle("Novi osobni rekord! 🎯")
            .setContentText("Igrač $playerName je ostvario svoj najbolji PPT: $pptValue!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
