package com.appblocker.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class MonthlyStats(
    val monthKey: String,
    val accumulatedSavedMillis: Long = 0L,
    val unblockCount: Int = 0,
    val lastUnblockMillis: Long? = null
)

/**
 * Persistent store mapping blocked package names to the epoch millisecond timestamp
 * when the user enabled blocking for that app, plus lightweight monthly report stats.
 */
object BlockedAppsStore {
    private const val PREFS_NAME = "app_blocker_prefs"
    private const val KEY_BLOCKED_MAP = "blocked_apps_map"
    private const val KEY_MONTHLY_SAVED_PREFIX = "monthly_saved_ms_"
    private const val KEY_MONTHLY_UNBLOCKS_PREFIX = "monthly_unblocks_"
    private const val KEY_MONTHLY_LAST_UNBLOCK_PREFIX = "monthly_last_unblock_"
    private const val KEY_ROTATION_INDEX = "block_message_rotation_index"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _blockedApps = MutableStateFlow<Map<String, Long>>(emptyMap())
    val blockedApps: StateFlow<Map<String, Long>> = _blockedApps.asStateFlow()

    private val _monthlyStats = MutableStateFlow(MonthlyStats(monthKey = currentMonthKey()))
    val monthlyStats: StateFlow<MonthlyStats> = _monthlyStats.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs == null) {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                _blockedApps.value = readMap(sp)
                _monthlyStats.value = readMonthlyStats(sp, currentMonthKey())
            }
        }
    }

    fun isBlocked(packageName: String): Boolean = _blockedApps.value.containsKey(packageName)

    fun getBlockedSince(packageName: String): Long? = _blockedApps.value[packageName]

    fun block(packageName: String, sinceMillis: Long = System.currentTimeMillis()) {
        val sp = prefs ?: return
        val updated = _blockedApps.value.toMutableMap().apply {
            putIfAbsent(packageName, sinceMillis)
        }
        persist(sp, updated)
        _blockedApps.value = updated
    }

    fun unblock(packageName: String, nowMillis: Long = System.currentTimeMillis()) {
        val sp = prefs ?: return
        val blockedSince = _blockedApps.value[packageName] ?: return

        // Record session duration into current month and increment early-unblock count
        val monthKey = currentMonthKey(nowMillis)
        val monthStart = startOfMonthMillis(nowMillis)
        val sessionStart = blockedSince.coerceAtLeast(monthStart)
        val sessionElapsed = (nowMillis - sessionStart).coerceAtLeast(0L)

        val currentStats = readMonthlyStats(sp, monthKey)
        val updatedStats = currentStats.copy(
            accumulatedSavedMillis = currentStats.accumulatedSavedMillis + sessionElapsed,
            unblockCount = currentStats.unblockCount + 1,
            lastUnblockMillis = nowMillis
        )
        persistMonthlyStats(sp, updatedStats)
        _monthlyStats.value = updatedStats

        val updated = _blockedApps.value.toMutableMap().apply {
            remove(packageName)
        }
        persist(sp, updated)
        _blockedApps.value = updated
    }

    fun toggle(packageName: String) {
        if (isBlocked(packageName)) unblock(packageName) else block(packageName)
    }

    fun refreshMonthlyStats(nowMillis: Long = System.currentTimeMillis()) {
        val sp = prefs ?: return
        _monthlyStats.value = readMonthlyStats(sp, currentMonthKey(nowMillis))
    }

    /**
     * Returns total saved millis for the current month including currently active blocks.
     */
    fun getEffectiveSavedMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val monthStart = startOfMonthMillis(nowMillis)
        val stats = _monthlyStats.value
        val base = if (stats.monthKey == currentMonthKey(nowMillis)) {
            stats.accumulatedSavedMillis
        } else {
            0L
        }
        val activeMillis = _blockedApps.value.values.sumOf { startedAt ->
            (nowMillis - startedAt.coerceAtLeast(monthStart)).coerceAtLeast(0L)
        }
        return base + activeMillis
    }

    /**
     * Returns and advances the rotating guilt message index for the block screen so
     * repeated launches cycle through messages deterministically.
     */
    fun nextBlockMessageIndex(messageCount: Int): Int {
        if (messageCount <= 0) return 0
        val sp = prefs ?: return 0
        val current = sp.getInt(KEY_ROTATION_INDEX, 0).coerceAtLeast(0)
        val next = (current + 1) % messageCount
        sp.edit().putInt(KEY_ROTATION_INDEX, next).apply()
        return current % messageCount
    }

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun startOfMonthMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun readMap(sp: SharedPreferences): Map<String, Long> {
        val raw = sp.getString(KEY_BLOCKED_MAP, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, json.optLong(key, System.currentTimeMillis()))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun persist(sp: SharedPreferences, map: Map<String, Long>) {
        val json = JSONObject()
        map.forEach { (pkg, ts) -> json.put(pkg, ts) }
        sp.edit().putString(KEY_BLOCKED_MAP, json.toString()).apply()
    }

    private fun readMonthlyStats(sp: SharedPreferences, monthKey: String): MonthlyStats {
        val saved = sp.getLong(KEY_MONTHLY_SAVED_PREFIX + monthKey, 0L)
        val unblocks = sp.getInt(KEY_MONTHLY_UNBLOCKS_PREFIX + monthKey, 0)
        val lastRaw = sp.getLong(KEY_MONTHLY_LAST_UNBLOCK_PREFIX + monthKey, -1L)
        return MonthlyStats(
            monthKey = monthKey,
            accumulatedSavedMillis = saved,
            unblockCount = unblocks,
            lastUnblockMillis = lastRaw.takeIf { it > 0L }
        )
    }

    private fun persistMonthlyStats(sp: SharedPreferences, stats: MonthlyStats) {
        sp.edit()
            .putLong(KEY_MONTHLY_SAVED_PREFIX + stats.monthKey, stats.accumulatedSavedMillis)
            .putInt(KEY_MONTHLY_UNBLOCKS_PREFIX + stats.monthKey, stats.unblockCount)
            .putLong(
                KEY_MONTHLY_LAST_UNBLOCK_PREFIX + stats.monthKey,
                stats.lastUnblockMillis ?: -1L
            )
            .apply()
    }
}
