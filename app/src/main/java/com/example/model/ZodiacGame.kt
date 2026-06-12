package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class GameState {
    SETUP,
    ROLE_REVEAL,
    GAME_ACTIVE,
    GAME_OVER
}

enum class PlayerStatus {
    ALIVE,
    DEAD_NIGHT,      // Shot during night
    DEAD_VOTED,      // Voted out during day
    DEAD_BOMB,       // Exploded by bomb
    DEAD_SNIPER_BACKFIRE // Sniper shot citizen and died
}

data class RoleInfo(
    val name: String,
    val faction: String, // "شهروند", "مافیا", "زودیاک"
    val description: String,
    val isCustomEnabled: Boolean = true
)

object ZodiacRoles {
    val CITIZENS = listOf(
        RoleInfo("دکتر رضا", "شهروند", "پزشک بازی؛ هر شب یک نفر را از شلیک یا بمب نجات می‌دهد. خودش را فقط یک بار می‌تواند نجات دهد."),
        RoleInfo("کارآگاه", "شهروند", "تحقق هویت؛ هر شب استعلام یک نفر را می‌گیرد. استعلام مافیا مثبت (به جز پدرخوانده) و زودیاک منفی/مثبت است."),
        RoleInfo("حرفه‌ای (اسنایپر)", "شهروند", "دارای ۲ تیر؛ اگر به مافیا بزند او حذف می‌شود، اگر به شهروند بزند خودش حذف می‌شود."),
        RoleInfo("تفنگدار", "شهروند", "توزیع تفنگ؛ در طول بازی تفنگ جنگی یا مشقی به بازیکنان می‌دهد که روز بعد استفاده کنند."),
        RoleInfo("محافظ", "شهروند", "مراقب ملکه و شهروندان؛ جان خود را فدای تیر دشمن یا بمب می‌کند."),
        RoleInfo("اوشن", "شهروند", "رهبر شهروندان؛ با مرگ او برخی جزئیات بازی فاش می‌شود یا قدرت هدایت دارد."),
        RoleInfo("شهروند ساده", "شهروند", "بدون نقش شب؛ به کمک فکت روز و استدلال به شهر خدمت می‌کند.")
    )

    val MAFIA = listOf(
        RoleInfo("پدرخوانده", "مافیا", "رئیس تیم مافیا؛ شلیک نهایی شب تیم مافیا را انجام می‌دهد و استعلام او برای کارآگاه همیشه منفی است."),
        RoleInfo("بمب‌گذار (آل کاپون)", "مافیا", "هر شب می‌تواند روی میز یک نفر بمب متصل کند. روز بعد قرعه شانس سیم بمب کار می‌کند."),
        RoleInfo("شعبده‌باز", "مافیا", "هر شب فردی را شعبده می‌کند تا توانایی نقش شب او در آن شب از کار بیفتد.")
    )

    val INDEPENDENT = listOf(
        RoleInfo("زودیاک", "زودیاک", "قاتل زنجیره‌ای مستقل؛ هر شب زوج یا فرد شلیک می‌کند و اگر در ۳ نفر نهایی باشد برنده کل بازی است.")
    )

    val ALL_ROLES = CITIZENS + MAFIA + INDEPENDENT
}

data class Player(
    val id: Int,
    var name: String,
    var role: RoleInfo,
    var status: PlayerStatus = PlayerStatus.ALIVE,
    var hasGun: String = "없음", // "جنگی", "مشقی", "ندارد"
    var isMutedByMagician: Boolean = false,
    var bombPlaced: Boolean = false,
    var isSavedByDoc: Boolean = false,
    var currentSpeechNotes: String = ""
)

// Converts game structures to JSON helper for database
object GameSerialization {
    fun rolesToJson(roles: Map<String, String>): String {
        val root = JSONObject()
        roles.forEach { (name, role) ->
            root.put(name, role)
        }
        return root.toString()
    }

    fun jsonToRoles(json: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            val root = JSONObject(json)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = root.getString(key)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return map
    }

    fun logToJson(logs: List<String>): String {
        val array = JSONArray()
        logs.forEach { array.put(it) }
        return array.toString()
    }

    fun jsonToLog(json: String): List<String> {
        val list = mutableListOf<String>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }
}
