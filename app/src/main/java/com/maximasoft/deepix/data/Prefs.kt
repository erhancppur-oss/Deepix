package com.maximasoft.deepix.data

import android.content.Context
import android.content.SharedPreferences

/** App-wide settings. Shared by the app and the wallpaper service (same process). */
class Prefs(context: Context) {
    val sp: SharedPreferences = context.getSharedPreferences("deepix", Context.MODE_PRIVATE)

    var activeId: String?
        get() = sp.getString("activeId", null)
        set(v) = sp.edit().putString("activeId", v).apply()

    var pro: Boolean
        get() = sp.getBoolean("pro", false)
        set(v) = sp.edit().putBoolean("pro", v).apply()

    /** Effects/filters unlocked one by one with a rewarded video. */
    var unlocked: Set<String>
        get() = sp.getStringSet("unlocked", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("unlocked", HashSet(v)).apply()

    var sensitivity: Float
        get() = sp.getFloat("sensitivity", 0.6f)
        set(v) = sp.edit().putFloat("sensitivity", v).apply()

    var invertX: Boolean
        get() = sp.getBoolean("invertX", false)
        set(v) = sp.edit().putBoolean("invertX", v).apply()

    var invertY: Boolean
        get() = sp.getBoolean("invertY", false)
        set(v) = sp.edit().putBoolean("invertY", v).apply()

    var fps60: Boolean
        get() = sp.getBoolean("fps60", false)
        set(v) = sp.edit().putBoolean("fps60", v).apply()

    var batterySaver: Boolean
        get() = sp.getBoolean("batterySaver", true)
        set(v) = sp.edit().putBoolean("batterySaver", v).apply()

    var scrollPan: Boolean
        get() = sp.getBoolean("scrollPan", true)
        set(v) = sp.edit().putBoolean("scrollPan", v).apply()

    var unlockZoom: Boolean
        get() = sp.getBoolean("unlockZoom", true)
        set(v) = sp.edit().putBoolean("unlockZoom", v).apply()

    var doubleTapNext: Boolean
        get() = sp.getBoolean("doubleTapNext", false)
        set(v) = sp.edit().putBoolean("doubleTapNext", v).apply()

    /** 0 = off, 1 = every unlock, 2 = hourly, 3 = every 6 h, 4 = daily. */
    var playlist: Int
        get() = sp.getInt("playlist", 0)
        set(v) = sp.edit().putInt("playlist", v).apply()

    var lastSwitch: Long
        get() = sp.getLong("lastSwitch", 0L)
        set(v) = sp.edit().putLong("lastSwitch", v).apply()

    var scenesVersion: Int
        get() = sp.getInt("scenesVersion", 0)
        set(v) = sp.edit().putInt("scenesVersion", v).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    var appliedCount: Int
        get() = sp.getInt("appliedCount", 0)
        set(v) = sp.edit().putInt("appliedCount", v).apply()

    /** Bumped whenever a project file changes so the wallpaper reloads it. */
    var revision: Long
        get() = sp.getLong("revision", 0L)
        set(v) = sp.edit().putLong("revision", v).apply()

    fun bump() { revision = System.currentTimeMillis() }

    fun isUnlocked(item: String): Boolean =
        pro || item in Effects.FREE || item in Filters.FREE || item in unlocked

    fun unlock(item: String) { unlocked = unlocked + item }
}
