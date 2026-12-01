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
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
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
import juloo.keyboard2.R
import juloo.keyboard2.ui.components.AppScaffold
import juloo.keyboard2.ui.theme.BrandGradient
import juloo.keyboard2.ui.theme.BrandLimeBright
import kotlinx.coroutines.delay

private val HeroInk = Color(0xFF101604)
private val HeroInkSoft = Color(0xCC101604)
private val HeroChipPending = Color(0x24101604)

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
            HeroCard(imeEnabled = imeEnabled, imeSelected = imeSelected)

            Spacer(Modifier.height(16.dp))

            SetupCard(
                imeEnabled = imeEnabled,
                imeSelected = imeSelected,
                onEnable = onEnableKeyboard,
                onSelect = onSelectKeyboard,
            )

            FilledTonalButton(
                onClick = onDictionaries,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(52.dp),
            ) {
                Text(
                    text = stringResource(R.string.launcher_button_dictionaries),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Tutorials()

            TryHereCard()

            Spacer(Modifier.height(24.dp))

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

// The launcher icon is an adaptive-icon XML resource and painterResource() only
// renders vectors and bitmaps, so it is resolved through an ImageView instead.
@Composable
private fun AppIcon(modifier: Modifier = Modifier) {
    AndroidView(
        factory = { context ->
            ImageView(context).apply {
                setImageResource(R.mipmap.ic_launcher)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
        },
        modifier = modifier.clip(CircleShape),
    )
}

@Composable
private fun HeroCard(imeEnabled: Boolean, imeSelected: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(BrandGradient)
            .padding(horizontal = 22.dp, vertical = 24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(modifier = Modifier.size(54.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = HeroInk,
                    )
                    Text(
                        text = stringResource(R.string.launcher_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HeroInkSoft,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(
                    label = stringResource(R.string.launcher_status_enabled),
                    done = imeEnabled,
                )
                StatusChip(
                    label = stringResource(R.string.launcher_status_selected),
                    done = imeSelected,
                )
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, done: Boolean) {
    val container by animateColorAsState(
        targetValue = if (done) HeroInk else HeroChipPending,
        animationSpec = tween(300),
        label = "chip-container",
    )
    val content by animateColorAsState(
        targetValue = if (done) BrandLimeBright else HeroInk,
        animationSpec = tween(300),
        label = "chip-content",
    )
    Surface(
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(content),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
            )
        }
    }
}

@Composable
private fun SetupCard(
    imeEnabled: Boolean,
    imeSelected: Boolean,
    onEnable: () -> Unit,
    onSelect: () -> Unit,
) {
    val doneCount = (if (imeEnabled) 1 else 0) + (if (imeSelected) 1 else 0)
    val progress by animateFloatAsState(
        targetValue = doneCount / 2f,
        animationSpec = tween(420),
        label = "setup-progress",
    )
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.launcher_setup_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "$doneCount / 2",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            SetupStep(
                number = 1,
                title = stringResource(R.string.launcher_step_enable),
                summary = stringResource(R.string.launcher_step_enable_summary),
                done = imeEnabled,
                actionLabel = stringResource(R.string.launcher_step_open),
                onAction = onEnable,
            )
            SetupStep(
                number = 2,
                title = stringResource(R.string.launcher_step_select),
                summary = stringResource(R.string.launcher_step_select_summary),
                done = imeSelected,
                actionLabel = stringResource(R.string.launcher_step_choose),
                onAction = onSelect,
            )
            AnimatedVisibility(visible = imeEnabled && imeSelected) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.launcher_setup_done),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepBadge(number: Int, done: Boolean) {
    AnimatedContent(
        targetState = done,
        transitionSpec = {
            (scaleIn(tween(200)) + fadeIn(tween(160))) togetherWith
                (scaleOut(tween(140)) + fadeOut(tween(120)))
        },
        label = "step-badge",
    ) { completed ->
        if (completed) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(34.dp),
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
        verticalAlignment = Alignment.Top,
    ) {
        StepBadge(number = number, done = done)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            if (done) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.launcher_step_on),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onAction,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private data class Tutorial(
    @DrawableRes val animationRes: Int,
    @DrawableRes val backgroundRes: Int,
    @StringRes val labelRes: Int,
)

private val Tutorials = listOf(
    Tutorial(R.drawable.doc_anim_swipe, R.drawable.doc_key_u, R.string.launcher_anim_7),
    Tutorial(R.drawable.doc_anim_circle, R.drawable.doc_key_g, R.string.launcher_anim_g),
    Tutorial(R.drawable.doc_anim_round_trip, R.drawable.doc_key_g, R.string.launcher_anim_dash),
)

@Composable
private fun Tutorials() {
    val pagerState = rememberPagerState(pageCount = { Tutorials.size })
    Text(
        text = stringResource(R.string.launcher_learn_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 4.dp),
    )
    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 24.dp),
        pageSpacing = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { index ->
        val tutorial = Tutorials[index]
        TutorialCard(
            animationRes = tutorial.animationRes,
            backgroundRes = tutorial.backgroundRes,
            label = stringResource(tutorial.labelRes),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tutorials.indices.forEach { index ->
            val selected = pagerState.currentPage == index
            val width by animateFloatAsState(
                targetValue = if (selected) 22f else 8f,
                animationSpec = tween(240),
                label = "dot-width",
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(width = width.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
            )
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
    val targetProgress = (step + 1f) / totalSteps
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(320),
        label = "onboarding-progress",
    )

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
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(tween(280)) {
                        if (forward) it / 3 else -it / 3
                    } + fadeIn(tween(220))
                    val exit = slideOutHorizontally(tween(280)) {
                        if (forward) -it / 4 else it / 4
                    } + fadeOut(tween(160))
                    enter togetherWith exit
                },
                label = "onboarding-step",
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraLarge)
                            .background(BrandGradient)
                            .padding(22.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(
                                    R.string.onboarding_step,
                                    currentStep + 1,
                                    totalSteps,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = HeroInkSoft,
                            )
                            Text(
                                text = when (currentStep) {
                                    0 -> stringResource(R.string.launcher_step_enable)
                                    1 -> stringResource(R.string.launcher_step_select)
                                    else -> stringResource(R.string.onboarding_try_title)
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = HeroInk,
                            )
                            Text(
                                text = when (currentStep) {
                                    0 -> stringResource(R.string.launcher_step_enable_summary)
                                    1 -> stringResource(R.string.launcher_step_select_summary)
                                    else -> stringResource(R.string.onboarding_try_summary)
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = HeroInkSoft,
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when (currentStep) {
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
                        if (currentStep > 0) {
                            OutlinedButton(
                                onClick = { step-- },
                                shape = MaterialTheme.shapes.large,
                            ) {
                                Text(stringResource(R.string.onboarding_back))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (currentStep < totalSteps - 1) step++ else onDone()
                            },
                            enabled = canContinue,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(
                                stringResource(
                                    if (currentStep < totalSteps - 1) R.string.onboarding_continue
                                    else R.string.onboarding_finish
                                )
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StepAction(done: Boolean, actionLabel: String, onAction: () -> Unit) {
    if (done) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.launcher_step_on),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        FilledTonalButton(
            onClick = onAction,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.height(48.dp),
        ) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun TryHereCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.launcher_tryhere),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            TryHereField()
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
                .padding(vertical = 4.dp)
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
            shape = MaterialTheme.shapes.large,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
        )
        AnimatedVisibility(visible = keyLabel.isNotEmpty()) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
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

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxSize(),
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
                modifier = Modifier.size(104.dp),
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 4,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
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
