package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: GameDao) {
    val allGames: Flow<List<GameRecord>> = gameDao.getAllGames()

    suspend fun insertGame(game: GameRecord) {
        gameDao.insertGame(game)
    }

    suspend fun deleteGame(id: Int) {
        gameDao.deleteGameById(id)
    }

    suspend fun clearAll() {
        gameDao.clearAll()
    }
}
