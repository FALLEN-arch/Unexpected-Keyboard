package juloo.keyboard2.ui.dictionaries

import android.app.Application
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                Text(
                    text = stringResource(R.string.dictionaries_from_internet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            if (deviceLocaleNames.isNotEmpty()) {
                item {
                    SectionLabel(stringResource(R.string.dictionaries_device_languages))
                }
                items(deviceLocaleNames, key = { "device_$it" }) { name ->
                    DictionaryRow(
                        supported = supported,
                        dictName = name,
                        installed = installed.contains(name),
                        pending = pending.contains(name),
                        onToggle = { viewModel.toggle(name) },
                    )
                }
            }
            item {
                SectionLabel(stringResource(R.string.dictionaries_all))
            }
            items(allNames, key = { "all_$it" }) { name ->
                DictionaryRow(
                    supported = supported,
                    dictName = name,
                    installed = installed.contains(name),
                    pending = pending.contains(name),
                    onToggle = { viewModel.toggle(name) },
                )
            }
            item {
                Spacer(Modifier.size(24.dp))
            }
        }
    }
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
        supportingContent = sizeText?.let { { Text(it) } },
        trailingContent = {
            if (pending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                IconButton(onClick = onToggle) {
                    Icon(
                        painter = painterResource(
                            if (installed) R.drawable.ic_delete else R.drawable.ic_download,
                        ),
                        contentDescription = stringResource(
                            if (installed) R.string.action_remove else R.string.action_install,
                        ),
                        tint =
                            if (installed) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
    )
}
