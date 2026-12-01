package juloo.keyboard2.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import juloo.keyboard2.R
import juloo.keyboard2.Theme
import juloo.keyboard2.prefs.CustomExtraKeysPreference
import juloo.keyboard2.prefs.ExtraKeysPreference
import juloo.keyboard2.ui.components.AppScaffold
import juloo.keyboard2.ui.components.SettingsRow
import juloo.keyboard2.ui.components.TextInputDialog

@Composable
fun ExtraKeysScreen(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    initialQuery: String = "",
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = context.resources
    val keyFont = remember { FontFamily(Theme.getKeyFont(context)) }
    val customKeys = remember(values) {
        CustomExtraKeysPreference.load_items(repo.prefs).toList()
    }
    var search by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var customDialogOpen by remember { mutableStateOf(false) }
    var customDialogIndex by remember { mutableStateOf(-1) }
    var customDialogText by remember { mutableStateOf("") }
    val filteredKeys = remember(search) {
        val needle = search.trim().lowercase()
        ExtraKeysPreference.extra_keys.filter { name ->
            if (needle.isEmpty()) true
            else {
                val title = ExtraKeysPreference.key_title_of(name) ?: ""
                val description = ExtraKeysPreference.key_description_of(resources, name) ?: ""
                name.lowercase().contains(needle) ||
                    title.lowercase().contains(needle) ||
                    description.lowercase().contains(needle)
            }
        }
    }

    fun persistCustom(list: List<String>) {
        val editor = repo.prefs.edit()
        CustomExtraKeysPreference.save_items(editor, list)
        editor.apply()
        repo.refresh()
    }

    fun toggle(name: String) {
        val key = ExtraKeysPreference.pref_key_of_key_name(name)
        repo.putBoolean(key, !values.prefBoolean(key, ExtraKeysPreference.default_checked(name)))
    }

    AppScaffold(title = stringResource(R.string.pref_extra_keys_title), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                SectionLabel(stringResource(R.string.pref_extra_keys_custom))
            }
            itemsIndexed(customKeys) { index, custom ->
                SettingsRow(
                    title = custom,
                    onClick = {
                        customDialogText = custom
                        customDialogIndex = index
                        customDialogOpen = true
                    },
                    trailing = {
                        Row {
                            IconButton(onClick = {
                                customDialogText = custom
                                customDialogIndex = index
                                customDialogOpen = true
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                )
                            }
                            IconButton(onClick = {
                                persistCustom(customKeys.filterIndexed { i, _ -> i != index })
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.action_remove),
                                )
                            }
                        }
                    },
                )
            }
            item {
                SettingsRow(
                    title = stringResource(R.string.settings_add_custom_key),
                    onClick = {
                        customDialogText = ""
                        customDialogIndex = -1
                        customDialogOpen = true
                    },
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
            item {
                SectionLabel(stringResource(R.string.pref_extra_keys_internal))
            }
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.settings_search)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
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
            }
            if (filteredKeys.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.settings_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
            }
            items(filteredKeys, key = { it }) { name ->
                val prefKey = ExtraKeysPreference.pref_key_of_key_name(name)
                val checked = values.prefBoolean(
                    prefKey,
                    ExtraKeysPreference.default_checked(name),
                )
                val description = ExtraKeysPreference.key_description_of(resources, name)
                val title = ExtraKeysPreference.key_title_of(name) ?: name
                ListItem(
                    leadingContent = {
                        if (description != null) {
                            Text(
                                text = title,
                                fontFamily = keyFont,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    },
                    headlineContent = {
                        Text(
                            text = description ?: title,
                            fontFamily = if (description == null) keyFont else FontFamily.Default,
                        )
                    },
                    trailingContent = {
                        Switch(checked = checked, onCheckedChange = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { toggle(name) },
                )
            }
            item {
                Text(
                    text = "",
                    modifier = Modifier.padding(bottom = 24.dp),
                )
            }
        }
    }

    if (customDialogOpen) {
        TextInputDialog(
            title = stringResource(R.string.pref_dialog_edit_text),
            initialText = customDialogText,
            label = stringResource(R.string.settings_custom_key_label),
            onConfirm = { text ->
                customDialogOpen = false
                val newList = customKeys.toMutableList()
                if (customDialogIndex >= 0) newList[customDialogIndex] = text
                else newList.add(text)
                persistCustom(newList)
            },
            removeLabel = if (customDialogIndex >= 0) {
                stringResource(R.string.action_remove)
            } else {
                null
            },
            onRemove = if (customDialogIndex >= 0) {
                {
                    customDialogOpen = false
                    persistCustom(customKeys.filterIndexed { i, _ -> i != customDialogIndex })
                }
            } else {
                null
            },
            onDismiss = { customDialogOpen = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
    )
}
