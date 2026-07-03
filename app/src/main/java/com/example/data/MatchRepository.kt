package com.example.data

import kotlinx.coroutines.flow.Flow

class MatchRepository(private val matchDao: MatchDao) {
    val allMatches: Flow<List<MatchResult>> = matchDao.getAllMatches()

    suspend fun insertMatch(match: MatchResult): Long {
        return matchDao.insertMatch(match)
    }

    suspend fun deleteMatchById(id: Long) {
        matchDao.deleteMatchById(id)
    }
}
