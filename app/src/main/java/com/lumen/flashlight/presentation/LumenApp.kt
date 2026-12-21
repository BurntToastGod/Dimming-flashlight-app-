package com.lumen.flashlight.presentation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.lumen.flashlight.domain.LumenPreset
import com.lumen.flashlight.domain.ScreenLightColor
import com.lumen.flashlight.domain.SignalMode
import com.lumen.flashlight.domain.TorchError
import com.lumen.flashlight.domain.TorchState
import com.lumen.flashlight.navigation.AppSection
import com.lumen.flashlight.settings.ThemeChoice
import com.lumen.flashlight.utilities.formatDuration
import com.lumen.flashlight.utilities.formatSessionDuration
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Amber = Color(0xFFFFC76B)
private val WarmWhite = Color(0xFFFFE7BB)
private val DarkBackground = Color(0xFF050505)
private val DarkSurface = Color(0xFF111213)
private val DarkRaised = Color(0xFF18191A)
private val DarkBorder = Color(0xFF292A2B)
private val DarkMuted = Color(0xFF92918E)
private val LightBackground = Color(0xFFF4F2ED)
private val LightSurface = Color(0xFFFFFFFF)
private val LightRaised = Color(0xFFF0EDE7)
private val LightInk = Color(0xFF191817)
private val LightMuted = Color(0xFF77736D)

