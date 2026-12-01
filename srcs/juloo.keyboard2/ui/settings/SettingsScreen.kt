package juloo.keyboard2.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import juloo.keyboard2.R
import juloo.keyboard2.ui.components.AppScaffold
import juloo.keyboard2.ui.components.FloatSliderRow
import juloo.keyboard2.ui.components.IntSliderRow
import juloo.keyboard2.ui.components.ListPreferenceRow
import juloo.keyboard2.ui.components.NavRow
import juloo.keyboard2.ui.components.SettingsCard
import juloo.keyboard2.ui.components.SettingsRow
import juloo.keyboard2.ui.components.SettingsSection
import juloo.keyboard2.ui.components.SwitchRow
import juloo.keyboard2.ui.components.formatFloat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsPage {
    ROOT,
    LAYOUTS,
    EXTRA_KEYS,
    THEME,
    MARGINS,
    KEYBOARD_HEIGHT,
    HORIZONTAL_MARGINS,
}

/** A row that lives on a nested settings page, indexed for global search. */
private data class NestedSearchEntry(
    val title: String,
    val page: SettingsPage,
    @StringRes val section: Int,
    /** Text that filters the destination page. Empty shows the whole page. */
    val rowQuery: String,
)

/**
 * Index of the rows shown on nested pages. Keeping it close to the pages
 * themselves is enough: each entry only needs to point at a row title that the
 * destination page can filter on.
 */
private fun nestedSearchIndex(
    context: Context,
    foldableDevice: Boolean,
): List<NestedSearchEntry> {
    val entries = ArrayList<NestedSearchEntry>()
    fun row(
        titleRes: Int,
        page: SettingsPage,
        sectionRes: Int,
        rowQuery: String? = null,
    ) {
        val title = context.getString(titleRes)
        entries += NestedSearchEntry(title, page, sectionRes, rowQuery ?: title)
    }

    // Layouts
    row(R.string.pref_layouts_add, SettingsPage.LAYOUTS, R.string.settings_layouts_title)
    row(R.string.pref_custom_layout_title, SettingsPage.LAYOUTS, R.string.settings_layouts_title)

    // Extra keys: the destination page has no matching rows for these titles, so
    // open the whole page instead of filtering it down to nothing.
    row(
        R.string.pref_extra_keys_custom,
        SettingsPage.EXTRA_KEYS,
        R.string.pref_extra_keys_title,
        rowQuery = "",
    )
    row(
        R.string.pref_extra_keys_internal,
        SettingsPage.EXTRA_KEYS,
        R.string.pref_extra_keys_title,
        rowQuery = "",
    )
    row(
        R.string.settings_add_custom_key,
        SettingsPage.EXTRA_KEYS,
        R.string.pref_extra_keys_title,
        rowQuery = "",
    )

    // Themes
    context.resources.getStringArray(R.array.pref_theme_entries).forEach {
        entries += NestedSearchEntry(it, SettingsPage.THEME, R.string.pref_theme, it)
    }

    // Style pages holding several sliders
    fun sliderPage(page: SettingsPage, titleRes: Int, settings: List<IntSliderSetting>) {
        settings
            .filter { !it.foldableOnly || foldableDevice }
            .forEach { row(it.title, page, titleRes) }
    }
    sliderPage(SettingsPage.MARGINS, R.string.pref_margin_bottom_title, SettingsCatalog.margins)
    sliderPage(
        SettingsPage.KEYBOARD_HEIGHT,
        R.string.pref_keyboard_height_title,
        SettingsCatalog.keyboardHeights,
    )
    sliderPage(
        SettingsPage.HORIZONTAL_MARGINS,
        R.string.pref_horizontal_margin_title,
        SettingsCatalog.horizontalMargins,
    )
    return entries
}

