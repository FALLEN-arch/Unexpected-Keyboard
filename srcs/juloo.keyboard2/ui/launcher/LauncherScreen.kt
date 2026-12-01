package juloo.keyboard2.ui.launcher

import android.content.Context
import android.graphics.drawable.Animatable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import juloo.keyboard2.DirectBootAwarePreferences
import kotlinx.coroutines.delay
import juloo.keyboard2.R
import juloo.keyboard2.ui.components.AppScaffold

@Composable
fun LauncherScreen(
    onOpenSettings: () -> Unit,
    onEnableKeyboard: () -> Unit,
    onSelectKeyboard: () -> Unit,
    onDictionaries: () -> Unit,
) {
    val context = LocalContext.current
    var imeEnabled by remember { mutableStateOf(isImeEnabled(context)) }
    var imeSelected by remember { mutableStateOf(isImeSelected(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    // The input method picker is a dialog and does not resume this activity, so
    // selection state is polled while visible instead of read once on resume.
    LaunchedEffect(lifecycleOwner, context) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                imeEnabled = isImeEnabled(context)
                imeSelected = isImeSelected(context)
                delay(500)
            }
        }
    }

    // Show the guided setup only on the first run. Anyone who already enabled
    // the keyboard is treated as an existing user: the checklist below still
    // covers the remaining steps without interrupting them.
    val onboardingPrefs = remember {
        runCatching { DirectBootAwarePreferences.get_shared_preferences(context) }.getOrNull()
    }
    var showOnboarding by rememberSaveable {
        mutableStateOf(
            onboardingPrefs?.getBoolean("onboarding_done", false) != true && !imeEnabled,
        )
    }

    fun completeOnboarding() {
        onboardingPrefs?.edit()?.putBoolean("onboarding_done", true)?.apply()
        showOnboarding = false
    }

    if (showOnboarding) {
        OnboardingFlow(
            imeEnabled = imeEnabled,
            imeSelected = imeSelected,
            onEnable = onEnableKeyboard,
            onSelect = onSelectKeyboard,
            onDone = { completeOnboarding() },
        )
        return
    }

    AppScaffold(
        title = stringResource(R.string.app_name),
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.launcher_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.launcher_setup_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    SetupStep(
                        number = 1,
                        title = stringResource(R.string.launcher_step_enable),
                        summary = stringResource(R.string.launcher_step_enable_summary),
                        done = imeEnabled,
                        actionLabel = stringResource(R.string.launcher_step_open),
                        onAction = onEnableKeyboard,
                    )
                    SetupStep(
                        number = 2,
                        title = stringResource(R.string.launcher_step_select),
                        summary = stringResource(R.string.launcher_step_select_summary),
                        done = imeSelected,
                        actionLabel = stringResource(R.string.launcher_step_choose),
                        onAction = onSelectKeyboard,
                    )
                    if (imeEnabled && imeSelected) {
                        Text(
                            text = stringResource(R.string.launcher_setup_done),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onDictionaries,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.launcher_button_dictionaries))
            }

            Spacer(Modifier.size(16.dp))

            TutorialCard(
                animationRes = R.drawable.doc_anim_swipe,
                backgroundRes = R.drawable.doc_key_u,
                label = stringResource(R.string.launcher_anim_7),
            )
            TutorialCard(
                animationRes = R.drawable.doc_anim_circle,
                backgroundRes = R.drawable.doc_key_g,
                label = stringResource(R.string.launcher_anim_g),
            )
            TutorialCard(
                animationRes = R.drawable.doc_anim_round_trip,
                backgroundRes = R.drawable.doc_key_g,
                label = stringResource(R.string.launcher_anim_dash),
            )

            Spacer(Modifier.size(16.dp))

            Text(
                text = stringResource(R.string.launcher_tryhere),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            TryHereField(Modifier.padding(horizontal = 24.dp))

            Spacer(Modifier.size(24.dp))

            Text(
                text = stringResource(R.string.launcher_sourcecode),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            val uriHandler = LocalUriHandler.current
            val repoUrl = stringResource(R.string.launcher_repo_url)
            Text(
                text = repoUrl,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 4.dp)
                    .clickable {
                        try {
                            uriHandler.openUri(repoUrl)
                        } catch (e: Exception) {
                            // No application can open the link.
                        }
                    },
            )

            Spacer(Modifier.size(32.dp))
        }
    }
}