@Composable
fun LumenApp(viewModel: LumenViewModel, activity: Activity, isFirstLaunch: Boolean) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val screenLight by viewModel.isScreenLight.collectAsStateWithLifecycle()
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val isDark = when (state.preferences.theme) {
        ThemeChoice.DARK -> true
        ThemeChoice.LIGHT -> false
        ThemeChoice.SYSTEM -> systemDark
    }
    val colors = if (isDark) darkColorScheme(
        primary = Amber,
        secondary = WarmWhite,
        background = DarkBackground,
        surface = DarkSurface,
        surfaceVariant = DarkRaised,
        onPrimary = Color(0xFF211506),
        onBackground = Color(0xFFF4F0E8),
        onSurface = Color(0xFFF4F0E8),
        onSurfaceVariant = Color(0xFFD8D4CC),
        outline = DarkBorder,
    ) else lightColorScheme(
        primary = Color(0xFF9A5A00),
        secondary = Color(0xFF755015),
        background = LightBackground,
        surface = LightSurface,
        surfaceVariant = LightRaised,
        onPrimary = Color.White,
        onBackground = LightInk,
        onSurface = LightInk,
        onSurfaceVariant = LightInk,
        outline = Color(0xFFD6D1C8),
    )

    MaterialTheme(colorScheme = colors) {
        SideEffect {
            activity.window.statusBarColor = (if (isDark) DarkBackground else LightBackground).toArgb()
            activity.window.navigationBarColor =
                (if (isDark) MaterialTheme.colorScheme.surface else LightBackground).toArgb()
            WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .isAppearanceLightStatusBars = !isDark
            WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .isAppearanceLightNavigationBars = !isDark
        }
        var showIntro by rememberSaveable { mutableStateOf(isFirstLaunch) }
        LaunchedEffect(state.preferencesLoaded, state.preferences.startupAnimation) {
            if (state.preferencesLoaded && showIntro) {
                if (state.preferences.startupAnimation) delay(1_050)
                showIntro = false
            }
        }

        DisposableEffect(activity, screenLight) {
            val window = activity.window
            val previousBrightness = window.attributes.screenBrightness
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            if (screenLight) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            onDispose {
                if (screenLight) {
                    window.attributes = window.attributes.apply {
                        screenBrightness = previousBrightness
                    }
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    WindowCompat.setDecorFitsSystemWindows(window, true)
                }
            }
        }

        BackHandler(enabled = screenLight) { viewModel.closeScreenLight() }
        if (!state.preferencesLoaded || showIntro) {
            LumenSplash()
        } else if (screenLight) {
            ScreenLightPage(
                color = state.preferences.screenColor,
                brightness = state.preferences.screenBrightness,
                onColor = viewModel::setScreenColor,
                onBrightness = viewModel::setScreenBrightness,
                onClose = viewModel::closeScreenLight,
            )
        } else {
            LumenScaffold(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun LumenSplash() {
    val transition = rememberInfiniteTransition(label = "splash-light")
    val glow by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow",
    )
    var wordmarkVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(300)
        wordmarkVisible = true
    }
    Box(
        Modifier.fillMaxSize().background(DarkBackground),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Amber.copy(alpha = glow * 0.32f), Color.Transparent),
                        ),
                    )
                    drawCircle(
                        color = Amber.copy(alpha = glow),
                        radius = size.minDimension * 0.43f,
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                }
                Icon(
                    Icons.Filled.LightMode,
                    contentDescription = "LUMEN",
                    tint = Amber.copy(alpha = glow),
                    modifier = Modifier.size(52.dp),
                )
            }
            AnimatedVisibility(
                visible = wordmarkVisible,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 3 },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "L U M E N",
                        color = Color(0xFFFFF8E8),
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 4.sp,
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(
                        "LIGHT WHEN YOU NEED IT.",
                        color = DarkMuted,
                        fontSize = 10.sp,
                        letterSpacing = 2.2.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun LumenScaffold(state: LumenUiState, viewModel: LumenViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHost = remember { androidx.compose.material3.SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val pendingAction = remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (cameraGranted) {
            viewModel.refreshHardware()
            pendingAction.value?.invoke()
        } else {
            coroutineScope.launch {
                snackbarHost.showSnackbar("Camera access is required to control the physical flashlight.")
            }
        }
        pendingAction.value = null
    }
    val requestTorchAccess: (() -> Unit) -> Unit = { action ->
        if (pendingAction.value == null) {
            val cameraGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (state.torch.hasFlash) {
                val permissions = buildList {
                    if (!cameraGranted) add(Manifest.permission.CAMERA)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) add(Manifest.permission.POST_NOTIFICATIONS)
                }.toTypedArray()
                if (permissions.isEmpty()) {
                    action()
                } else {
                    pendingAction.value = action
                    permissionLauncher.launch(permissions)
                }
            } else {
                pendingAction.value = null
            }
        }
    }

    LaunchedEffect(state.torch.error) {
        val message = state.torch.error?.messageForHumans()
        if (message != null) snackbarHost.showSnackbar(message)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHost) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            LumenNavigationBar(
                selected = state.section,
                onSelect = viewModel::selectSection,
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        ),
                    ),
                ),
        ) {
            Crossfade(targetState = state.section, label = "section") { section ->
                when (section) {
                    AppSection.FLASHLIGHT -> FlashlightPage(
                        state = state,
                        onToggle = {
                            if (state.torch.isOn) {
                                feedback(view, state.preferences.hapticsEnabled, state.preferences.soundsEnabled)
                                viewModel.setTorchEnabled(false)
                            } else {
                                requestTorchAccess {
                                    feedback(view, state.preferences.hapticsEnabled, state.preferences.soundsEnabled)
                                    viewModel.setTorchEnabled(true)
                                }
                            }
                        },
                        onBrightness = viewModel::updateBrightness,
                        onBrightnessFinished = viewModel::saveBrightness,
                        onOpenModes = { viewModel.selectSection(AppSection.MODES) },
                    )
                    AppSection.MODES -> ModesPage(
                        state = state,
                        onStrobe = {
                            if (state.signalMode == SignalMode.STROBE) viewModel.stopPattern()
                            else requestTorchAccess {
                                feedback(view, state.preferences.hapticsEnabled, state.preferences.soundsEnabled)
                                viewModel.startStrobe()
                            }
                        },
                        onSos = {
                            if (state.signalMode == SignalMode.SOS) viewModel.stopPattern()
                            else requestTorchAccess {
                                feedback(view, state.preferences.hapticsEnabled, state.preferences.soundsEnabled)
                                viewModel.startSos()
                            }
                        },
                        onFrequency = viewModel::setStrobeFrequency,
                        onScreenLight = viewModel::openScreenLight,
                    )
                    AppSection.PRESETS -> PresetsPage(
                        presets = state.preferences.presets,
                        onSave = viewModel::savePreset,
                        onApply = viewModel::applyPreset,
                        onDelete = viewModel::deletePreset,
                    )
                    AppSection.SETTINGS -> SettingsPage(
                        state = state,
                        onRequestCamera = {
                            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                        },
                        onTheme = viewModel::setTheme,
                        onHaptics = viewModel::setHaptics,
                        onSounds = viewModel::setSounds,
                        onRememberBrightness = viewModel::setRememberBrightness,
                        onDefaultBrightness = viewModel::setDefaultBrightness,
                        onStartupAnimation = viewModel::setStartupAnimation,
                        onBatteryWarning = viewModel::setBatteryWarning,
                    )
                }
            }
        }
    }
}

