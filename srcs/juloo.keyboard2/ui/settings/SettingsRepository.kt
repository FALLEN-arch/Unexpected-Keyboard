package juloo.keyboard2.ui.settings

import android.content.Context
import android.content.SharedPreferences
import juloo.keyboard2.DirectBootAwarePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads and writes the device-protected shared preferences used by the
 * keyboard, and exposes them as a reactive snapshot so the Compose UI updates
 * when the keyboard (or the clipboard pane) changes a setting.
 */
class SettingsRepository(context: Context) {
    val prefs: SharedPreferences = DirectBootAwarePreferences.get_shared_preferences(context)

    private val _values = MutableStateFlow<Map<String, Any?>>(prefs.all)
    val values: StateFlow<Map<String, Any?>> = _values.asStateFlow()

    private val listener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _values.value = prefs.all }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun close() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun refresh() {
        _values.value = prefs.all
    }

    fun string(key: String, default: String): String = prefs.getString(key, default) ?: default

    fun boolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)

    fun int(key: String, default: Int): Int =
        try {
            prefs.getInt(key, default)
        } catch (e: ClassCastException) {
            prefs.getString(key, null)?.toIntOrNull() ?: default
        }

    fun float(key: String, default: Float): Float =
        try {
            prefs.getFloat(key, default)
        } catch (e: ClassCastException) {
            when (val v = prefs.all[key]) {
                is Int -> v.toFloat()
                is String -> v.toFloatOrNull() ?: default
                else -> default
            }
        }

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
        refresh()
    }

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        refresh()
    }

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
        refresh()
    }

    fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
        refresh()
    }
}

fun Map<String, Any?>.prefString(key: String, default: String): String =
    this[key] as? String ?: default

fun Map<String, Any?>.prefBoolean(key: String, default: Boolean): Boolean =
    this[key] as? Boolean ?: default

fun Map<String, Any?>.prefInt(key: String, default: Int): Int =
    when (val v = this[key]) {
        is Int -> v
        is String -> v.toIntOrNull() ?: default
        else -> default
    }

fun Map<String, Any?>.prefFloat(key: String, default: Float): Float =
    when (val v = this[key]) {
        is Float -> v
        is Int -> v.toFloat()
        is String -> v.toFloatOrNull() ?: default
        else -> default
    }