@Composable
fun SettingsScreen(repo: SettingsRepository, foldableDevice: Boolean) {
    var pageName by rememberSaveable { mutableStateOf(SettingsPage.ROOT.name) }
    var pageQuery by rememberSaveable { mutableStateOf("") }
    // Kept above the page switch so returning from a result restores the search.
    var rootQuery by rememberSaveable { mutableStateOf("") }
    val page = remember(pageName) {
        runCatching { SettingsPage.valueOf(pageName) }.getOrDefault(SettingsPage.ROOT)
    }
    val values by repo.values.collectAsStateWithLifecycle()

    fun navigate(target: SettingsPage, query: String = "") {
        pageQuery = query
        pageName = target.name
    }

    BackHandler(enabled = page != SettingsPage.ROOT) {
        navigate(SettingsPage.ROOT)
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != SettingsPage.ROOT
            val enter = slideInHorizontally(tween(260)) { if (forward) it / 4 else -it / 4 } +
                fadeIn(tween(200))
            val exit = slideOutHorizontally(tween(260)) { if (forward) -it / 5 else it / 5 } +
                fadeOut(tween(160))
            enter togetherWith exit
        },
        label = "settings-page",
    ) { currentPage ->
    when (currentPage) {
        SettingsPage.ROOT -> SettingsRoot(
            repo = repo,
            values = values,
            foldableDevice = foldableDevice,
            query = rootQuery,
            onQueryChange = { rootQuery = it },
            onNavigate = ::navigate,
        )
        SettingsPage.LAYOUTS -> LayoutsScreen(
            repo = repo,
            values = values,
            initialQuery = pageQuery,
            onBack = { navigate(SettingsPage.ROOT) },
        )
        SettingsPage.EXTRA_KEYS -> ExtraKeysScreen(
            repo = repo,
            values = values,
            initialQuery = pageQuery,
            onBack = { navigate(SettingsPage.ROOT) },
        )
        SettingsPage.THEME -> ThemeScreen(
            repo = repo,
            values = values,
            initialQuery = pageQuery,
            onBack = { navigate(SettingsPage.ROOT) },
        )
        SettingsPage.MARGINS -> IntSliderPage(
            repo = repo,
            values = values,
            title = stringResource(R.string.pref_margin_bottom_title),
            settings = SettingsCatalog.margins,
            foldableDevice = foldableDevice,
            query = pageQuery,
            onBack = { navigate(SettingsPage.ROOT) },
        )
        SettingsPage.KEYBOARD_HEIGHT -> IntSliderPage(
            repo = repo,
            values = values,
            title = stringResource(R.string.pref_keyboard_height_title),
            settings = SettingsCatalog.keyboardHeights,
            foldableDevice = foldableDevice,
            query = pageQuery,
            onBack = { navigate(SettingsPage.ROOT) },
        )
        SettingsPage.HORIZONTAL_MARGINS -> IntSliderPage(
            repo = repo,
            values = values,
            title = stringResource(R.string.pref_horizontal_margin_title),
            settings = SettingsCatalog.horizontalMargins,
            foldableDevice = foldableDevice,
            query = pageQuery,
            onBack = { navigate(SettingsPage.ROOT) },
        )
    }
    }
}

