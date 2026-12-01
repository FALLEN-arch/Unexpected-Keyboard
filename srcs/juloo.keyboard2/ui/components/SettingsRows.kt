package juloo.keyboard2.ui.components

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import juloo.keyboard2.ui.settings.SettingsRepository
import juloo.keyboard2.ui.settings.prefFloat
import juloo.keyboard2.ui.settings.prefInt
import juloo.keyboard2.ui.settings.prefString
import java.util.Locale
import kotlin.math.roundToInt

private val DisabledAlpha = 0.38f

/** Rounded container grouping related rows into a single card. */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 4.dp), content = content)
    }
}

@Composable
fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp, top = 8.dp),
        )
        SettingsCard(content = content)
    }
}

@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val contentColor =
        if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurface.copy(alpha = DisabledAlpha)
    val supportingColor =
        if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DisabledAlpha)
    ListItem(
        headlineContent = { Text(title, color = contentColor) },
        supportingContent = summary?.let { { Text(it, color = supportingColor) } },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick)
            else Modifier
        ),
    )
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    SettingsRow(
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        modifier = modifier,
    )
}

@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    SettingsRow(
        title = title,
        summary = summary,
        onClick = onClick,
        trailing = {
            Text(
                text = "›",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = modifier,
    )
}

@Composable
fun SliderSetting(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueText: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color =
                    if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = DisabledAlpha),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (enabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primary.copy(alpha = DisabledAlpha),
            )
        }
        if (summary != null) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            onValueChangeFinished = onValueChangeFinished,
            enabled = enabled,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
fun IntSliderRow(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    key: String,
    title: String,
    min: Int,
    max: Int,
    default: Int,
    modifier: Modifier = Modifier,
    valueSuffix: String = "",
    summary: String? = null,
    enabled: Boolean = true,
) {
    val current = values.prefInt(key, default).coerceIn(min, max)
    var sliderValue by remember(key, current) { mutableFloatStateOf(current.toFloat()) }
    SliderSetting(
        title = title,
        value = sliderValue,
        valueRange = min.toFloat()..max.toFloat(),
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { repo.putInt(key, sliderValue.roundToInt()) },
        valueText = "${sliderValue.roundToInt()}$valueSuffix",
        summary = summary,
        enabled = enabled,
        modifier = modifier,
    )
}

@Composable
fun FloatSliderRow(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    key: String,
    title: String,
    min: Float,
    max: Float,
    default: Float,
    modifier: Modifier = Modifier,
    valueFormat: (Float) -> String,
    summary: String? = null,
    enabled: Boolean = true,
) {
    val current = values.prefFloat(key, default).coerceIn(min, max)
    var sliderValue by remember(key, current) { mutableFloatStateOf(current) }
    SliderSetting(
        title = title,
        value = sliderValue,
        valueRange = min..max,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { repo.putFloat(key, sliderValue) },
        valueText = valueFormat(sliderValue),
        summary = summary,
        enabled = enabled,
        modifier = modifier,
    )
}

/** Row opening a single-choice dialog backed by [xml/arrays] string arrays. */
@Composable
fun ListPreferenceRow(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    key: String,
    title: String,
    default: String,
    @ArrayRes entriesRes: Int,
    @ArrayRes valuesRes: Int,
    modifier: Modifier = Modifier,
    @StringRes summaryRes: Int? = null,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val entries = context.resources.getStringArray(entriesRes)
    val entryValues = context.resources.getStringArray(valuesRes)
    val selectedValue = values.prefString(key, default)
    val selectedIndex = entryValues.indexOf(selectedValue).coerceAtLeast(0)
    val selectedLabel = entries.getOrElse(selectedIndex) { selectedValue }
    val summary = when {
        summaryRes == null -> selectedLabel
        context.getString(summaryRes).contains("%s") ->
            context.getString(summaryRes, selectedLabel)
        else -> context.getString(summaryRes)
    }
    var showDialog by rememberSaveable { mutableStateOf(false) }

    SettingsRow(
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = { showDialog = true },
        modifier = modifier,
    )

    if (showDialog) {
        SingleChoiceDialog(
            title = title,
            entries = entries.toList(),
            selectedIndex = selectedIndex,
            onSelect = { index ->
                repo.putString(key, entryValues[index])
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

fun formatFloat(value: Float, pattern: String): String =
    String.format(Locale.getDefault(), pattern, value)
