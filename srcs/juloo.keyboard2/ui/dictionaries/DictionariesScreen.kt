package juloo.keyboard2.ui.dictionaries

import android.app.Application
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.NumberFormat
import juloo.keyboard2.DeviceLocales
import juloo.keyboard2.R
import juloo.keyboard2.dict.SupportedDictionaries
import juloo.keyboard2.ui.components.AppScaffold

@Composable
fun DictionariesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: DictionariesViewModel = viewModel(
        factory = DictionariesViewModel.Factory(application),
    )
    val installed by viewModel.installed.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val supported = viewModel.supported
    val allNames = remember(supported) {
        (0 until supported.length()).map { supported.dict_name(it) }
    }
    val deviceLocaleNames = remember(supported) {
        DeviceLocales.load(context).installed
            .mapNotNull { it.dictionary }
            .filter { supported.find(it) >= 0 }
            .distinct()
    }

    AppScaffold(
        title = stringResource(R.string.dictionaries_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.dictionaries_from_internet),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
            if (deviceLocaleNames.isNotEmpty()) {
                SectionLabel(stringResource(R.string.dictionaries_device_languages))
                DictionaryCard {
                    deviceLocaleNames.forEachIndexed { index, name ->
                        if (index > 0) RowDivider()
                        DictionaryRow(
                            supported = supported,
                            dictName = name,
                            installed = installed.contains(name),
                            pending = pending.contains(name),
                            onToggle = { viewModel.toggle(name) },
                        )
                    }
                }
            }
            SectionLabel(stringResource(R.string.dictionaries_all))
            DictionaryCard {
                allNames.forEachIndexed { index, name ->
                    if (index > 0) RowDivider()
                    DictionaryRow(
                        supported = supported,
                        dictName = name,
                        installed = installed.contains(name),
                        pending = pending.contains(name),
                        onToggle = { viewModel.toggle(name) },
                    )
                }
            }
            Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun DictionaryCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(content = { content() })
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun DictionaryRow(
    supported: SupportedDictionaries,
    dictName: String,
    installed: Boolean,
    pending: Boolean,
    onToggle: () -> Unit,
) {
    val index = supported.find(dictName)
    val displayName = supported.get_display_name(dictName)
    val sizeText = if (index >= 0) {
        NumberFormat.getInstance().format(supported.size(index) / 1048576.0) + "MB"
    } else {
        null
    }
    ListItem(
        headlineContent = { Text(displayName) },
        supportingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (sizeText != null) {
                    Text(sizeText)
                }
                if (installed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Text(
                            text = stringResource(R.string.dictionaries_installed),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        trailingContent = {
            AnimatedContent(
                targetState = if (pending) 0 else if (installed) 1 else 2,
                transitionSpec = {
                    (scaleIn(tween(160)) + fadeIn(tween(160))) togetherWith
                        (scaleOut(tween(120)) + fadeOut(tween(120)))
                },
                label = "dictionary-action",
            ) { state ->
                when (state) {
                    0 -> CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                    )
                    1 -> IconButton(onClick = onToggle) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.action_remove),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    else -> IconButton(onClick = onToggle) {
                        Icon(
                            painter = painterResource(R.drawable.ic_download),
                            contentDescription = stringResource(R.string.action_install),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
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