@Composable
private fun LumenNavigationBar(selected: AppSection, onSelect: (AppSection) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
    ) {
        AppSection.entries.forEach { section ->
            val icon = when (section) {
                AppSection.FLASHLIGHT -> Icons.Filled.LightMode
                AppSection.MODES -> Icons.Filled.Speed
                AppSection.PRESETS -> Icons.Filled.Favorite
                AppSection.SETTINGS -> Icons.Filled.Settings
            }
            NavigationBarItem(
                selected = selected == section,
                onClick = { onSelect(section) },
                icon = { Icon(icon, contentDescription = section.label) },
                label = { Text(section.label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Amber,
                    selectedTextColor = Amber,
                    indicatorColor = Amber.copy(alpha = 0.12f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                ),
            )
        }
    }
}

@Composable
private fun FlashlightPage(
    state: LumenUiState,
    onToggle: () -> Unit,
    onBrightness: (Int) -> Unit,
    onBrightnessFinished: (Int) -> Unit,
    onOpenModes: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var battery by remember { mutableIntStateOf(0) }
    LaunchedEffect(context, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            battery = readBatteryPercent(context)
            while (true) {
                delay(60_000)
                battery = readBatteryPercent(context)
            }
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Header(state.torch.isOn, battery)
        Spacer(Modifier.height(13.dp))
        if (state.preferences.batteryWarning && battery in 0..15) {
            InfoBanner("LOW BATTERY", "Battery is at $battery%. Use the light only as long as needed.", warning = true)
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (state.torch.isOn) "Your light is on." else "Light, on your terms.",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.5).sp,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            if (state.torch.isOn) "A steady beam, ready when you are." else "A little clarity goes a long way.",
            color = muted(),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(8.dp))
        TorchControl(
            isOn = state.torch.isOn,
            isAvailable = state.torch.hasFlash,
            brightness = if (state.torch.supportsStrength) state.currentBrightnessPercent else 100,
            onClick = onToggle,
        )
        Text(
            if (state.torch.isOn) {
                "ON · SESSION ${formatSessionDuration(state.sessionSeconds)}"
            } else {
                "TAP TO ILLUMINATE"
            },
            color = if (state.torch.isOn) Amber else muted(),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        SurfaceCard {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("BRIGHTNESS", style = MaterialTheme.typography.labelSmall, color = muted(), letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                if (state.torch.supportsStrength) "${state.currentBrightnessPercent}" else "100",
                                fontSize = 30.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text("%", color = Amber, fontSize = 15.sp, modifier = Modifier.padding(start = 3.dp, bottom = 3.dp))
                        }
                    }
                    Text(
                        if (state.torch.supportsStrength) "VARIABLE OUTPUT" else "FIXED OUTPUT",
                        color = if (state.torch.supportsStrength) Amber else muted(),
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                    )
                }
                Slider(
                    value = (if (state.torch.supportsStrength) state.brightnessPercent else 100).toFloat(),
                    onValueChange = { onBrightness(it.toInt()) },
                    onValueChangeFinished = {
                        onBrightnessFinished(state.brightnessOverride ?: state.brightnessPercent)
                    },
                    valueRange = 1f..100f,
                    steps = 98,
                    enabled = state.torch.supportsStrength,
                    colors = SliderDefaults.colors(
                        thumbColor = Amber,
                        activeTrackColor = Amber,
                        inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        disabledActiveTrackColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.height(42.dp).semantics {
                        contentDescription = if (state.torch.supportsStrength) {
                            "Flashlight brightness"
                        } else {
                            "Brightness adjustment unavailable on this device"
                        }
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (state.torch.supportsStrength) "LOW" else "HARDWARE DOES NOT SUPPORT DIMMING",
                        fontSize = 9.sp,
                        color = muted(),
                        letterSpacing = 0.8.sp,
                    )
                    if (state.torch.supportsStrength) {
                        Text("MAX", fontSize = 9.sp, color = muted(), letterSpacing = 0.8.sp)
                    }
                }
            }
        }
        if (!state.torch.hasFlash) {
            Spacer(Modifier.height(14.dp))
            InfoBanner(
                "NO FLASH HARDWARE",
                "This device has no camera flash. Screen Light in Modes is available instead.",
            )
        } else if (!state.torch.supportsStrength) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Brightness control depends on your phone's LED hardware. This device provides fixed output; the slider won't simulate dimming.",
                color = muted(),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                title = "SESSIONS",
                value = state.preferences.activationCount.toString(),
                detail = "total activations",
                icon = Icons.Filled.BatteryFull,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = "LIGHT TIME",
                value = formatDuration(state.preferences.usageSeconds + state.sessionSeconds),
                detail = "approx. total",
                icon = Icons.Filled.Timer,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Usage is estimated on this device.",
            color = muted(),
            fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        CompactAction(
            title = "Explore light modes",
            subtitle = "Strobe, SOS & screen light",
            icon = Icons.Filled.Speed,
            onClick = onOpenModes,
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Header(isOn: Boolean, battery: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 15.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("L U M E N", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
            Text("PERSONAL LIGHTING", color = muted(), fontSize = 8.sp, letterSpacing = 1.8.sp)
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isOn) Amber.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Filled.BatteryFull,
                    contentDescription = "Battery level",
                    tint = if (battery in 0..15) Color(0xFFFF6B5E) else Amber,
                    modifier = Modifier.size(15.dp),
                )
                Text(if (battery in 0..100) "$battery%" else "--", fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun TorchControl(
    isOn: Boolean,
    isAvailable: Boolean,
    brightness: Int,
    onClick: () -> Unit,
) {
    val glow by animateFloatAsState(
        targetValue = if (isOn) 1f else 0f,
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "torch-glow",
    )
    val size by animateFloatAsState(
        targetValue = if (isOn) 1.035f else 1f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "torch-scale",
    )
    Box(
        Modifier.fillMaxWidth().height(278.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(270.dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Amber.copy(alpha = glow * 0.22f),
                    0.44f to Amber.copy(alpha = glow * 0.065f),
                    1f to Color.Transparent,
                ),
            )
            drawCircle(
                color = Amber.copy(alpha = 0.04f + glow * 0.2f),
                radius = size.minDimension * 0.37f,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Amber.copy(alpha = glow * 0.08f),
                radius = size.minDimension * 0.29f,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Box(
            Modifier
                .size(184.dp)
                .scale(size)
                .shadow(if (isOn) 30.dp else 0.dp, CircleShape, ambientColor = Amber, spotColor = Amber)
                .clip(CircleShape)
                .background(
                    if (isOn) {
                        Brush.verticalGradient(listOf(Color(0xFFFFDA92), Color(0xFFFFBD52)))
                    } else {
                        Brush.verticalGradient(listOf(DarkRaised, Color(0xFF111213)))
                    },
                )
                .border(1.dp, if (isOn) Color.White.copy(alpha = 0.48f) else DarkBorder, CircleShape)
                .clickable(
                    enabled = isAvailable,
                    role = Role.Button,
                    onClickLabel = if (isOn) "Turn flashlight off" else "Turn flashlight on",
                    onClick = onClick,
                )
                .semantics {
                    contentDescription = if (!isAvailable) {
                        "Flashlight unavailable"
                    } else if (isOn) {
                        "Flashlight on, brightness $brightness percent. Double tap to turn off."
                    } else {
                        "Flashlight off. Double tap to turn on."
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (isOn) Color(0xFF32200A) else Amber,
                    modifier = Modifier.size(42.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isOn) "ON" else "OFF",
                    color = if (isOn) Color(0xFF32200A) else MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp,
                )
            }
        }
    }
}

@Composable
private fun ModesPage(
    state: LumenUiState,
    onStrobe: () -> Unit,
    onSos: () -> Unit,
    onFrequency: (Int) -> Unit,
    onScreenLight: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        SectionHeader("LIGHT MODES", "The right signal for the moment.")
        Spacer(Modifier.height(15.dp))
        ModeCard(
            title = "STROBE",
            subtitle = if (state.signalMode == SignalMode.STROBE) {
                "SIGNAL ACTIVE · ${state.preferences.strobeFrequency} HZ"
            } else {
                "Rapid pulses at your chosen speed"
            },
            active = state.signalMode == SignalMode.STROBE,
            icon = Icons.Filled.Speed,
            buttonText = if (state.signalMode == SignalMode.STROBE) "STOP STROBE" else "START STROBE",
            onClick = onStrobe,
        ) {
            Text("FREQUENCY", color = muted(), fontSize = 9.sp, letterSpacing = 1.3.sp)
            Spacer(Modifier.height(4.dp))
            Slider(
                value = state.preferences.strobeFrequency.toFloat(),
                onValueChange = { onFrequency(it.toInt()) },
                valueRange = 1f..12f,
                steps = 10,
                colors = SliderDefaults.colors(thumbColor = Amber, activeTrackColor = Amber),
                modifier = Modifier.height(36.dp).semantics {
                    contentDescription = "Strobe frequency, ${state.preferences.strobeFrequency} hertz"
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("SLOW" to 2, "MED" to 4, "FAST" to 8).forEach { (label, hz) ->
                    val selected = state.preferences.strobeFrequency == hz
                    Text(
                        "$label  ${hz}Hz",
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onFrequency(hz) }
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        color = if (selected) Amber else muted(),
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(13.dp))
        ModeCard(
            title = "SOS SIGNAL",
            subtitle = "International Morse code · repeating",
            active = state.signalMode == SignalMode.SOS,
            icon = Icons.Filled.LightMode,
            buttonText = if (state.signalMode == SignalMode.SOS) "STOP SOS" else "SEND SOS",
            onClick = onSos,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("···", color = Amber, fontSize = 22.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.width(1.dp).height(18.dp).background(DarkBorder))
                Spacer(Modifier.width(10.dp))
                Text("− − −", color = Amber, fontSize = 19.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.width(1.dp).height(18.dp).background(DarkBorder))
                Spacer(Modifier.width(10.dp))
                Text("···", color = Amber, fontSize = 22.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(13.dp))
        SurfaceCard(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onScreenLight),
        ) {
            Row(
                Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Amber.copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = Amber)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text("SCREEN LIGHT", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.8.sp)
                    Text("Full-screen, adjustable color & intensity", color = muted(), fontSize = 10.sp)
                }
                Text("OPEN  ›", color = Amber, fontSize = 10.sp, letterSpacing = 0.8.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        InfoBanner(
            "HARDWARE FIRST",
            if (state.torch.hasFlash) {
                "Strobe and SOS use your device's LED. They stop when you leave this section."
            } else {
                "This device has no camera flash. Screen Light is still available."
            },
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    buttonText: String,
    onClick: () -> Unit,
    extra: @Composable () -> Unit,
) {
    SurfaceCard(
        modifier = Modifier.fillMaxWidth().border(
            width = if (active) 1.dp else 0.dp,
            color = if (active) Amber.copy(alpha = 0.55f) else Color.Transparent,
            shape = RoundedCornerShape(22.dp),
        ),
    ) {
        Column(Modifier.padding(horizontal = 17.dp, vertical = 17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = if (active) Amber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = Amber, modifier = Modifier.size(20.dp))
                    }
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp)
                    Text(subtitle, fontSize = 10.sp, color = muted())
                }
                if (active) {
                    Box(Modifier.size(8.dp).background(Amber, CircleShape))
                }
            }
            Spacer(Modifier.height(12.dp))
            extra()
            Spacer(Modifier.height(13.dp))
            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (active) DarkRaised else Amber,
                    contentColor = if (active) Amber else Color(0xFF211506),
                ),
            ) {
                Text(buttonText, fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PresetsPage(
    presets: List<LumenPreset>,
    onSave: (String) -> Unit,
    onApply: (LumenPreset) -> Unit,
    onDelete: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        SectionHeader("YOUR PRESETS", "A favorite setup, one tap away.")
        Spacer(Modifier.height(15.dp))
        SurfaceCard {
            Column(Modifier.padding(17.dp)) {
                Text("SAVE THIS SETUP", color = muted(), fontSize = 9.sp, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(32) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Preset name", fontSize = 13.sp) },
                        shape = RoundedCornerShape(13.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        label = null,
                    )
                    Spacer(Modifier.width(9.dp))
                    IconButton(
                        onClick = {
                            onSave(name)
                            name = ""
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.size(48.dp).background(Amber.copy(alpha = 0.15f), RoundedCornerShape(14.dp)),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Save preset", tint = Amber)
                    }
                }
                Text(
                    "Stores brightness, screen-light color, and strobe speed.",
                    color = muted(),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (presets.isEmpty()) {
            SurfaceCard {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 30.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = Amber.copy(alpha = 0.7f))
                    Spacer(Modifier.height(9.dp))
                    Text("No presets yet", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Save a setup above and it will be waiting here.",
                        color = muted(),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            presets.forEach { preset ->
                PresetCard(preset, onApply, onDelete)
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PresetCard(
    preset: LumenPreset,
    onApply: (LumenPreset) -> Unit,
    onDelete: (String) -> Unit,
) {
    SurfaceCard {
        Row(
            Modifier.fillMaxWidth().clickable { onApply(preset) }.padding(start = 16.dp, end = 5.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Amber.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = Amber, modifier = Modifier.size(18.dp))
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(preset.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    "${preset.brightnessPercent}% · ${preset.screenColor.replace('_', ' ').lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }} · ${preset.strobeFrequency} Hz",
                    color = muted(),
                    fontSize = 10.sp,
                )
            }
            IconButton(onClick = { onDelete(preset.name) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${preset.name}", tint = muted(), modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun SettingsPage(
    state: LumenUiState,
    onRequestCamera: () -> Unit,
    onTheme: (ThemeChoice) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onSounds: (Boolean) -> Unit,
    onRememberBrightness: (Boolean) -> Unit,
    onDefaultBrightness: (Int) -> Unit,
    onStartupAnimation: (Boolean) -> Unit,
    onBatteryWarning: (Boolean) -> Unit,
) {
    var dialog by remember { mutableStateOf<String?>(null) }
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showDiagnostics) { showDiagnostics = false }
    if (showDiagnostics) {
        DiagnosticsPage(
            state = state,
            onBack = { showDiagnostics = false },
            onRequestCamera = onRequestCamera,
        )
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        SectionHeader("SETTINGS", "Make LUMEN yours.")
        Spacer(Modifier.height(16.dp))
        SettingsGroup("APPEARANCE") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = Amber, modifier = Modifier.size(19.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Theme", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Dark is easiest on AMOLED displays", fontSize = 10.sp, color = muted())
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(13.dp)).padding(4.dp),
                ) {
                    ThemeChoice.entries.forEach { theme ->
                        val selected = theme == state.preferences.theme
                        Text(
                            theme.label,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Amber.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable { onTheme(theme) }
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(vertical = 9.dp),
                            color = if (selected) Amber else muted(),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SettingsGroup("LIGHT BEHAVIOR") {
            SettingToggle(
                "Haptic feedback",
                "A subtle touch when you toggle the light",
                state.preferences.hapticsEnabled,
                onHaptics,
                Icons.Filled.Brightness6,
            )
            SettingDivider()
            SettingToggle(
                "Sound effects",
                "Use the system click sound",
                state.preferences.soundsEnabled,
                onSounds,
                Icons.Filled.LightMode,
            )
            SettingDivider()
            SettingToggle(
                "Remember brightness",
                "Restore your last selected level",
                state.preferences.rememberBrightness,
                onRememberBrightness,
                Icons.Filled.Brightness6,
            )
            if (!state.preferences.rememberBrightness) {
                var defaultBrightness by rememberSaveable {
                    mutableIntStateOf(state.preferences.defaultBrightness)
                }
                LaunchedEffect(state.preferences.defaultBrightness) {
                    defaultBrightness = state.preferences.defaultBrightness
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("DEFAULT BRIGHTNESS", color = muted(), fontSize = 9.sp, letterSpacing = 1.sp)
                        Text("$defaultBrightness%", color = Amber, fontSize = 11.sp)
                    }
                    Slider(
                        value = defaultBrightness.toFloat(),
                        onValueChange = { defaultBrightness = it.toInt() },
                        onValueChangeFinished = { onDefaultBrightness(defaultBrightness) },
                        valueRange = 1f..100f,
                        steps = 98,
                        colors = SliderDefaults.colors(thumbColor = Amber, activeTrackColor = Amber),
                        modifier = Modifier.height(39.dp).semantics {
                            contentDescription = "Default flashlight brightness"
                        },
                    )
                }
            }
            SettingDivider()
            SettingToggle(
                "Startup animation",
                "Show the LUMEN light-up on launch",
                state.preferences.startupAnimation,
                onStartupAnimation,
                Icons.Filled.LightMode,
            )
            SettingDivider()
            SettingToggle(
                "Battery warning",
                "Warn when your battery is at 15% or lower",
                state.preferences.batteryWarning,
                onBatteryWarning,
                Icons.Filled.BatteryFull,
            )
        }
        Spacer(Modifier.height(14.dp))
        SettingsGroup("ABOUT") {
            SettingLink("About LUMEN", "Version ${com.lumen.flashlight.BuildConfig.VERSION_NAME}", Icons.Filled.Info) {
                dialog = "About LUMEN"
            }
            SettingDivider()
            SettingLink("Privacy", "No account, analytics, or camera preview", Icons.Filled.Info) {
                dialog = "Privacy"
            }
            SettingDivider()
            SettingLink("Permissions", "Camera is used only for the LED flashlight", Icons.Filled.BatteryFull) {
                dialog = "Permissions"
            }
            SettingDivider()
            SettingLink(
                "Hardware diagnostics",
                "Device details and Camera2 torch capabilities",
                Icons.Filled.Settings,
            ) {
                showDiagnostics = true
            }
        }
        Spacer(Modifier.height(20.dp))
    }
    dialog?.let { topic ->
        val text = when (topic) {
            "About LUMEN" -> "LUMEN  ${com.lumen.flashlight.BuildConfig.VERSION_NAME}\n\nA quiet, dependable light for the moments you need it."
            "Privacy" -> "LUMEN stores settings, presets, and approximate usage statistics locally on this device. It does not record camera images or send personal data to a server."
            else -> "Camera permission is needed by Android's Camera2 torch API to control the physical LED. Notification permission enables the persistent flashlight control. No camera preview is opened."
        }
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(topic) },
            text = { Text(text, color = muted()) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("DONE") } },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun DiagnosticsPage(
    state: LumenUiState,
    onBack: () -> Unit,
    onRequestCamera: () -> Unit,
) {
    val context = LocalContext.current
    val cameraPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Filled.ArrowBack,
                    contentDescription = "Back to settings",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(Modifier.padding(start = 4.dp)) {
                Text(
                    "DEVICE DIAGNOSTICS",
                    color = Amber,
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Hardware status", fontSize = 22.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(12.dp))
        SettingsGroup("DEVICE") {
            DiagnosticRow("Manufacturer", Build.MANUFACTURER.orUnknown())
            SettingDivider()
            DiagnosticRow("Model", Build.MODEL.orUnknown())
            SettingDivider()
            DiagnosticRow(
                "Android version",
                "${Build.VERSION.RELEASE.orUnknown()} (API ${Build.VERSION.SDK_INT})",
            )
        }
        Spacer(Modifier.height(14.dp))
        SettingsGroup("CAMERA2 TORCH") {
            DiagnosticRow("Camera permission", if (cameraPermission) "Granted" else "Not granted")
            SettingDivider()
            DiagnosticRow(
                "Flash availability",
                when {
                    !cameraPermission -> if (state.torch.hasFlash) {
                        "Device advertises a camera flash; permission needed to inspect"
                    } else {
                        "Not detected"
                    }
                    state.torch.hasFlash && state.torch.error == null -> "Available"
                    state.torch.hasFlash -> "Advertised; currently unavailable"
                    else -> "Not available on this device"
                },
            )
            SettingDivider()
            DiagnosticRow(
                "Maximum torch strength",
                when {
                    !cameraPermission -> "Grant camera access to inspect"
                    !state.torch.hasFlash -> "Not available"
                    state.torch.strengthInfoAvailable -> state.torch.maxStrength.toString()
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> "Not reported by Android before API 33"
                    else -> "Not reported by this device"
                },
            )
            SettingDivider()
            DiagnosticRow(
                "Adjustable LED brightness",
                when {
                    !cameraPermission -> "Unknown — grant camera access"
                    !state.torch.hasFlash -> "Unavailable"
                    state.torch.supportsStrength -> "Available"
                    state.torch.strengthInfoAvailable -> "Unavailable — fixed output"
                    else -> "Not reported by this device"
                },
            )
            SettingDivider()
            DiagnosticRow(
                "Current flashlight state",
                if (state.torch.isOn) "ON" else "OFF",
                highlight = state.torch.isOn,
            )
        }
        if (!cameraPermission && state.torch.hasFlash) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRequestCamera,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber),
            ) {
                Text("GRANT CAMERA ACCESS TO INSPECT", color = Color(0xFF211506), fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        InfoBanner(
            "HARDWARE-REPORTED",
            "Strength is read from Camera2 characteristics. The Android version alone does not determine LED dimming support.",
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = muted(), fontSize = 11.sp, modifier = Modifier.weight(0.9f))
        Text(
            value,
            color = if (highlight) Amber else MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f),
        )
    }
}

private fun String?.orUnknown(): String =
    this?.takeIf { it.isNotBlank() } ?: "Unknown"

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, color = muted(), fontSize = 9.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(start = 3.dp, bottom = 8.dp))
        SurfaceCard { content() }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Amber, modifier = Modifier.size(19.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 9.sp, color = muted())
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.82f),
        )
    }
}

@Composable
private fun SettingLink(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Amber, modifier = Modifier.size(19.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 9.sp, color = muted())
        }
        Text("›", color = muted(), fontSize = 22.sp)
    }
}

@Composable
private fun SettingDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = 47.dp, end = 15.dp).height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
    )
}

@Composable
private fun ScreenLightPage(
    color: ScreenLightColor,
    brightness: Float,
    onColor: (ScreenLightColor) -> Unit,
    onBrightness: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val background by animateColorAsState(Color(color.argb), tween(220), label = "screen-light-color")
    val view = LocalView.current
    var selectedBrightness by rememberSaveable { mutableFloatStateOf(brightness) }
    LaunchedEffect(brightness) {
        selectedBrightness = brightness
    }
    LaunchedEffect(selectedBrightness) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        window.attributes = window.attributes.apply { screenBrightness = selectedBrightness }
    }
    Column(
        Modifier.fillMaxSize().background(background).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Exit screen light", tint = contrast(background))
            }
            Text(
                "SCREEN LIGHT",
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = contrast(background),
                fontSize = 12.sp,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.size(48.dp))
        }
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.Filled.LightMode,
            contentDescription = null,
            tint = contrast(background).copy(alpha = 0.55f),
            modifier = Modifier.size(42.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(color.label.uppercase(), color = contrast(background), fontSize = 12.sp, letterSpacing = 2.sp)
        Spacer(Modifier.weight(1f))
        Surface(
            color = contrast(background).copy(alpha = 0.1f),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp),
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("COLOR", color = contrast(background).copy(alpha = 0.62f), fontSize = 9.sp, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ScreenLightColor.entries.forEach { option ->
                        val selected = option == color
                        Box(
                        Modifier
                            .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(option.argb))
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) contrast(background) else contrast(background).copy(alpha = 0.4f),
                                    CircleShape,
                                )
                                .clickable(role = Role.RadioButton) { onColor(option) }
                                .semantics {
                                    contentDescription = "${option.label} screen light color"
                                    selected = selected
                                },
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("INTENSITY", color = contrast(background).copy(alpha = 0.62f), fontSize = 9.sp, letterSpacing = 1.4.sp)
                    Text("${(selectedBrightness * 100).toInt()}%", color = contrast(background), fontSize = 11.sp)
                }
                Slider(
                    value = selectedBrightness,
                    onValueChange = { selectedBrightness = it },
                    onValueChangeFinished = { onBrightness(selectedBrightness) },
                    valueRange = 0.1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = contrast(background),
                        activeTrackColor = contrast(background),
                        inactiveTrackColor = contrast(background).copy(alpha = 0.24f),
                    ),
                    modifier = Modifier.semantics { contentDescription = "Screen light intensity" },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(eyebrow: String, title: String) {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp)) {
        Text(eyebrow, color = Amber, fontSize = 9.sp, letterSpacing = 2.1.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 23.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.4).sp)
    }
}

@Composable
private fun InfoBanner(title: String, body: String, warning: Boolean = false) {
    val accent = if (warning) Color(0xFFFF8B72) else Amber
    SurfaceCard {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.padding(top = 4.dp).size(7.dp).background(accent, CircleShape))
            Column(Modifier.padding(start = 10.dp)) {
                Text(title, color = accent, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp)
                Spacer(Modifier.height(3.dp))
                Text(body, color = muted(), fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun SurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.26f),
        ),
    ) {
        content()
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    SurfaceCard(modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Amber, modifier = Modifier.size(14.dp))
                Text(title, color = muted(), fontSize = 8.sp, letterSpacing = 1.1.sp, modifier = Modifier.padding(start = 6.dp))
            }
            Spacer(Modifier.height(7.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(detail, color = muted(), fontSize = 9.sp)
        }
    }
}

@Composable
private fun CompactAction(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    SurfaceCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Amber, modifier = Modifier.size(19.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, fontSize = 9.sp, color = muted())
            }
            Text("›", color = muted(), fontSize = 22.sp)
        }
    }
}