@Composable
private fun SettingsRoot(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    foldableDevice: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onNavigate: (SettingsPage, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmReset by remember { mutableStateOf(false) }

    fun navigate(target: SettingsPage) = onNavigate(target, "")

    fun matches(vararg titles: Int): Boolean {
        val q = query.trim()
        return q.isEmpty() || titles.any {
            context.getString(it).contains(q, ignoreCase = true)
        }
    }

    val nestedResults = remember(query, foldableDevice) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            emptyList()
        } else {
            nestedSearchIndex(context, foldableDevice)
                .filter {
                    it.title.contains(needle, ignoreCase = true) ||
                        context.getString(it.section).contains(needle, ignoreCase = true)
                }
                .distinctBy { it.page to it.title }
                .take(15)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    SettingsBackup.export(context, repo.prefs, uri)
                }
                if (ok) repo.refresh()
                Toast.makeText(
                    context,
                    if (ok) R.string.settings_backup_export_done
                    else R.string.settings_backup_export_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    SettingsBackup.import(context, repo.prefs, uri)
                }
                repo.refresh()
                val message =
                    if (count >= 0) context.getString(R.string.settings_backup_import_done, count)
                    else context.getString(R.string.settings_backup_import_failed)
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val layoutVisible = matches(
        R.string.settings_layouts_title,
        R.string.pref_extra_keys_title,
        R.string.pref_number_row_title,
        R.string.pref_show_numpad_title,
        R.string.pref_numpad_layout,
        R.string.pref_split_layout,
    )
    val suggestionsVisible = matches(
        R.string.pref_suggestions_title,
        R.string.pref_space_bar_auto_complete_title,
        R.string.pref_suggestions_add_space_title,
    )
    val typingVisible = matches(
        R.string.pref_swipe_dist_title,
        R.string.pref_circle_sensitivity_title,
        R.string.pref_slider_sensitivity_title,
        R.string.pref_long_timeout_title,
        R.string.pref_keyrepeat_enabled,
        R.string.pref_long_interval_title,
        R.string.pref_lock_double_tap_title,
        R.string.pref_physical_keyboard_behavior,
    )
    val behaviorVisible = matches(
        R.string.pref_autocapitalisation_title,
        R.string.pref_change_method_key_replacement_title,
        R.string.pref_vibrate_custom,
        R.string.pref_vibrate_duration_title,
        R.string.pref_key_sound,
        R.string.pref_number_entry_title,
    )
    val styleVisible = matches(
        R.string.pref_theme,
        R.string.pref_label_brightness,
        R.string.pref_keyboard_opacity,
        R.string.pref_key_opacity,
        R.string.pref_key_activated_opacity,
        R.string.pref_margin_bottom_title,
        R.string.pref_keyboard_height_title,
        R.string.pref_horizontal_margin_title,
        R.string.pref_one_handed_title,
        R.string.pref_one_handed_width_title,
        R.string.pref_character_size_title,
        R.string.pref_key_vertical_space,
        R.string.pref_key_horizontal_space,
        R.string.pref_border_config_title,
        R.string.pref_corners_radius_title,
        R.string.pref_border_width_title,
    )
    val clipboardVisible = matches(
        R.string.pref_clipboard_history_duration,
        R.string.settings_clipboard_hint,
    )
    val backupVisible = matches(
        R.string.settings_backup_section,
        R.string.settings_backup_export_title,
        R.string.settings_backup_import_title,
        R.string.settings_backup_reset_title,
    )
    val anyVisible = layoutVisible || suggestionsVisible || typingVisible ||
        behaviorVisible || styleVisible || clipboardVisible || backupVisible ||
        nestedResults.isNotEmpty()

    AppScaffold(title = stringResource(R.string.settings_title)) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.settings_search_settings)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.emoji_search_clear),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
            )

            if (nestedResults.isNotEmpty()) {
                SettingsSection(title = stringResource(R.string.settings_search_results)) {
                    nestedResults.forEach { result ->
                        SettingsRow(
                            title = result.title,
                            summary = context.getString(
                                R.string.settings_search_in_page,
                                context.getString(result.section),
                            ),
                            onClick = { onNavigate(result.page, result.rowQuery) },
                        )
                    }
                }
            }

            if (query.isNotBlank() && !anyVisible) {
                Text(
                    text = stringResource(R.string.settings_search_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }

            if (layoutVisible) {
                SettingsSection(title = stringResource(R.string.pref_category_layout)) {
                    if (matches(R.string.settings_layouts_title)) {
                        NavRow(
                            title = stringResource(R.string.settings_layouts_title),
                            onClick = { navigate(SettingsPage.LAYOUTS) },
                        )
                    }
                    if (matches(R.string.pref_extra_keys_title)) {
                        NavRow(
                            title = stringResource(R.string.pref_extra_keys_title),
                            onClick = { navigate(SettingsPage.EXTRA_KEYS) },
                        )
                    }
                    SettingsCatalog.layout.filter { matches(it.title) }.forEach {
                        ListSettingRow(repo, values, it)
                    }
                }
            }

            if (suggestionsVisible) {
                SettingsSection(title = stringResource(R.string.pref_category_suggestions)) {
                    if (matches(R.string.pref_suggestions_title)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_suggestions_title),
                            summary = stringResource(R.string.pref_suggestions_summary),
                            checked = values.prefBoolean("suggestions", true),
                            onCheckedChange = { repo.putBoolean("suggestions", it) },
                        )
                    }
                    if (matches(R.string.pref_space_bar_auto_complete_title)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_space_bar_auto_complete_title),
                            summary = stringResource(R.string.pref_space_bar_auto_complete_summary),
                            checked = values.prefBoolean("space_bar_auto_complete", false),
                            onCheckedChange = { repo.putBoolean("space_bar_auto_complete", it) },
                        )
                    }
                    if (matches(R.string.pref_suggestions_add_space_title)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_suggestions_add_space_title),
                            summary = stringResource(R.string.pref_suggestions_add_space_summary),
                            checked = values.prefBoolean("suggestions_add_space", true),
                            onCheckedChange = { repo.putBoolean("suggestions_add_space", it) },
                        )
                    }
                }
            }

            if (typingVisible) {
                SettingsSection(title = stringResource(R.string.pref_category_typing)) {
                    SettingsCatalog.typing.dropLast(1).filter { matches(it.title) }.forEach {
                        ListSettingRow(repo, values, it)
                    }
                    if (matches(R.string.pref_long_timeout_title)) {
                        IntSliderRow(
                            repo = repo,
                            values = values,
                            key = "longpress_timeout",
                            title = stringResource(R.string.pref_long_timeout_title),
                            min = 50,
                            max = 2000,
                            default = 600,
                            valueSuffix = "ms",
                        )
                    }
                    if (matches(R.string.pref_keyrepeat_enabled)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_keyrepeat_enabled),
                            checked = values.prefBoolean("keyrepeat_enabled", true),
                            onCheckedChange = { repo.putBoolean("keyrepeat_enabled", it) },
                        )
                    }
                    if (matches(R.string.pref_long_interval_title)) {
                        IntSliderRow(
                            repo = repo,
                            values = values,
                            key = "longpress_interval",
                            title = stringResource(R.string.pref_long_interval_title),
                            min = 5,
                            max = 100,
                            // The legacy XML used 25, which disagrees with [Config].
                            default = 65,
                            valueSuffix = "ms",
                            enabled = values.prefBoolean("keyrepeat_enabled", true),
                        )
                    }
                    if (matches(R.string.pref_lock_double_tap_title)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_lock_double_tap_title),
                            summary = stringResource(R.string.pref_lock_double_tap_summary),
                            checked = values.prefBoolean("lock_double_tap", false),
                            onCheckedChange = { repo.putBoolean("lock_double_tap", it) },
                        )
                    }
                    SettingsCatalog.typing.last().takeIf { matches(it.title) }?.let {
                        ListSettingRow(repo, values, it)
                    }
                }
            }

            if (behaviorVisible) {
                SettingsSection(title = stringResource(R.string.pref_category_behavior)) {
                    if (matches(R.string.pref_autocapitalisation_title)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_autocapitalisation_title),
                            summary = stringResource(R.string.pref_autocapitalisation_summary),
                            checked = values.prefBoolean("autocapitalisation", true),
                            onCheckedChange = { repo.putBoolean("autocapitalisation", it) },
                        )
                    }
                    SettingsCatalog.behavior[0].takeIf { matches(it.title) }?.let {
                        ListSettingRow(repo, values, it)
                    }
                    if (matches(R.string.pref_vibrate_custom)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_vibrate_custom),
                            checked = values.prefBoolean("vibrate_custom", false),
                            onCheckedChange = { repo.putBoolean("vibrate_custom", it) },
                        )
                    }
                    if (matches(R.string.pref_vibrate_duration_title)) {
                        IntSliderRow(
                            repo = repo,
                            values = values,
                            key = "vibrate_duration",
                            title = stringResource(R.string.pref_vibrate_duration_title),
                            min = 0,
                            max = 100,
                            default = 20,
                            valueSuffix = "ms",
                            enabled = values.prefBoolean("vibrate_custom", false),
                        )
                    }
                    if (matches(R.string.pref_key_sound)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_key_sound),
                            summary = stringResource(R.string.pref_key_sound_summary),
                            checked = values.prefBoolean("key_sound", false),
                            onCheckedChange = { repo.putBoolean("key_sound", it) },
                        )
                    }
                    SettingsCatalog.behavior[1].takeIf { matches(it.title) }?.let {
                        ListSettingRow(repo, values, it)
                    }
                }
            }

            if (styleVisible) {
                SettingsSection(title = stringResource(R.string.pref_category_style)) {
                    if (matches(R.string.pref_theme)) {
                        NavRow(
                            title = stringResource(R.string.pref_theme),
                            summary = theme_label(context, values.prefString("theme", "system")),
                            onClick = { navigate(SettingsPage.THEME) },
                        )
                    }
                    SettingsCatalog.styleIntSliders.filter { matches(it.title) }.forEach {
                        IntSliderSettingRow(repo, values, it)
                    }
                    if (matches(R.string.pref_margin_bottom_title)) {
                        NavRow(
                            title = stringResource(R.string.pref_margin_bottom_title),
                            onClick = { navigate(SettingsPage.MARGINS) },
                        )
                    }
                    if (matches(R.string.pref_keyboard_height_title)) {
                        NavRow(
                            title = stringResource(R.string.pref_keyboard_height_title),
                            onClick = { navigate(SettingsPage.KEYBOARD_HEIGHT) },
                        )
                    }
                    if (matches(R.string.pref_horizontal_margin_title)) {
                        NavRow(
                            title = stringResource(R.string.pref_horizontal_margin_title),
                            onClick = { navigate(SettingsPage.HORIZONTAL_MARGINS) },
                        )
                    }
                    if (matches(R.string.pref_one_handed_title)) {
                        ListSettingRow(repo, values, SettingsCatalog.oneHanded)
                    }
                    if (matches(R.string.pref_one_handed_width_title)) {
                        IntSliderRow(
                            repo = repo,
                            values = values,
                            key = "one_handed_width",
                            title = stringResource(R.string.pref_one_handed_width_title),
                            min = 50,
                            max = 95,
                            default = 70,
                            valueSuffix = "%",
                            enabled = values.prefString("one_handed_mode", "off") != "off",
                        )
                    }
                    SettingsCatalog.styleFloatSliders.filter { matches(it.title) }.forEach {
                        FloatSliderSettingRow(repo, values, it)
                    }
                    if (matches(R.string.pref_border_config_title)) {
                        SwitchRow(
                            title = stringResource(R.string.pref_border_config_title),
                            checked = values.prefBoolean("border_config", false),
                            onCheckedChange = { repo.putBoolean("border_config", it) },
                        )
                    }
                    if (matches(R.string.pref_corners_radius_title)) {
                        IntSliderRow(
                            repo = repo,
                            values = values,
                            key = "custom_border_radius",
                            title = stringResource(R.string.pref_corners_radius_title),
                            min = 0,
                            max = 100,
                            default = 0,
                            valueSuffix = "%",
                            enabled = values.prefBoolean("border_config", false),
                        )
                    }
                    if (matches(R.string.pref_border_width_title)) {
                        FloatSliderRow(
                            repo = repo,
                            values = values,
                            key = "custom_border_line_width",
                            title = stringResource(R.string.pref_border_width_title),
                            min = 0f,
                            max = 5f,
                            default = 0f,
                            valueFormat = { formatFloat(it, "%.1fdp") },
                            enabled = values.prefBoolean("border_config", false),
                        )
                    }
                }
            }

            if (clipboardVisible) {
                SettingsSection(title = stringResource(R.string.pref_category_clipboard)) {
                    SettingsCatalog.clipboard.filter { matches(it.title) }.forEach {
                        ListSettingRow(repo, values, it)
                    }
                    if (matches(R.string.settings_clipboard_hint)) {
                        Text(
                            text = stringResource(R.string.settings_clipboard_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (backupVisible) {
                SettingsSection(title = stringResource(R.string.settings_backup_section)) {
                    if (matches(R.string.settings_backup_export_title)) {
                        SettingsRow(
                            title = stringResource(R.string.settings_backup_export_title),
                            summary = stringResource(R.string.settings_backup_export_summary),
                            onClick = { exportLauncher.launch("unexpected-keyboard-settings.json") },
                        )
                    }
                    if (matches(R.string.settings_backup_import_title)) {
                        SettingsRow(
                            title = stringResource(R.string.settings_backup_import_title),
                            summary = stringResource(R.string.settings_backup_import_summary),
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                        )
                    }
                    if (matches(R.string.settings_backup_reset_title)) {
                        SettingsRow(
                            title = stringResource(R.string.settings_backup_reset_title),
                            summary = stringResource(R.string.settings_backup_reset_summary),
                            onClick = { confirmReset = true },
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.settings_backup_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_backup_reset_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        SettingsBackup.reset(repo.prefs)
                        repo.refresh()
                        confirmReset = false
                        Toast.makeText(
                            context,
                            R.string.settings_backup_reset_done,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.settings_backup_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun IntSliderSettingRow(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    setting: IntSliderSetting,
) {
    IntSliderRow(
        repo = repo,
        values = values,
        key = setting.key,
        title = stringResource(setting.title),
        min = setting.min,
        max = setting.max,
        default = setting.default,
        valueSuffix = setting.suffix,
        enabled = setting.dependsOn?.let { values.prefBoolean(it, true) } ?: true,
    )
}

@Composable
private fun FloatSliderSettingRow(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    setting: FloatSliderSetting,
) {
    FloatSliderRow(
        repo = repo,
        values = values,
        key = setting.key,
        title = stringResource(setting.title),
        min = setting.min,
        max = setting.max,
        default = setting.default,
        valueFormat = { formatFloat(it, setting.format) },
        enabled = setting.dependsOn?.let { values.prefBoolean(it, true) } ?: true,
    )
}

@Composable
private fun ListSettingRow(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    setting: ListSetting,
) {
    ListPreferenceRow(
        repo = repo,
        values = values,
        key = setting.key,
        title = stringResource(setting.title),
        default = setting.default,
        entriesRes = setting.entries,
        valuesRes = setting.values,
        summaryRes = setting.summary,
    )
}

@Composable
private fun IntSliderPage(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    title: String,
    settings: List<IntSliderSetting>,
    foldableDevice: Boolean,
    query: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val needle = query.trim()
    val visibleSettings = settings
        .filter { !it.foldableOnly || foldableDevice }
        .filter { needle.isEmpty() || context.getString(it.title).contains(needle, true) }

    AppScaffold(title = title, onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            if (needle.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.settings_search_filtered, needle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            if (visibleSettings.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_search_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            if (visibleSettings.isNotEmpty()) {
                SettingsCard(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    visibleSettings.forEach { IntSliderSettingRow(repo, values, it) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
