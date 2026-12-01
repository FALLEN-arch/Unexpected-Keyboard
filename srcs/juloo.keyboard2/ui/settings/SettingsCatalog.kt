package juloo.keyboard2.ui.settings

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import juloo.keyboard2.R

data class ListSetting(
    val key: String,
    @StringRes val title: Int,
    /** Value stored when the preference is unset. Must match [Config]. */
    val default: String,
    @ArrayRes val entries: Int,
    @ArrayRes val values: Int,
    @StringRes val summary: Int? = null,
)

data class IntSliderSetting(
    val key: String,
    @StringRes val title: Int,
    val min: Int,
    val max: Int,
    val default: Int,
    val suffix: String,
    /** Only shown on foldable devices. */
    val foldableOnly: Boolean = false,
    /** Key of the switch this setting depends on. */
    val dependsOn: String? = null,
)

data class FloatSliderSetting(
    val key: String,
    @StringRes val title: Int,
    val min: Float,
    val max: Float,
    val default: Float,
    val format: String,
    val dependsOn: String? = null,
)

/** Defaults and bounds mirror [res/xml/settings.xml] and [Config.refresh()]. */
object SettingsCatalog {
    val layout = listOf(
        ListSetting(
            key = "number_row",
            title = R.string.pref_number_row_title,
            default = "no_number_row",
            entries = R.array.pref_show_number_row_entries,
            values = R.array.pref_show_number_row_values,
        ),
        ListSetting(
            key = "show_numpad",
            title = R.string.pref_show_numpad_title,
            // The legacy XML used "1", which is not one of the entries.
            default = "never",
            entries = R.array.pref_show_numpad_entries,
            values = R.array.pref_show_numpad_values,
        ),
        ListSetting(
            key = "numpad_layout",
            title = R.string.pref_numpad_layout,
            default = "high_first",
            entries = R.array.pref_numpad_layout_entries,
            values = R.array.pref_numpad_layout_values,
        ),
        ListSetting(
            key = "split_layout",
            title = R.string.pref_split_layout,
            default = "wide",
            entries = R.array.pref_split_layout_entries,
            values = R.array.pref_split_layout_values,
        ),
    )

    val typing = listOf(
        ListSetting(
            key = "swipe_dist",
            title = R.string.pref_swipe_dist_title,
            default = "15",
            entries = R.array.pref_swipe_dist_entries,
            values = R.array.pref_swipe_dist_values,
            summary = R.string.pref_swipe_dist_summary,
        ),
        ListSetting(
            key = "circle_sensitivity",
            title = R.string.pref_circle_sensitivity_title,
            default = "2",
            entries = R.array.pref_circle_sensitivity_entries,
            values = R.array.pref_circle_sensitivity_values,
        ),
        ListSetting(
            key = "slider_sensitivity",
            title = R.string.pref_slider_sensitivity_title,
            default = "30",
            entries = R.array.pref_slider_sensitivity_entries,
            values = R.array.pref_slider_sensitivity_values,
        ),
        ListSetting(
            key = "physical_keyboard_behavior",
            title = R.string.pref_physical_keyboard_behavior,
            default = "hide",
            entries = R.array.pref_physical_keyboard_behavior_entries,
            values = R.array.pref_physical_keyboard_behavior_values,
        ),
    )

    val behavior = listOf(
        ListSetting(
            key = "change_method_key_replacement",
            title = R.string.pref_change_method_key_replacement_title,
            default = "prev",
            entries = R.array.pref_change_method_key_replacement_entries,
            values = R.array.pref_change_method_key_replacement_values,
        ),
        ListSetting(
            key = "number_entry_layout",
            title = R.string.pref_number_entry_title,
            default = "pin",
            entries = R.array.pref_number_entry_entries,
            values = R.array.pref_number_entry_values,
        ),
    )

    val style = listOf(
        ListSetting(
            key = "theme",
            title = R.string.pref_theme,
            default = "system",
            entries = R.array.pref_theme_entries,
            values = R.array.pref_theme_values,
        ),
    )