private fun feedback(view: View, haptics: Boolean, sounds: Boolean) {
    if (haptics) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    if (sounds) {
        val audio = view.context.getSystemService(AudioManager::class.java)
        audio.playSoundEffect(AudioManager.FX_KEY_CLICK)
    }
}

@Composable
private fun muted(): Color =
    if (MaterialTheme.colorScheme.background == DarkBackground) DarkMuted else LightMuted

@Composable
private fun readBatteryPercent(context: Context): Int {
    val battery = context.getSystemService(BatteryManager::class.java)
        .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return battery.takeIf { it in 0..100 } ?: -1
}

private fun contrast(background: Color): Color {
    val luminance = (0.2126f * background.red + 0.7152f * background.green + 0.0722f * background.blue)
    return if (luminance > 0.55f) Color(0xFF22201D) else Color.White
}

private fun TorchError.messageForHumans(): String = when (this) {
    TorchError.CAMERA_PERMISSION -> "Allow Camera access in Settings to use the physical flashlight."
    TorchError.CAMERA_BUSY -> "The camera flash is busy. Close any app using the camera and try again."
    TorchError.CAMERA_UNAVAILABLE -> "The flashlight is unavailable on this device right now."
    TorchError.CAMERA_ACCESS -> "Android couldn't access the flashlight. Please try again."
}
