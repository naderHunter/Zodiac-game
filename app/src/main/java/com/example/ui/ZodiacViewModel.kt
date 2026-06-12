package com.example.ui

import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiService
import com.example.audio.TtsManager
import com.example.data.AppDatabase
import com.example.data.GameRecord
import com.example.data.GameRepository
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ZodiacViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameRepository
    private val ttsManager: TtsManager

    init {
        val database = AppDatabase.getDatabase(application)
        repository = GameRepository(database.gameDao())
        ttsManager = TtsManager(application)
    }

    // --- UI Theme Token ---
    var currentThemeId by mutableStateOf(0) // 0: Dracula Crimson, 1: Nebula Emerald, 2: Royal Amethyst

    // --- Navigation Screen ---
    var currentScreen by mutableStateOf("splash") // splash, main, setup, reveal, game, history, stats, backup

    // --- Setup Inputs ---
    var numPlayers by mutableStateOf(10)
    var setupPlayerNames = mutableStateOf(List(12) { "بازیکن ${it + 1}" })
    var selectedRolesList = mutableStateOf<List<RoleInfo>>(emptyList())

    // --- active Game States ---
    var players = mutableStateOf<List<Player>>(emptyList())
    var currentRevealIndex by mutableStateOf(0)
    var revealLocked by mutableStateOf(true)

    // Current Round Counters
    var currentDayNumber by mutableStateOf(1)
    var isDayPhase by mutableStateOf(true) // true: Day, false: Night

    // Speech & Challenge Timers
    var timerRunning by mutableStateOf(false)
    var timerSecondsRemaining by mutableStateOf(60)
    var activeTimerType by mutableStateOf("SPEECH") // "SPEECH" (60s) or "CHALLENGE" (30s)
    var activeTimerPlayerName by mutableStateOf("")

    private var timerJob: Job? = null

    // Action Logs of current game
    var gameLogTimeline = mutableStateOf<List<String>>(emptyList())

    // Night action choices state
    var selectedMuteId by mutableStateOf(-1)     // Magician (شعبده‌باز)
    var selectedBombId by mutableStateOf(-1)     // Bomb-thrower (بمب‌گذار)
    var selectedMafiaShotId by mutableStateOf(-1) // Mafia team
    var selectedZodiacShotId by mutableStateOf(-1) // Zodiac
    var selectedDoctorSaveId by mutableStateOf(-1) // Doctor
    var selectedSniperShotId by mutableStateOf(-1) // Sniper
    var selectedGunnerRealId by mutableStateOf(-1) // Gunner real bullet
    var selectedGunnerFakeId by mutableStateOf(-1) // Gunner fake bullet
    var selectedDetectiveInquireId by mutableStateOf(-1) // Detective
    var currentInquiryResult by mutableStateOf<String?>(null)

    // Active screen popup states
    var aiAnalysisResult by mutableStateOf<String?>(null)
    var isAiAnalyzing by mutableStateOf(false)
    var announcementMessage by mutableStateOf<String?>(null)

    // Active game auto-saved on disk state
    var gameIsSaved by mutableStateOf(false)

    // --- Database state feeds ---
    private val _dbGames = MutableStateFlow<List<GameRecord>>(emptyList())
    val dbGames: StateFlow<List<GameRecord>> = _dbGames.asStateFlow()

    // History and Search Filters
    var historySearchQuery by mutableStateOf("")
    var historyFilterFaction by mutableStateOf("ALL") // ALL, CITIZENS, MAFIA, ZODIAC

    init {
        // Collect DB records
        viewModelScope.launch {
            repository.allGames.collect {
                _dbGames.value = it
            }
        }
        
        // Setup initial default roles
        configureDefaultRolesForCount(10)
    }

    fun configureDefaultRolesForCount(count: Int) {
        val list = mutableListOf<RoleInfo>()
        // 1. Mafia Team
        list.add(ZodiacRoles.MAFIA[0]) // Godfather
        if (count >= 10) list.add(ZodiacRoles.MAFIA[1]) // Bomb-thrower
        if (count >= 12) list.add(ZodiacRoles.MAFIA[2]) // Magician

        // 2. Independent
        list.add(ZodiacRoles.INDEPENDENT[0]) // Zodiac

        // 3. Citizens
        list.add(ZodiacRoles.CITIZENS[0]) // Doctor
        list.add(ZodiacRoles.CITIZENS[1]) // Detective
        if (count >= 9) list.add(ZodiacRoles.CITIZENS[2]) // Sniper
        if (count >= 10) list.add(ZodiacRoles.CITIZENS[3]) // Gunner
        if (count >= 11) list.add(ZodiacRoles.CITIZENS[4]) // Guard

        val citizensNeeded = count - list.size
        for (i in 0 until citizensNeeded) {
            list.add(ZodiacRoles.CITIZENS[6]) // Simple Citizen
        }
        selectedRolesList.value = list.take(count)
    }

    // Toggle Role setup
    fun toggleCustomRole(role: RoleInfo) {
        val current = selectedRolesList.value.toMutableList()
        val index = current.indexOfFirst { it.name == role.name }
        if (index != -1) {
            current.removeAt(index)
        } else {
            current.add(role)
        }
        selectedRolesList.value = current
    }

    // Distribute Roles randomly and launch!
    fun startGameDistribution() {
        val count = numPlayers
        val roles = selectedRolesList.value.toMutableList()
        
        // Ensure role count matches player count
        while (roles.size < count) {
            roles.add(ZodiacRoles.CITIZENS[6]) // Simple Citizen fallback
        }
        val finalRoles = roles.take(count).shuffled()
        
        val newList = mutableListOf<Player>()
        for (i in 0 until count) {
            newList.add(
                Player(
                    id = i + 1,
                    name = setupPlayerNames.value[i].trim().ifEmpty { "بازیکن ${i + 1}" },
                    role = finalRoles[i]
                )
            )
        }
        players.value = newList
        currentRevealIndex = 0
        revealLocked = true
        gameLogTimeline.value = listOf("شروع بازی جدید: نقش‌های بازیکنان به صورت خودکار توزیع شد.")
        currentDayNumber = 1
        isDayPhase = true
        gameIsSaved = false
        currentScreen = "reveal"
        
        // Auto-announce with TTS
        ttsManager.speak("بازی زودیاک با موفقیت آماده شد. لطفاً نقش‌ها را تقسیم کنید.")
    }

    // Speech timer controls
    fun startTimer(player: Player, type: String) {
        timerJob?.cancel()
        activeTimerPlayerName = player.name
        activeTimerType = type
        timerSecondsRemaining = if (type == "SPEECH") 60 else 30
        timerRunning = true
        
        timerJob = viewModelScope.launch {
            while (timerSecondsRemaining > 0 && timerRunning) {
                delay(1000)
                timerSecondsRemaining--
            }
            if (timerSecondsRemaining == 0) {
                timerRunning = false
                ttsManager.speak("زمان صحبت ${player.name} به پایان رسید.")
            }
        }
    }

    fun pauseTimer() {
        timerRunning = false
        timerJob?.cancel()
    }

    fun resumeTimer() {
        if (timerSecondsRemaining > 0) {
            timerRunning = true
            timerJob = viewModelScope.launch {
                while (timerSecondsRemaining > 0 && timerRunning) {
                    delay(1000)
                    timerSecondsRemaining--
                }
                if (timerSecondsRemaining == 0) {
                    timerRunning = false
                    ttsManager.speak("زمان صحبت پایان یافت.")
                }
            }
        }
    }

    fun resetTimer() {
        timerRunning = false
        timerJob?.cancel()
        timerSecondsRemaining = if (activeTimerType == "SPEECH") 60 else 30
    }

    // AI speech reasoning and logic analyzer
    fun requestAiSpeechAnalysis(player: Player, playerSpeechText: String) {
        if (playerSpeechText.trim().isEmpty()) {
            Toast.makeText(getApplication(), "لطفاً ابتدا یادداشت صحبت‌های بازیکن را بنویسید.", Toast.LENGTH_SHORT).show()
            return
        }
        
        isAiAnalyzing = true
        aiAnalysisResult = null
        
        viewModelScope.launch {
            val result = GeminiService.analyzeArgument(
                playerName = player.name,
                roleNotes = player.role.name + " (" + player.role.faction + ")",
                speechText = playerSpeechText
            )
            aiAnalysisResult = result
            isAiAnalyzing = false
            
            // Log this AI analysis to the timeline record
            val logMsg = "تحلیل منطقی هوش مصنوعی برای گفتار ${player.name} ثبت شد."
            val updatedLogs = gameLogTimeline.value.toMutableList()
            updatedLogs.add(logMsg)
            gameLogTimeline.value = updatedLogs
        }
    }

    // Night phase Wizard Action execution
    fun executeNightPhase() {
        val aliveCurrent = players.value
        val muteId = selectedMuteId
        val bombId = selectedBombId
        val mafiaId = selectedMafiaShotId
        val zodiacId = selectedZodiacShotId
        val docId = selectedDoctorSaveId
        val sniperId = selectedSniperShotId
        val gunnerRealId = selectedGunnerRealId
        val gunnerFakeId = selectedGunnerFakeId

        val deathsThisNight = mutableListOf<String>()
        val actionsLogsThisNight = mutableListOf<String>()

        actionsLogsThisNight.add("--- وقایع شب $currentDayNumber ---")

        // 1. Doctor status reset
        aliveCurrent.forEach {
            it.isSavedByDoc = false
            it.isMutedByMagician = false
        }

        // Apply Magician (شعبده‌باز)
        if (muteId != -1) {
            val muted = aliveCurrent.find { it.id == muteId }
            if (muted != null) {
                muted.isMutedByMagician = true
                actionsLogsThisNight.add("شعبده‌باز نوبت شب ${muted.name} را ابطال کرد.")
            }
        }

        // Apply Gunner guns
        if (gunnerRealId != -1) {
            aliveCurrent.find { it.id == gunnerRealId }?.hasGun = "جنگی"
            actionsLogsThisNight.add("تفنگدار تفنگ واقعی را به بازیکن شماره $gunnerRealId داد.")
        }
        if (gunnerFakeId != -1) {
            aliveCurrent.find { it.id == gunnerFakeId }?.hasGun = "مشقی"
            actionsLogsThisNight.add("تفنگدار تفنگ مشقی را به بازیکن شماره $gunnerFakeId داد.")
        }

        // Check if doctor saves
        if (docId != -1) {
            val saved = aliveCurrent.find { it.id == docId }
            if (saved != null) {
                saved.isSavedByDoc = true
                actionsLogsThisNight.add("دکتر رضا بازیکن ${saved.name} را نجات داد.")
            }
        }

        // Bomb Placement
        if (bombId != -1) {
            aliveCurrent.find { it.id == bombId }?.bombPlaced = true
            actionsLogsThisNight.add("بمب‌گذار یک بمب مخفی روی صندلی بازیکن شماره $bombId کار گذاشت.")
        }

        // Calculate Mafia Shot
        if (mafiaId != -1) {
            val targeted = aliveCurrent.find { it.id == mafiaId }
            if (targeted != null) {
                // If targeted was saved by doctor, no death.
                // If targeted was Zodiac, Zodiac is bulletproof at night!
                if (targeted.isSavedByDoc) {
                    actionsLogsByDocFailed(targeted.name, actionsLogsThisNight)
                } else if (targeted.role.faction == "زودیاک") {
                    actionsLogsThisNight.add("شلیک مافیا به زودیاک نافرجام ماند (زودیاک زره دارد).")
                } else {
                    targeted.status = PlayerStatus.DEAD_NIGHT
                    deathsThisNight.add("${targeted.name} (با نقش ${targeted.role.name})")
                    actionsLogsThisNight.add("شلیک نهایی مافیا به هدف نشست: ${targeted.name} شات شب شد.")
                }
            }
        }

        // Calculate Zodiac Shot
        if (zodiacId != -1) {
            val targeted = aliveCurrent.find { it.id == zodiacId }
            if (targeted != null) {
                if (targeted.isSavedByDoc) {
                    actionsLogsByDocFailed(targeted.name, actionsLogsThisNight)
                } else {
                    targeted.status = PlayerStatus.DEAD_NIGHT
                    if (!deathsThisNight.contains("${targeted.name} (با نقش ${targeted.role.name})")) {
                        deathsThisNight.add("${targeted.name} (با نقش ${targeted.role.name})")
                    }
                    actionsLogsThisNight.add("شلیک مرگبار قاتل زودیاک به هدف خورد: ${targeted.name} کشته شد.")
                }
            }
        }

        // Calculate Sniper shot
        if (sniperId != -1) {
            val targeted = aliveCurrent.find { it.id == sniperId }
            if (targeted != null) {
                if (targeted.role.faction == "شهروند") {
                    // Sniper shot citizen -> Sniper BACKFIRES and dies
                    val sniperPlayer = aliveCurrent.find { it.role.name.contains("حرفه‌ای") || it.role.name.contains("اسنایپر") }
                    if (sniperPlayer != null) {
                        sniperPlayer.status = PlayerStatus.DEAD_SNIPER_BACKFIRE
                        deathsThisNight.add("شلیک اشتباه شلیک‌کننده (شلیک به شهروند): ${sniperPlayer.name} (حرفه‌ای)")
                        actionsLogsThisNight.add("حرفه‌ای شلیک اشتباه به شهروند داشت و خود به خود حذف شد.")
                    }
                } else {
                    // Shot mafia or Zodiac -> Targeted dies
                    if (targeted.isSavedByDoc) {
                        actionsLogsByDocFailed(targeted.name, actionsLogsThisNight)
                    } else {
                        targeted.status = PlayerStatus.DEAD_NIGHT
                        if (!deathsThisNight.contains("${targeted.name} (با نقش ${targeted.role.name})")) {
                            deathsThisNight.add("${targeted.name} (با نقش ${targeted.role.name})")
                        }
                        actionsLogsThisNight.add("حرفه‌ای با موفقیت شلیک کرد: ${targeted.name} حذف شد.")
                    }
                }
            }
        }

        // Create morning report message
        val finalMorningReport = if (deathsThisNight.isEmpty()) {
            "روز جدید آغاز شد. خوشبختانه در این شب هیچ بازیکنی از بازی خارج نشد."
        } else {
            "روز جدید آغاز شد. بازیکنان خارج شده از بازی: " + deathsThisNight.joinToString("، ")
        }

        announcementMessage = finalMorningReport
        ttsManager.speak(finalMorningReport)

        // Reset night choices state
        selectedMuteId = -1
        selectedBombId = -1
        selectedMafiaShotId = -1
        selectedZodiacShotId = -1
        selectedDoctorSaveId = -1
        selectedSniperShotId = -1
        selectedGunnerRealId = -1
        selectedGunnerFakeId = -1
        selectedDetectiveInquireId = -1
        currentInquiryResult = null

        // Advance Game states
        val updatedTimeline = gameLogTimeline.value.toMutableList()
        updatedTimeline.addAll(actionsLogsThisNight)
        updatedTimeline.add("گزارش صبح: " + finalMorningReport)
        gameLogTimeline.value = updatedTimeline

        isDayPhase = true
        currentDayNumber++

        // Check if anyone exploded by bomb or was voted out
        checkGameOverCondition()
        autoSaveRecordIfNeeded()
    }

    private fun actionsLogsByDocFailed(name: String, logs: MutableList<String>) {
        logs.add("شلیک به بازیکن $name به علت نجات دکتر رضا ناموفق بود.")
    }

    // Trigger Day Vote out
    fun voteOutPlayer(player: Player) {
        player.status = PlayerStatus.DEAD_VOTED
        
        val msg = "بازیکن ${player.name} با رای اکثریت در فاز روز خارج شد. نقش واقعی او: ${player.role.name}"
        announcementMessage = msg
        ttsManager.speak(msg)

        val updatedTimeline = gameLogTimeline.value.toMutableList()
        updatedTimeline.add("رای‌گیری روز: $msg")
        gameLogTimeline.value = updatedTimeline

        checkGameOverCondition()
        autoSaveRecordIfNeeded()
    }

    // Bomb detonator
    fun detonateBomb(player: Player, defused: Boolean) {
        player.bombPlaced = false
        if (defused) {
            val msg = "رمزگشایی موفق بمب! بازیکن ${player.name} توانست بمب را خنثی کند."
            announcementMessage = msg
            ttsManager.speak(msg)
            
            val updatedTimeline = gameLogTimeline.value.toMutableList()
            updatedTimeline.add("خنثی بمب: $msg")
            gameLogTimeline.value = updatedTimeline
        } else {
            player.status = PlayerStatus.DEAD_BOMB
            val msg = "پووم! بمب منفجر شد. بازیکن ${player.name} با انفجار بمب از بازی خارج شد."
            announcementMessage = msg
            ttsManager.speak(msg)
            
            val updatedTimeline = gameLogTimeline.value.toMutableList()
            updatedTimeline.add("انفجار بمب: $msg")
            gameLogTimeline.value = updatedTimeline
            checkGameOverCondition()
        }
        autoSaveRecordIfNeeded()
    }

    // Check custom gameover conditions
    // Citizens win if no mafia remains and zodiac is dead
    // Mafia wins if they outnumber citizens and zodiac is dead
    // Zodiac wins if he stays alive inside the last 3 players, or last 2!
    fun checkGameOverCondition() {
        val active = players.value.filter { it.status == PlayerStatus.ALIVE }
        val mafiaCount = active.count { it.role.faction == "مافیا" }
        val citizensCount = active.count { it.role.faction == "شهروند" }
        val zodiacCount = active.count { it.role.faction == "زودیاک" }

        val totalAlive = active.size

        if (totalAlive <= 3 && zodiacCount > 0) {
            // Zodiac wins!
            triggerGameOver("فرقه زودیاک", "زودیاک هوشمندانه با موفقیت در ۳ نفر نهایی ماند و برنده بازی شد!")
        } else if (mafiaCount == 0 && zodiacCount == 0) {
            // Citizens win
            triggerGameOver("شهروندان", "تمامی اعضای گروه مافیا و زودیاک مستقل حذف شدند. پیروزی قاطع شهروندان معتقد!")
        } else if (mafiaCount >= (citizensCount + zodiacCount)) {
            // Mafia wins
            triggerGameOver("مافیا", "تعداد اعضای مافیا از سایر بازیکنان فراتر رفت. پیروزی کامل تیم مخوف مافیا!")
        }
    }

    fun triggerGameOver(winner: String, msg: String) {
        announcementMessage = "بازی به پایان رسید! برنده بازی: $winner. $msg"
        ttsManager.speak(announcementMessage!!)
        currentScreen = "game_over"
        
        val updatedTimeline = gameLogTimeline.value.toMutableList()
        updatedTimeline.add("--- خاتمه بازی ---")
        updatedTimeline.add("برنده نهایی: $winner")
        updatedTimeline.add(msg)
        gameLogTimeline.value = updatedTimeline

        autoSaveRecordIfNeeded()
    }

    fun autoSaveRecordIfNeeded() {
        if (currentScreen == "game_over" && !gameIsSaved) {
            saveGameToHistory()
        }
    }

    fun getInquiryResult(player: Player): String {
        val faction = player.role.faction
        val roleName = player.role.name
        
        // Godfather is negative, other mafias are positive. Zodiac is positive!
        val result = if (roleName == "پدرخوانده") {
            "منفی ⚪ (شهروند نما)"
        } else if (faction == "مافیا") {
            "مثبت ⚫ (مافیا)"
        } else if (faction == "زودیاک") {
            "مثبت ⚫ (یا مستقل زودیاک)"
        } else {
            "منفی ⚪ (شهروند)"
        }
        currentInquiryResult = "استعلام بازیکن ${player.name}: $result"
        return currentInquiryResult!!
    }

    // Save Game Record to local database auto
    fun saveGameToHistory() {
        val activePlayers = players.value
        val mapRoles = activePlayers.associate { it.name to it.role.name }
        val jsonRoles = GameSerialization.rolesToJson(mapRoles)
        val jsonTimeline = GameSerialization.logToJson(gameLogTimeline.value)

        val factionWinner = if (currentScreen == "game_over") {
            if (announcementMessage?.contains("شهروندان") == true) "شهروندان"
            else if (announcementMessage?.contains("مافیا") == true) "مافیا"
            else "زودیاک"
        } else {
            "ناقص / لغو شده"
        }

        val record = GameRecord(
            playerCount = activePlayers.size,
            winnerFaction = factionWinner,
            playerRolesJson = jsonRoles,
            actionsLogJson = jsonTimeline,
            notes = "مجموع روزها: $currentDayNumber"
        )

        viewModelScope.launch {
            repository.insertGame(record)
            gameIsSaved = true
        }
    }

    // Filtered games
    fun getFilteredGames(): List<GameRecord> {
        val query = historySearchQuery.trim()
        val faction = historyFilterFaction

        return dbGames.value.filter {
            val matchesQuery = if (query.isEmpty()) true else {
                it.winnerFaction.contains(query, ignoreCase = true) ||
                it.playerRolesJson.contains(query, ignoreCase = true) ||
                it.actionsLogJson.contains(query, ignoreCase = true)
            }
            val matchesFaction = if (faction == "ALL") true else {
                it.winnerFaction == faction
            }
            matchesQuery && matchesFaction
        }
    }

    // Weekly analytics processor
    fun getWeeklyAnalytics(): Map<String, Int> {
        val records = dbGames.value
        val stats = mutableMapOf(
            "شهروندان" to 0,
            "مافیا" to 0,
            "زودیاک" to 0
        )
        records.forEach {
            if (stats.containsKey(it.winnerFaction)) {
                stats[it.winnerFaction] = stats[it.winnerFaction]!! + 1
            }
        }
        return stats
    }

    // Backup current DB as json string
    fun exportBackup(): String {
        val records = dbGames.value
        val rootArray = JSONArray()
        records.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("timestamp", it.timestamp)
            obj.put("playerCount", it.playerCount)
            obj.put("winnerFaction", it.winnerFaction)
            obj.put("playerRolesJson", it.playerRolesJson)
            obj.put("actionsLogJson", it.actionsLogJson)
            obj.put("notes", it.notes)
            rootArray.put(obj)
        }
        return rootArray.toString()
    }

    fun restoreBackup(jsonString: String): Boolean {
        return try {
            val array = JSONArray(jsonString)
            viewModelScope.launch {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val record = GameRecord(
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        playerCount = obj.optInt("playerCount", 10),
                        winnerFaction = obj.optString("winnerFaction", "شهروندان"),
                        playerRolesJson = obj.optString("playerRolesJson", "{}"),
                        actionsLogJson = obj.optString("actionsLogJson", "[]"),
                        notes = obj.optString("notes", "")
                    )
                    repository.insertGame(record)
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun deleteGame(id: Int) {
        viewModelScope.launch {
            repository.deleteGame(id)
        }
    }

    fun formatGameDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    // Cleanup resources
    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        ttsManager.shutdown()
    }
}