    val clipboard = listOf(
        ListSetting(
            key = "clipboard_history_duration",
            title = R.string.pref_clipboard_history_duration,
            default = "5",
            entries = R.array.pref_clipboard_duration_entries,
            values = R.array.pref_clipboard_duration_values,
        ),
    )

    val oneHanded = ListSetting(
        key = "one_handed_mode",
        title = R.string.pref_one_handed_title,
        default = "off",
        entries = R.array.pref_one_handed_entries,
        values = R.array.pref_one_handed_values,
    )

    val styleIntSliders = listOf(
        IntSliderSetting("label_brightness", R.string.pref_label_brightness, 50, 100, 100, "%"),
        IntSliderSetting("keyboard_opacity", R.string.pref_keyboard_opacity, 0, 100, 100, "%"),
        IntSliderSetting("key_opacity", R.string.pref_key_opacity, 0, 100, 100, "%"),
        IntSliderSetting(
            "key_activated_opacity", R.string.pref_key_activated_opacity, 0, 100, 100, "%",
        ),
    )

    val styleFloatSliders = listOf(
        FloatSliderSetting(
            "character_size", R.string.pref_character_size_title, 0.75f, 1.5f, 1.15f, "%.2fx",
        ),
        FloatSliderSetting(
            "key_vertical_margin", R.string.pref_key_vertical_space, 0f, 5f, 1.5f, "%.1f%%",
        ),
        FloatSliderSetting(
            "key_horizontal_margin", R.string.pref_key_horizontal_space, 0f, 5f, 2f, "%.1f%%",
        ),
    )

    val borderSliders = listOf(
        IntSliderSetting(
            "custom_border_radius", R.string.pref_corners_radius_title, 0, 100, 0, "%",
            dependsOn = "border_config",
        ),
        FloatSliderSetting(
            "custom_border_line_width", R.string.pref_border_width_title, 0f, 5f, 0f, "%.1fdp",
            dependsOn = "border_config",
        ),
    )

    val margins = listOf(
        IntSliderSetting("margin_bottom_portrait", R.string.pref_portrait, 0, 250, 7, "dp"),
        IntSliderSetting("margin_bottom_landscape", R.string.pref_landscape, 0, 120, 3, "dp"),
        IntSliderSetting(
            "margin_bottom_portrait_unfolded", R.string.pref_portrait_unfolded, 0, 250, 7, "dp",
            foldableOnly = true,
        ),
        IntSliderSetting(
            "margin_bottom_landscape_unfolded", R.string.pref_landscape_unfolded, 0, 250, 3, "dp",
            foldableOnly = true,
        ),
    )

    val keyboardHeights = listOf(
        IntSliderSetting("keyboard_height", R.string.pref_portrait, 10, 100, 35, "%"),
        IntSliderSetting("keyboard_height_landscape", R.string.pref_landscape, 20, 65, 50, "%"),
        IntSliderSetting(
            "keyboard_height_unfolded", R.string.pref_portrait_unfolded, 10, 50, 35, "%",
            foldableOnly = true,
        ),
        IntSliderSetting(
            "keyboard_height_landscape_unfolded", R.string.pref_landscape_unfolded, 20, 65, 50, "%",
            foldableOnly = true,
        ),
    )

    val horizontalMargins = listOf(
        IntSliderSetting("horizontal_margin_portrait", R.string.pref_portrait, 0, 30, 3, "dp"),
        IntSliderSetting("horizontal_margin_landscape", R.string.pref_landscape, 0, 200, 28, "dp"),
        IntSliderSetting(
            "horizontal_margin_portrait_unfolded", R.string.pref_portrait_unfolded, 0, 30, 3, "dp",
            foldableOnly = true,
        ),
        IntSliderSetting(
            "horizontal_margin_landscape_unfolded", R.string.pref_landscape_unfolded, 0, 200, 28,
            "dp", foldableOnly = true,
        ),
    )
}
