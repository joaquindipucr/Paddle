package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "match_results")
data class MatchResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val team1Name: String,
    val team2Name: String,
    val date: Long = System.currentTimeMillis(),
    
    // Set 1
    val team1Set1: Int = 0,
    val team2Set1: Int = 0,
    
    // Set 2
    val team1Set2: Int = -1, // -1 means set was not played
    val team2Set2: Int = -1,
    
    // Set 3
    val team1Set3: Int = -1,
    val team2Set3: Int = -1,
    
    val winnerTeam: Int = 1, // 1 or 2
    val setsToWin: Int = 2,  // Best of 3 sets
    val useGoldPoint: Boolean = true
)
