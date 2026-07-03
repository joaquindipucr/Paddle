package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
    @Query("SELECT * FROM match_results ORDER BY date DESC")
    fun getAllMatches(): Flow<List<MatchResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchResult): Long

    @Delete
    suspend fun deleteMatch(match: MatchResult)

    @Query("DELETE FROM match_results WHERE id = :id")
    suspend fun deleteMatchById(id: Long)
}
