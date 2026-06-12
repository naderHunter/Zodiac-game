package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val playerCount: Int,
    val winnerFaction: String,
    val playerRolesJson: String,  // JSON of Map<String, String> (Name -> Role)
    val actionsLogJson: String,   // JSON of List<String> (Timeline of events)
    val notes: String = ""
)
