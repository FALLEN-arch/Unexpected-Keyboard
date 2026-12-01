package juloo.keyboard2.ui.settings

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import juloo.keyboard2.Config
import juloo.keyboard2.R
import juloo.keyboard2.ui.components.AppScaffold

/** Label of the keyboard theme stored as [value], for summaries. */
internal fun theme_label(context: Context, value: String): String {
    val themeValues = context.resources.getStringArray(R.array.pref_theme_values)
    val entries = context.resources.getStringArray(R.array.pref_theme_entries)
    val index = themeValues.indexOf(value)
    return if (index >= 0) entries[index] else value
}

@Composable
fun ThemeScreen(
    repo: SettingsRepository,
    values: Map<String, Any?>,
    initialQuery: String = "",
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = context.resources
    val themeValues = remember(resources) {
        resources.getStringArray(R.array.pref_theme_values)
    }
    val entries = remember(resources) {
        resources.getStringArray(R.array.pref_theme_entries)
    }
    val current = values.prefString("theme", "system")
    val needle = initialQuery.trim()
    val visibleThemes = remember(themeValues, entries, needle) {
        themeValues.indices
            .map { themeValues[it] to entries.getOrElse(it) { themeValues[it] } }
            .filter { needle.isEmpty() || it.second.contains(needle, ignoreCase = true) }
    }

    AppScaffold(title = stringResource(R.string.pref_theme), onBack = onBack) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (needle.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.settings_search_filtered, needle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (visibleThemes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.settings_search_no_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }
            items(visibleThemes) { (value, label) ->
                val colors = remember(value) {
                    resolve_theme_colors(context, Config.getThemeId(resources, value))
                }
                ThemeCard(
                    label = label,
                    colors = colors,
                    selected = value == current,
                    onClick = { repo.putString("theme", value) },
                )
            }
        }
    }
}

private data class ThemeColors(
    val keyboard: Color,
    val key: Color,
    val action: Color,
    val label: Color,
)

private fun resolve_theme_colors(context: Context, themeRes: Int): ThemeColors {
    val attrs = context.obtainStyledAttributes(themeRes, R.styleable.keyboard)
    return try {
        ThemeColors(
            keyboard = Color(attrs.getColor(R.styleable.keyboard_colorKeyboard, 0xFF101010.toInt())),
            key = Color(attrs.getColor(R.styleable.keyboard_colorKey, 0xFF2C2C2C.toInt())),
            action = Color(attrs.getColor(R.styleable.keyboard_colorKeyAction, 0xFF222222.toInt())),
            label = Color(attrs.getColor(R.styleable.keyboard_colorLabel, 0xFFFFFFFF.toInt())),
        )
    } finally {
        attrs.recycle()
    }
}

@Composable
private fun ThemeCard(
    label: String,
    colors: ThemeColors,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(220),
        label = "theme-card",
    )
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.keyboard)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MiniKey(colors.action, colors.label, Modifier.weight(1f))
                MiniKey(colors.key, colors.label, Modifier.weight(1f))
                MiniKey(colors.key, colors.label, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniKey(color: Color, labelColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "A",
            color = labelColor,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