@Composable
private fun OnboardingFlow(
    imeEnabled: Boolean,
    imeSelected: Boolean,
    onEnable: () -> Unit,
    onSelect: () -> Unit,
    onDone: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val totalSteps = 3
    val canContinue = when (step) {
        0 -> imeEnabled
        1 -> imeSelected
        else -> true
    }

    AppScaffold(
        title = stringResource(R.string.onboarding_title),
        actions = {
            TextButton(onClick = onDone) {
                Text(stringResource(R.string.onboarding_skip))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_step, step + 1, totalSteps),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(totalSteps) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (index <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }

            ElevatedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (step + 1).toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Text(
                        text = when (step) {
                            0 -> stringResource(R.string.launcher_step_enable)
                            1 -> stringResource(R.string.launcher_step_select)
                            else -> stringResource(R.string.onboarding_try_title)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = when (step) {
                            0 -> stringResource(R.string.launcher_step_enable_summary)
                            1 -> stringResource(R.string.launcher_step_select_summary)
                            else -> stringResource(R.string.onboarding_try_summary)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    when (step) {
                        0 -> StepAction(
                            done = imeEnabled,
                            actionLabel = stringResource(R.string.launcher_step_open),
                            onAction = onEnable,
                        )
                        1 -> StepAction(
                            done = imeSelected,
                            actionLabel = stringResource(R.string.launcher_step_choose),
                            onAction = onSelect,
                        )
                        else -> TryHereField()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    OutlinedButton(onClick = { step-- }) {
                        Text(stringResource(R.string.onboarding_back))
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (step < totalSteps - 1) step++ else onDone()
                    },
                    enabled = canContinue,
                ) {
                    Text(
                        stringResource(
                            if (step < totalSteps - 1) R.string.onboarding_continue
                            else R.string.onboarding_finish
                        )
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StepAction(done: Boolean, actionLabel: String, onAction: () -> Unit) {
    if (done) {
        Text(
            text = stringResource(R.string.launcher_step_on),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    } else {
        FilledTonalButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun TryHereField(modifier: Modifier = Modifier) {
    var tryHereText by rememberSaveable { mutableStateOf("") }
    var keyLabel by rememberSaveable { mutableStateOf("") }
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = tryHereText,
            onValueChange = { tryHereText = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        val native = event.nativeKeyEvent
                        if (native.keyCode != KeyEvent.KEYCODE_BACK &&
                            !KeyEvent.isModifierKey(native.keyCode)
                        ) {
                            keyLabel = format_key_event(native)
                        }
                    }
                    false
                },
            label = { Text(stringResource(R.string.launcher_tryhere_hint)) },
            singleLine = true,
        )
        if (keyLabel.isNotEmpty()) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TutorialCard(
    @DrawableRes animationRes: Int,
    @DrawableRes backgroundRes: Int,
    label: String,
) {
    val context = LocalContext.current
    val drawable = remember(animationRes) {
        ContextCompat.getDrawable(context, animationRes)
    }

    DisposableEffect(drawable) {
        val handler = Handler(Looper.getMainLooper())
        val restart = object : Runnable {
            override fun run() {
                (drawable as? Animatable)?.start()
                handler.postDelayed(this, 3000)
            }
        }
        handler.postDelayed(restart, 500)
        onDispose {
            handler.removeCallbacks(restart)
            (drawable as? Animatable)?.stop()
        }
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        setImageDrawable(drawable)
                        setBackgroundResource(backgroundRes)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                },
                modifier = Modifier.size(100.dp),
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

private fun format_key_event(event: KeyEvent): String {
    val builder = StringBuilder()
    if (event.isAltPressed) builder.append("Alt+")
    if (event.isShiftPressed) builder.append("Shift+")
    if (event.isCtrlPressed) builder.append("Ctrl+")
    if (event.isMetaPressed) builder.append("Meta+")
    builder.append(KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_"))
    return builder.toString()
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    summary: String,
    done: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (done) {
            Text(
                text = stringResource(R.string.launcher_step_on),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            FilledTonalButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

private fun isImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(InputMethodManager::class.java) ?: return false
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

private fun isImeSelected(context: Context): Boolean {
    val current = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD,
    )
    return current?.startsWith(context.packageName) == true
}
