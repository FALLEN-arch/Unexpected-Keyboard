package juloo.keyboard2.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import juloo.keyboard2.KeyValue
import juloo.keyboard2.KeyboardData
import juloo.keyboard2.R
import juloo.keyboard2.Theme
import juloo.keyboard2.prefs.LayoutsPreference
import juloo.keyboard2.ui.components.AppScaffold
import juloo.keyboard2.ui.components.SettingsCard
import juloo.keyboard2.ui.components.SettingsRow
import juloo.keyboard2.ui.components.SingleChoiceDialog

@Composable
fun LayoutsScreen(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    initialQuery: String = "",
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = context.resources
    val layouts = remember(values) {
        (LayoutsPreference.load_items(repo.prefs) ?: emptyList())
            .toMutableList()
    }
    val needle = initialQuery.trim()
    val matchingLayouts = layouts.withIndex().filter { (_, layout) ->
        if (needle.isEmpty()) {
            true
        } else {
            val label = LayoutsPreference.label_of_layout(resources, layout)
            label.contains(needle, ignoreCase = true) ||
                needle.contains(label, ignoreCase = true)
        }
    }
    val addVisible =
        needle.isEmpty() || context.getString(R.string.pref_layouts_add).contains(needle, true)

    var pickerOpen by remember { mutableStateOf(false) }
    var pickerIndex by remember { mutableStateOf(-1) }
    var customOpen by remember { mutableStateOf(false) }
    var customIndex by remember { mutableStateOf(-1) }
    var customInitialText by remember { mutableStateOf("") }

    fun persist(list: List<LayoutsPreference.Layout>) {
        val editor = repo.prefs.edit()
        LayoutsPreference.save_to_preferences(editor, list)
        editor.apply()
        repo.refresh()
    }

    fun openEditor(index: Int) {
        customInitialText = (layouts[index] as LayoutsPreference.CustomLayout).xml
        customIndex = index
        customOpen = true
    }

    fun openPicker(index: Int) {
        pickerIndex = index
        pickerOpen = true
    }

    AppScaffold(title = stringResource(R.string.settings_layouts_title), onBack = onBack) { padding ->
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
            SettingsCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
            matchingLayouts.forEach { (index, layout) ->
                SettingsRow(
                    title = context.getString(
                        R.string.pref_layouts_item,
                        index + 1,
                        LayoutsPreference.label_of_layout(resources, layout),
                    ),
                    onClick = {
                        if (layout is LayoutsPreference.CustomLayout) openEditor(index)
                        else openPicker(index)
                    },
                    trailing = {
                        Row {
                            IconButton(onClick = {
                                if (layout is LayoutsPreference.CustomLayout) openEditor(index)
                                else openPicker(index)
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                )
                            }
                            if (LayoutsPreference.can_remove(layouts, layout)) {
                                IconButton(onClick = {
                                    val newList = layouts.toMutableList()
                                    newList.removeAt(index)
                                    persist(newList)
                                }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.action_remove),
                                    )
                                }
                            }
                        }
                    },
                )
            }

            if (addVisible) {
                SettingsRow(
                    title = stringResource(R.string.pref_layouts_add),
                    onClick = { openPicker(-1) },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    },
                )
            }
            }

            if (matchingLayouts.isEmpty() && !addVisible) {
                Text(
                    text = stringResource(R.string.settings_search_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
    }

    if (pickerOpen) {
        val entries = resources.getStringArray(R.array.pref_layout_entries).toList()
        val entryValues = resources.getStringArray(R.array.pref_layout_values)
        val selectedValue = if (pickerIndex >= 0) {
            when (val layout = layouts[pickerIndex]) {
                is LayoutsPreference.NamedLayout -> layout.name
                is LayoutsPreference.CustomLayout -> "custom"
                else -> "system"
            }
        } else {
            "system"
        }
        SingleChoiceDialog(
            title = stringResource(R.string.settings_layouts_title),
            entries = entries,
            selectedIndex = entryValues.indexOf(selectedValue).coerceAtLeast(0),
            onSelect = { index ->
                pickerOpen = false
                val name = entryValues[index]
                when (name) {
                    "custom" -> {
                        customInitialText = LayoutsPreference.read_initial_custom_layout(resources)
                        customIndex = pickerIndex
                        customOpen = true
                    }
                    "system" -> {
                        val newList = layouts.toMutableList()
                        val newLayout = LayoutsPreference.SystemLayout()
                        if (pickerIndex >= 0) newList[pickerIndex] = newLayout
                        else newList.add(newLayout)
                        persist(newList)
                    }
                    else -> {
                        val newList = layouts.toMutableList()
                        val newLayout = LayoutsPreference.NamedLayout(name)
                        if (pickerIndex >= 0) newList[pickerIndex] = newLayout
                        else newList.add(newLayout)
                        persist(newList)
                    }
                }
            },
            onDismiss = { pickerOpen = false },
        )
    }

    if (customOpen) {
        val editing = customIndex >= 0
        val canRemove = editing && layouts.size > 1
        CustomLayoutDialog(
            initialText = customInitialText,
            canRemove = canRemove,
            onConfirm = { text ->
                customOpen = false
                val newList = layouts.toMutableList()
                val newLayout = LayoutsPreference.CustomLayout.parse(text)
                if (editing) newList[customIndex] = newLayout
                else newList.add(newLayout)
                persist(newList)
            },
            onRemove = {
                customOpen = false
                val newList = layouts.toMutableList()
                newList.removeAt(customIndex)
                persist(newList)
            },
            onDismiss = { customOpen = false },
        )
    }
}

@Composable
private fun CustomLayoutDialog(
    initialText: String,
    canRemove: Boolean,
    onConfirm: (String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    val parseResult = remember(text) {
        runCatching { KeyboardData.load_string_exn(text) }
    }
    val parsed = parseResult.getOrNull()
    val error = if (parseResult.isFailure) {
        parseResult.exceptionOrNull()?.message ?: ""
    } else {
        null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pref_custom_layout_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 260.dp),
                    textStyle = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    ),
                    isError = error != null,
                )
                if (parsed != null) {
                    Text(
                        text = stringResource(R.string.settings_custom_layout_preview),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    )
                    LayoutPreview(parsed)
                }
                if (error != null) {
                    Text(
                        text = error.ifEmpty { stringResource(R.string.settings_custom_layout_invalid) },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = error == null,
                onClick = { onConfirm(text) },
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            Row {
                if (canRemove) {
                    TextButton(onClick = onRemove) {
                        Text(
                            text = stringResource(R.string.pref_layouts_remove_custom),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        },
    )
}

/** Miniature rendering of a parsed custom layout. */
@Composable
private fun LayoutPreview(layout: KeyboardData) {
    val context = LocalContext.current
    val keyFont = remember { FontFamily(Theme.getKeyFont(context)) }
    val totalUnits = layout.rows.fold(0f) { acc, row -> acc + row.shift + row.height }
        .coerceAtLeast(1f)
    val rowHeight = (150f / totalUnits).coerceIn(8f, 22f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        layout.rows.forEach { row ->
            if (row.shift > 0f) {
                Spacer(Modifier.height((row.shift * rowHeight).dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((row.height * rowHeight).dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                row.keys.forEach { key ->
                    if (key.shift > 0f) {
                        Spacer(Modifier.weight(key.shift))
                    }
                    val kv = key.keys[0]
                    Box(
                        modifier = Modifier
                            .weight(key.width.coerceAtLeast(0.1f))
                            .fillMaxSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (kv != null) {
                            Text(
                                text = kv.getString(),
                                fontFamily = if (kv.hasFlagsAny(KeyValue.FLAG_KEY_FONT)) {
                                    keyFont
                                } else {
                                    FontFamily.Default
                                },
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
