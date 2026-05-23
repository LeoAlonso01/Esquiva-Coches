package com.example.db

import kotlinx.coroutines.flow.Flow

class ScoreRepository(private val highScoreDao: HighScoreDao) {
    val topScores: Flow<List<HighScore>> = highScoreDao.getTopScores()

    suspend fun insertScore(score: HighScore) {
        highScoreDao.insertScore(score)
    }

    suspend fun clearScores() {
        highScoreDao.clearAllScores()
    }
}
