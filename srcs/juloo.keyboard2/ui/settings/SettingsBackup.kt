package juloo.keyboard2.ui.settings

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONObject

/**
 * Exports, imports and resets the keyboard preferences.
 *
 * Only keys owned by the settings UI and the keyboard configuration are
 * touched: internal bookkeeping (migration flags, voice input history) and
 * user data stored in other preference files are left alone.
 */
object SettingsBackup {
    private const val FILE_TAG = "unexpected-keyboard"
    private const val FORMAT_VERSION = 1

    private val settingsKeys = setOf(
        // Layouts
        "layouts",
        "number_row",
        "show_numpad",
        "numpad_layout",
        "split_layout",
        // Suggestions
        "suggestions",
        "suggestions_add_space",
        "space_bar_auto_complete",
        // Typing
        "swipe_dist",
        "circle_sensitivity",
        "slider_sensitivity",
        "physical_keyboard_behavior",
        "longpress_timeout",
        "keyrepeat_enabled",
        "longpress_interval",
        "lock_double_tap",
        // Behavior
        "autocapitalisation",
        "change_method_key_replacement",
        "vibrate_custom",
        "vibrate_duration",
        "key_sound",
        "number_entry_layout",
        // Style
        "theme",
        "label_brightness",
        "keyboard_opacity",
        "key_opacity",
        "key_activated_opacity",
        "margin_bottom_portrait",
        "margin_bottom_landscape",
        "margin_bottom_portrait_unfolded",
        "margin_bottom_landscape_unfolded",
        "keyboard_height",
        "keyboard_height_landscape",
        "keyboard_height_unfolded",
        "keyboard_height_landscape_unfolded",
        "horizontal_margin_portrait",
        "horizontal_margin_landscape",
        "horizontal_margin_portrait_unfolded",
        "horizontal_margin_landscape_unfolded",
        "one_handed_mode",
        "one_handed_width",
        "character_size",
        "key_vertical_margin",
        "key_horizontal_margin",
        "border_config",
        "custom_border_radius",
        "custom_border_line_width",
        // Clipboard
        "clipboard_history_enabled",
        "clipboard_history_duration",
        // Extra keys
        "custom_extra_keys",
    )

    private fun isSettingsKey(key: String): Boolean =
        key in settingsKeys || key.startsWith("extra_key_")

    fun export(context: Context, prefs: SharedPreferences, uri: Uri): Boolean =
        runCatching {
            val values = JSONObject()
            for ((key, value) in prefs.all) {
                if (!isSettingsKey(key)) continue
                encode(value)?.let { values.put(key, it) }
            }
            val root = JSONObject()
                .put("app", FILE_TAG)
                .put("version", FORMAT_VERSION)
                .put("values", values)
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return false
            true
        }.getOrDefault(false)

    /** Returns the number of restored preferences, or -1 when the file is not
     * a valid settings export. */
    fun import(context: Context, prefs: SharedPreferences, uri: Uri): Int {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            }
        }.getOrNull() ?: return -1
        val root = runCatching {
            JSONObject(text.trimStart { it == '﻿' || it.isWhitespace() })
        }.getOrNull() ?: return -1
        if (root.optString("app") != FILE_TAG) return -1
        if (root.optInt("version", 0) !in 1..FORMAT_VERSION) return -1
        val values = root.optJSONObject("values") ?: return -1
        val editor = prefs.edit()
        var count = 0
        for (key in values.keys()) {
            if (!isSettingsKey(key)) continue
            val item = values.optJSONObject(key) ?: continue
            if (!item.has("v")) continue
            val ok = runCatching {
                when (item.optString("t")) {
                    "b" -> editor.putBoolean(key, item.getBoolean("v"))
                    "i" -> editor.putInt(key, item.getInt("v"))
                    "f" -> editor.putFloat(key, item.getDouble("v").toFloat())
                    "s" -> editor.putString(key, item.getString("v"))
                    else -> return@runCatching false
                }
                true
            }.getOrDefault(false)
            if (ok) count++
        }
        // Rebuild the layout selection from scratch so an imported layouts list
        // cannot leave an out-of-range index behind.
        editor.remove("current_layout_portrait")
        editor.remove("current_layout_landscape")
        editor.apply()
        return count
    }

    fun reset(prefs: SharedPreferences) {
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (isSettingsKey(key)) editor.remove(key)
        }
        editor.remove("current_layout_portrait")
        editor.remove("current_layout_landscape")
        editor.apply()
    }

    private fun encode(value: Any?): JSONObject? = when (value) {
        is Boolean -> JSONObject().put("t", "b").put("v", value)
        is Int -> JSONObject().put("t", "i").put("v", value)
        is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
        is String -> JSONObject().put("t", "s").put("v", value)
        else -> null
    }
}
