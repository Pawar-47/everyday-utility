package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "everyday_prefs")

data class UserPreferencesState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val favoriteAppletIds: Set<String> = setOf("calc_standard", "prayer_times", "expense_tracker", "qr_scanner"),
    val recentAppletIds: List<String> = emptyList(),
    val rulerScaleFactor: Float = 1.0f,
    val tasbeehCount: Int = 0,
    val tasbeehTarget: Int = 33,
    val tasbeehLifetime: Long = 0L,
    val tasbeehPhrase: String = "SubhanAllah",
    val tasbeehHaptic: Boolean = true,
    val waterGoalMl: Int = 2000,
    val waterTodayMl: Int = 0,
    val waterTodayEpochDay: Long = 0L,
    val waterHistory: Map<Long, Int> = emptyMap(),
    val prayerCityName: String = "Makkah",
    val prayerLatitude: Double = 21.4225,
    val prayerLongitude: Double = 39.8262,
    val prayerTimeZoneId: String = "Asia/Riyadh",
    val prayerMethodId: String = "UMM_AL_QURA",
    val prayerAsrHanafi: Boolean = false,
    val prayerHighLatRule: String = "ANGLE_BASED",
    val prayerFajrOffset: Int = 0,
    val prayerDhuhrOffset: Int = 0,
    val prayerAsrOffset: Int = 0,
    val prayerMaghribOffset: Int = 0,
    val prayerIshaOffset: Int = 0,
    val prayerNotificationsEnabled: Boolean = false,
    val worldClockZoneIds: List<String> = listOf(
        "America/New_York",
        "Europe/London",
        "Asia/Dubai",
        "Asia/Tokyo"
    ),
    val currencySymbol: String = "$"
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FAVORITES = stringPreferencesKey("favorite_applets")
        val RECENTS = stringPreferencesKey("recent_applets")
        val RULER_SCALE = doublePreferencesKey("ruler_scale")
        val TASBEEH_COUNT = intPreferencesKey("tasbeeh_count")
        val TASBEEH_TARGET = intPreferencesKey("tasbeeh_target")
        val TASBEEH_LIFETIME = longPreferencesKey("tasbeeh_lifetime")
        val TASBEEH_PHRASE = stringPreferencesKey("tasbeeh_phrase")
        val TASBEEH_HAPTIC = booleanPreferencesKey("tasbeeh_haptic")
        val WATER_GOAL = intPreferencesKey("water_goal_ml")
        val WATER_TODAY = intPreferencesKey("water_today_ml")
        val WATER_DAY = longPreferencesKey("water_today_epoch_day")
        val WATER_HISTORY = stringPreferencesKey("water_daily_history")
        val PRAYER_CITY = stringPreferencesKey("prayer_city")
        val PRAYER_LAT = doublePreferencesKey("prayer_lat")
        val PRAYER_LON = doublePreferencesKey("prayer_lon")
        val PRAYER_TZ = stringPreferencesKey("prayer_tz")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val PRAYER_HANAFI = booleanPreferencesKey("prayer_hanafi")
        val PRAYER_HIGH_LAT = stringPreferencesKey("prayer_high_lat")
        val PRAYER_OFF_FAJR = intPreferencesKey("prayer_off_fajr")
        val PRAYER_OFF_DHUHR = intPreferencesKey("prayer_off_dhuhr")
        val PRAYER_OFF_ASR = intPreferencesKey("prayer_off_asr")
        val PRAYER_OFF_MAGHRIB = intPreferencesKey("prayer_off_maghrib")
        val PRAYER_OFF_ISHA = intPreferencesKey("prayer_off_isha")
        val PRAYER_NOTIF = booleanPreferencesKey("prayer_notif")
        val WORLD_CLOCK_ZONES = stringPreferencesKey("world_clock_zones")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        val defaultFavs = "calc_standard,prayer_times,expense_tracker,qr_scanner"
        val favRaw = prefs[Keys.FAVORITES] ?: defaultFavs
        val favSet = favRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val recRaw = prefs[Keys.RECENTS] ?: ""
        val recList = recRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val wcRaw = prefs[Keys.WORLD_CLOCK_ZONES]
        val wcList = if (wcRaw == null) {
            listOf("America/New_York", "Europe/London", "Asia/Dubai", "Asia/Tokyo")
        } else {
            wcRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)

        UserPreferencesState(
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            favoriteAppletIds = favSet,
            recentAppletIds = recList,
            rulerScaleFactor = (prefs[Keys.RULER_SCALE] ?: 1.0).toFloat(),
            tasbeehCount = prefs[Keys.TASBEEH_COUNT] ?: 0,
            tasbeehTarget = prefs[Keys.TASBEEH_TARGET] ?: 33,
            tasbeehLifetime = prefs[Keys.TASBEEH_LIFETIME] ?: 0L,
            tasbeehPhrase = prefs[Keys.TASBEEH_PHRASE] ?: "SubhanAllah",
            tasbeehHaptic = prefs[Keys.TASBEEH_HAPTIC] ?: true,
            waterGoalMl = prefs[Keys.WATER_GOAL] ?: 2000,
            waterTodayMl = prefs[Keys.WATER_TODAY] ?: 0,
            waterTodayEpochDay = prefs[Keys.WATER_DAY] ?: 0L,
            waterHistory = decodeWaterHistory(prefs[Keys.WATER_HISTORY]),
            prayerCityName = prefs[Keys.PRAYER_CITY] ?: "Makkah",
            prayerLatitude = prefs[Keys.PRAYER_LAT] ?: 21.4225,
            prayerLongitude = prefs[Keys.PRAYER_LON] ?: 39.8262,
            prayerTimeZoneId = prefs[Keys.PRAYER_TZ] ?: "Asia/Riyadh",
            prayerMethodId = prefs[Keys.PRAYER_METHOD] ?: "UMM_AL_QURA",
            prayerAsrHanafi = prefs[Keys.PRAYER_HANAFI] ?: false,
            prayerHighLatRule = prefs[Keys.PRAYER_HIGH_LAT] ?: "ANGLE_BASED",
            prayerFajrOffset = prefs[Keys.PRAYER_OFF_FAJR] ?: 0,
            prayerDhuhrOffset = prefs[Keys.PRAYER_OFF_DHUHR] ?: 0,
            prayerAsrOffset = prefs[Keys.PRAYER_OFF_ASR] ?: 0,
            prayerMaghribOffset = prefs[Keys.PRAYER_OFF_MAGHRIB] ?: 0,
            prayerIshaOffset = prefs[Keys.PRAYER_OFF_ISHA] ?: 0,
            prayerNotificationsEnabled = prefs[Keys.PRAYER_NOTIF] ?: false,
            worldClockZoneIds = wcList,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun toggleFavorite(appletId: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITES] ?: "calc_standard,prayer_times,expense_tracker,qr_scanner")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            if (current.contains(appletId)) current.remove(appletId) else current.add(appletId)
            prefs[Keys.FAVORITES] = current.joinToString(",")
        }
    }

    suspend fun recordRecent(appletId: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.RECENTS] ?: "")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() && it != appletId }.toMutableList()
            current.add(0, appletId)
            prefs[Keys.RECENTS] = current.take(8).joinToString(",")
        }
    }

    suspend fun setRulerScaleFactor(scale: Float) {
        context.dataStore.edit { it[Keys.RULER_SCALE] = scale.toDouble() }
    }

    suspend fun updateTasbeeh(count: Int, target: Int, lifetime: Long, phrase: String, haptic: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TASBEEH_COUNT] = count
            prefs[Keys.TASBEEH_TARGET] = target
            prefs[Keys.TASBEEH_LIFETIME] = lifetime
            prefs[Keys.TASBEEH_PHRASE] = phrase
            prefs[Keys.TASBEEH_HAPTIC] = haptic
        }
    }

    suspend fun incrementTasbeeh(): Boolean {
        var hitTarget = false
        context.dataStore.edit { prefs ->
            val count = ((prefs[Keys.TASBEEH_COUNT] ?: 0) + 1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val target = prefs[Keys.TASBEEH_TARGET] ?: 33
            prefs[Keys.TASBEEH_COUNT] = count
            prefs[Keys.TASBEEH_LIFETIME] = (prefs[Keys.TASBEEH_LIFETIME] ?: 0L) + 1
            hitTarget = target > 0 && count % target == 0
        }
        return hitTarget
    }

    suspend fun addWaterIntake(deltaMl: Int, epochDay: Long) {
        context.dataStore.edit { prefs ->
            val current = if (prefs[Keys.WATER_DAY] == epochDay) prefs[Keys.WATER_TODAY] ?: 0 else 0
            val updated = (current + deltaMl).coerceIn(0, 10000)
            prefs[Keys.WATER_TODAY] = updated
            prefs[Keys.WATER_DAY] = epochDay
            val history = decodeWaterHistory(prefs[Keys.WATER_HISTORY]).toMutableMap()
            history[epochDay] = updated
            prefs[Keys.WATER_HISTORY] = encodeWaterHistory(history, newestDay = epochDay)
        }
    }

    suspend fun setWaterGoal(goalMl: Int) {
        context.dataStore.edit { it[Keys.WATER_GOAL] = goalMl.coerceIn(500, 6000) }
    }

    suspend fun updatePrayerSettings(
        cityName: String,
        lat: Double,
        lon: Double,
        tzId: String,
        methodId: String,
        hanafi: Boolean,
        highLatRule: String,
        offsets: IntArray,
        notificationsEnabled: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRAYER_CITY] = cityName
            prefs[Keys.PRAYER_LAT] = lat
            prefs[Keys.PRAYER_LON] = lon
            prefs[Keys.PRAYER_TZ] = tzId
            prefs[Keys.PRAYER_METHOD] = methodId
            prefs[Keys.PRAYER_HANAFI] = hanafi
            prefs[Keys.PRAYER_HIGH_LAT] = highLatRule
            if (offsets.size >= 5) {
                prefs[Keys.PRAYER_OFF_FAJR] = offsets[0]
                prefs[Keys.PRAYER_OFF_DHUHR] = offsets[1]
                prefs[Keys.PRAYER_OFF_ASR] = offsets[2]
                prefs[Keys.PRAYER_OFF_MAGHRIB] = offsets[3]
                prefs[Keys.PRAYER_OFF_ISHA] = offsets[4]
            }
            prefs[Keys.PRAYER_NOTIF] = notificationsEnabled
        }
    }

    suspend fun setWorldClockZones(zones: List<String>) {
        context.dataStore.edit { it[Keys.WORLD_CLOCK_ZONES] = zones.joinToString(",") }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.dataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    private fun decodeWaterHistory(raw: String?): Map<Long, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return@mapNotNull null
            val day = parts[0].trim().toLongOrNull() ?: return@mapNotNull null
            val ml = parts[1].trim().toIntOrNull() ?: return@mapNotNull null
            day to ml
        }.toMap()
    }

    /** Keeps roughly a month of daily totals so weekly reviews can compute an average. */
    private fun encodeWaterHistory(history: Map<Long, Int>, newestDay: Long): String =
        history.entries
            .filter { it.key >= newestDay - 30 && it.key <= newestDay }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }
}
