package com.appblocker.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Persistent store mapping blocked package names to the epoch millisecond timestamp
 * when the user enabled blocking for that app.
 */
object BlockedAppsStore {
    private const val PREFS_NAME = "app_blocker_prefs"
    private const val KEY_BLOCKED_MAP = "blocked_apps_map"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _blockedApps = MutableStateFlow<Map<String, Long>>(emptyMap())
    val blockedApps: StateFlow<Map<String, Long>> = _blockedApps.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs == null) {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                _blockedApps.value = readMap(sp)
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

    fun unblock(packageName: String) {
        val sp = prefs ?: return
        if (!_blockedApps.value.containsKey(packageName)) return
        val updated = _blockedApps.value.toMutableMap().apply {
            remove(packageName)
        }
        persist(sp, updated)
        _blockedApps.value = updated
    }

    fun toggle(packageName: String) {
        if (isBlocked(packageName)) unblock(packageName) else block(packageName)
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
}
