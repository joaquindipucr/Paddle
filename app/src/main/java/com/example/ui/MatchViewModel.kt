package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.MatchRepository
import com.example.data.MatchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Stack

data class ActiveMatchState(
    val team1Name: String = "Jugador 1 / 2",
    val team2Name: String = "Jugador 3 / 4",
    
    // Set 1 Games
    val set1Team1: Int = 0,
    val set1Team2: Int = 0,
    
    // Set 2 Games (-1 means not played yet)
    val set2Team1: Int = -1,
    val set2Team2: Int = -1,
    
    // Set 3 Games
    val set3Team1: Int = -1,
    val set3Team2: Int = -1,
    
    // Current Active Set Games
    val currentSetTeam1Games: Int = 0,
    val currentSetTeam2Games: Int = 0,
    
    // Current Active Game Points (0 = 0, 1 = 15, 2 = 30, 3 = 40, 4 = Ad)
    val currentTeam1Points: Int = 0,
    val currentTeam2Points: Int = 0,
    
    // Tie-break state
    val isTieBreak: Boolean = false,
    val tieBreakPoints1: Int = 0,
    val tieBreakPoints2: Int = 0,
    
    // Metadata
    val currentSetIndex: Int = 1, // 1, 2, or 3
    val servingTeam: Int = 1,     // 1 or 2
    val useGoldPoint: Boolean = true,
    val setsToWin: Int = 2,       // Best of 3 sets
    val isFinished: Boolean = false,
    val winnerTeam: Int = 0       // 1 or 2
) {
    fun getPointsDisplay1(): String {
        if (isTieBreak) return tieBreakPoints1.toString()
        return when (currentTeam1Points) {
            0 -> "0"
            1 -> "15"
            2 -> "30"
            3 -> "40"
            4 -> "V"
            else -> "0"
        }
    }

    fun getPointsDisplay2(): String {
        if (isTieBreak) return tieBreakPoints2.toString()
        return when (currentTeam2Points) {
            0 -> "0"
            1 -> "15"
            2 -> "30"
            3 -> "40"
            4 -> "V"
            else -> "0"
        }
    }
}

class MatchViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: MatchRepository
    
    // Saved Match Results list from Room
    val matchHistory: StateFlow<List<MatchResult>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = MatchRepository(database.matchDao())
        matchHistory = repository.allMatches.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // Active Match State
    private val _activeMatch = MutableStateFlow<ActiveMatchState?>(null)
    val activeMatch: StateFlow<ActiveMatchState?> = _activeMatch.asStateFlow()

    // Stack to keep track of previous states for UNDO
    private val undoStack = Stack<ActiveMatchState>()

    // Start a new match
    fun startNewMatch(
        team1: String,
        team2: String,
        setsToWin: Int = 2,
        useGoldPoint: Boolean = true
    ) {
        undoStack.clear()
        val t1 = if (team1.trim().isEmpty()) "Equipo A" else team1.trim()
        val t2 = if (team2.trim().isEmpty()) "Equipo B" else team2.trim()
        _activeMatch.value = ActiveMatchState(
            team1Name = t1,
            team2Name = t2,
            setsToWin = setsToWin,
            useGoldPoint = useGoldPoint
        )
    }

    // Save previous state to stack for undoing
    private fun saveStateToUndo() {
        _activeMatch.value?.let { currentState ->
            // Clone or push the state
            undoStack.push(currentState)
        }
    }

    // Perform Undo
    fun undo() {
        if (undoStack.isNotEmpty()) {
            _activeMatch.value = undoStack.pop()
        }
    }

    fun hasUndo(): Boolean {
        return undoStack.isNotEmpty()
    }

    // Swap Server
    fun toggleServer() {
        saveStateToUndo()
        _activeMatch.value = _activeMatch.value?.let { state ->
            state.copy(servingTeam = if (state.servingTeam == 1) 2 else 1)
        }
    }

    // Score point for Team 1 or Team 2
    fun scorePoint(team: Int) {
        val currentState = _activeMatch.value ?: return
        if (currentState.isFinished) return

        saveStateToUndo()

        val nextState = if (currentState.isTieBreak) {
            handleTieBreakPoint(currentState, team)
        } else {
            handleNormalPoint(currentState, team)
        }

        _activeMatch.value = nextState

        // If match just finished, auto-save to database!
        if (nextState.isFinished) {
            saveMatchToHistory(nextState)
        }
    }

    // Subtract point for Team 1 or Team 2 (Visual gesture helper, or maps to undo)
    fun subtractPoint(team: Int) {
        // Since we have a robust state-based undo stack, we can just trigger undo!
        // Swiping DOWN is traditionally "let's go back to the previous point".
        // This is much safer than writing custom reverse-transitions which can be very buggy,
        // and ensures the scoreboard always stays in a valid historical state.
        if (hasUndo()) {
            undo()
        }
    }

    private fun handleNormalPoint(state: ActiveMatchState, scoringTeam: Int): ActiveMatchState {
        var p1 = state.currentTeam1Points
        var p2 = state.currentTeam2Points
        var games1 = state.currentSetTeam1Games
        var games2 = state.currentSetTeam2Games
        var setIdx = state.currentSetIndex
        
        var set1T1 = state.set1Team1
        var set1T2 = state.set1Team2
        var set2T1 = state.set2Team1
        var set2T2 = state.set2Team2
        var set3T1 = state.set3Team1
        var set3T2 = state.set3Team2

        var gameWon = false

        if (scoringTeam == 1) {
            when {
                // Punto de oro (Gold Point) at Deuce (40-40)
                state.useGoldPoint && p1 == 3 && p2 == 3 -> {
                    gameWon = true
                }
                // Advantage Team 1 -> Win Game
                p1 == 4 -> {
                    gameWon = true
                }
                // Advantage Team 2 -> Back to Deuce
                p2 == 4 -> {
                    p2 = 3 // Goes back to 40
                }
                // At 40-40 (without gold point) -> Advantage Team 1
                !state.useGoldPoint && p1 == 3 && p2 == 3 -> {
                    p1 = 4 // Ventaja
                }
                // At 40 (and team 2 has less) -> Win Game
                p1 == 3 -> {
                    gameWon = true
                }
                // Standard progression: 0 -> 15 -> 30 -> 40
                else -> {
                    p1 += 1
                }
            }
        } else {
            when {
                // Punto de oro (Gold Point) at Deuce (40-40)
                state.useGoldPoint && p1 == 3 && p2 == 3 -> {
                    gameWon = true
                }
                // Advantage Team 2 -> Win Game
                p2 == 4 -> {
                    gameWon = true
                }
                // Advantage Team 1 -> Back to Deuce
                p1 == 4 -> {
                    p1 = 3 // Goes back to 40
                }
                // At 40-40 (without gold point) -> Advantage Team 2
                !state.useGoldPoint && p1 == 3 && p2 == 3 -> {
                    p2 = 4 // Ventaja
                }
                // At 40 (and team 1 has less) -> Win Game
                p2 == 3 -> {
                    gameWon = true
                }
                // Standard progression
                else -> {
                    p2 += 1
                }
            }
        }

        if (gameWon) {
            // Reset points
            p1 = 0
            p2 = 0
            
            // Server switches on game won
            val nextServer = if (state.servingTeam == 1) 2 else 1

            // Increment games
            if (scoringTeam == 1) {
                games1 += 1
            } else {
                games2 += 1
            }

            // Check if Set is won
            // Standard set: First to 6 with lead of 2, or 7-5. Tie break at 6-6.
            val setWonByTeam1 = (games1 >= 6 && games1 - games2 >= 2) || (games1 == 7 && games2 == 5)
            val setWonByTeam2 = (games2 >= 6 && games2 - games1 >= 2) || (games2 == 7 && games1 == 5)

            if (setWonByTeam1 || setWonByTeam2) {
                // Save completed set score
                when (setIdx) {
                    1 -> {
                        set1T1 = games1
                        set1T2 = games2
                    }
                    2 -> {
                        set2T1 = games1
                        set2T2 = games2
                    }
                    3 -> {
                        set3T1 = games1
                        set3T2 = games2
                    }
                }

                // Check if Match is won
                val setsWonT1 = (if (set1T1 > set1T2) 1 else 0) + 
                                (if (set2T1 > set2T2) 1 else 0) + 
                                (if (set3T1 > set3T2) 1 else 0)
                                
                val setsWonT2 = (if (set1T2 > set1T1) 1 else 0) + 
                                (if (set2T2 > set2T1) 1 else 0) + 
                                (if (set3T2 > set3T1) 1 else 0)

                val matchFinished = (state.setsToWin == 1 && (setsWonT1 >= 1 || setsWonT2 >= 1)) ||
                                    (state.setsToWin == 2 && (setsWonT1 >= 2 || setsWonT2 >= 2))

                if (matchFinished) {
                    val winner = if (setsWonT1 > setsWonT2) 1 else 2
                    return state.copy(
                        set1Team1 = set1T1, set1Team2 = set1T2,
                        set2Team1 = set2T1, set2Team2 = set2T2,
                        set3Team1 = set3T1, set3Team2 = set3T2,
                        currentSetTeam1Games = games1, currentSetTeam2Games = games2,
                        currentTeam1Points = 0, currentTeam2Points = 0,
                        isFinished = true,
                        winnerTeam = winner,
                        servingTeam = nextServer
                    )
                } else {
                    // Start next set
                    val nextSetIdx = setIdx + 1
                    return state.copy(
                        set1Team1 = set1T1, set1Team2 = set1T2,
                        set2Team1 = set2T1, set2Team2 = set2T2,
                        set3Team1 = set3T1, set3Team2 = set3T2,
                        currentSetTeam1Games = 0, currentSetTeam2Games = 0,
                        currentTeam1Points = 0, currentTeam2Points = 0,
                        currentSetIndex = nextSetIdx,
                        servingTeam = nextServer
                    )
                }
            } else if (games1 == 6 && games2 == 6) {
                // ENTER TIE BREAK!
                return state.copy(
                    currentSetTeam1Games = games1,
                    currentSetTeam2Games = games2,
                    currentTeam1Points = 0,
                    currentTeam2Points = 0,
                    isTieBreak = true,
                    tieBreakPoints1 = 0,
                    tieBreakPoints2 = 0,
                    servingTeam = nextServer
                )
            } else {
                // Just games progression
                return state.copy(
                    currentSetTeam1Games = games1,
                    currentSetTeam2Games = games2,
                    currentTeam1Points = p1,
                    currentTeam2Points = p2,
                    servingTeam = nextServer
                )
            }
        } else {
            // Normal points progression
            return state.copy(
                currentTeam1Points = p1,
                currentTeam2Points = p2
            )
        }
    }

    private fun handleTieBreakPoint(state: ActiveMatchState, scoringTeam: Int): ActiveMatchState {
        var tb1 = state.tieBreakPoints1
        var tb2 = state.tieBreakPoints2
        var games1 = state.currentSetTeam1Games
        var games2 = state.currentSetTeam2Games
        val setIdx = state.currentSetIndex

        var set1T1 = state.set1Team1
        var set1T2 = state.set1Team2
        var set2T1 = state.set2Team1
        var set2T2 = state.set2Team2
        var set3T1 = state.set3Team1
        var set3T2 = state.set3Team2

        // Increment tie break point
        if (scoringTeam == 1) {
            tb1 += 1
        } else {
            tb2 += 1
        }

        // In Tie-Break, server changes after the first point, and then every 2 points
        val totalPoints = tb1 + tb2
        val nextServer = if (totalPoints == 1) {
            if (state.servingTeam == 1) 2 else 1
        } else if ((totalPoints - 1) % 2 == 0) {
            if (state.servingTeam == 1) 2 else 1
        } else {
            state.servingTeam
        }

        // Tie break won: First to 7 by 2
        val tbWonByTeam1 = tb1 >= 7 && tb1 - tb2 >= 2
        val tbWonByTeam2 = tb2 >= 7 && tb2 - tb1 >= 2

        if (tbWonByTeam1 || tbWonByTeam2) {
            // Set won via tie-break!
            if (tbWonByTeam1) {
                games1 = 7
                games2 = 6
            } else {
                games1 = 6
                games2 = 7
            }

            // Save completed set score
            when (setIdx) {
                1 -> {
                    set1T1 = games1
                    set1T2 = games2
                }
                2 -> {
                    set2T1 = games1
                    set2T2 = games2
                }
                3 -> {
                    set3T1 = games1
                    set3T2 = games2
                }
            }

            // Check if Match is won
            val setsWonT1 = (if (set1T1 > set1T2) 1 else 0) + 
                            (if (set2T1 > set2T2) 1 else 0) + 
                            (if (set3T1 > set3T2) 1 else 0)
                            
            val setsWonT2 = (if (set1T2 > set1T1) 1 else 0) + 
                            (if (set2T2 > set2T1) 1 else 0) + 
                            (if (set3T2 > set3T1) 1 else 0)

            val matchFinished = (state.setsToWin == 1 && (setsWonT1 >= 1 || setsWonT2 >= 1)) ||
                                (state.setsToWin == 2 && (setsWonT1 >= 2 || setsWonT2 >= 2))

            if (matchFinished) {
                val winner = if (setsWonT1 > setsWonT2) 1 else 2
                return state.copy(
                    set1Team1 = set1T1, set1Team2 = set1T2,
                    set2Team1 = set2T1, set2Team2 = set2T2,
                    set3Team1 = set3T1, set3Team2 = set3T2,
                    currentSetTeam1Games = games1, currentSetTeam2Games = games2,
                    isTieBreak = false,
                    tieBreakPoints1 = 0,
                    tieBreakPoints2 = 0,
                    isFinished = true,
                    winnerTeam = winner,
                    servingTeam = nextServer
                )
            } else {
                // Go to next set
                val nextSetIdx = setIdx + 1
                return state.copy(
                    set1Team1 = set1T1, set1Team2 = set1T2,
                    set2Team1 = set2T1, set2Team2 = set2T2,
                    set3Team1 = set3T1, set3Team2 = set3T2,
                    currentSetTeam1Games = 0, currentSetTeam2Games = 0,
                    isTieBreak = false,
                    tieBreakPoints1 = 0,
                    tieBreakPoints2 = 0,
                    currentSetIndex = nextSetIdx,
                    servingTeam = nextServer
                )
            }
        }

        return state.copy(
            tieBreakPoints1 = tb1,
            tieBreakPoints2 = tb2,
            servingTeam = nextServer
        )
    }

    // Save match manually or automatically
    private fun saveMatchToHistory(state: ActiveMatchState) {
        viewModelScope.launch {
            val result = MatchResult(
                team1Name = state.team1Name,
                team2Name = state.team2Name,
                team1Set1 = state.set1Team1,
                team2Set1 = state.set1Team2,
                team1Set2 = state.set2Team1,
                team2Set2 = state.set2Team2,
                team1Set3 = state.set3Team1,
                team2Set3 = state.set3Team2,
                winnerTeam = state.winnerTeam,
                setsToWin = state.setsToWin,
                useGoldPoint = state.useGoldPoint
            )
            repository.insertMatch(result)
        }
    }

    // Reset or exit active match
    fun resetActiveMatch() {
        _activeMatch.value = null
        undoStack.clear()
    }

    // Delete a match result from history
    fun deleteMatchResult(id: Long) {
        viewModelScope.launch {
            repository.deleteMatchById(id)
        }
    }
}
