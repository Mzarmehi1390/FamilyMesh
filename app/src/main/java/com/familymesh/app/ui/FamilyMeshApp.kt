package com.familymesh.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.text.TextUtils
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSavedStateRegistryOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.app.mesh.MeshNotifications
import com.familymesh.app.mesh.MeshService
import com.familymesh.app.ui.chats.FamilyMeshChatsScreen
import com.familymesh.app.ui.lock.AppLockScreen
import com.familymesh.app.ui.messaging.FamilyMeshChatScreen
import com.familymesh.app.ui.onboarding.OnboardingScreen
import com.familymesh.app.ui.pairing.PairingScreen
import com.familymesh.app.ui.setup.SetupHelpScreen
import com.familymesh.app.ui.setup.SetupSettingsScreen
import com.familymesh.app.ui.welcome.WelcomeScreen
import com.familymesh.core.common.domain.AppLockRepository
import com.familymesh.core.common.domain.AppearanceSettings
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.neuRaised
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** The app: the chat list, one chat, invitations, and setup. */
@Composable
fun FamilyMeshApp() {
    val appearance: AppearanceSettings = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val language by appearance.observeLanguage()
        .collectAsState(initial = AppearanceSettings.LANGUAGE_FA)
    // The in-app language: a wrapped context and configuration whose locale is
    // the chosen one, so every screen reads its own resources through them and
    // the layout mirrors for Persian.
    val context = LocalContext.current
    val configuration = remember(language, context) {
        Configuration(context.resources.configuration).apply {
            setLocale(Locale(language))
        }
    }
    val localizedContext = remember(language, context) {
        context.createConfigurationContext(configuration)
    }
    val layoutDirection = remember(language) {
        if (TextUtils.getLayoutDirectionFromLocale(Locale(language)) ==
            View.LAYOUT_DIRECTION_RTL
        ) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    }
    // The wrapped context above is not the activity, and the platform derives
    // its owners from the context — so the real ones, read before the override,
    // are provided again, or rememberLauncherForActivityResult and friends lose
    // their host and the app crashes on launch. An owner that the platform did
    // not hand over is simply not overridden.
    val activity = LocalActivity.current
    val registryOwner = LocalActivityResultRegistryOwner.current
    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val savedStateOwner = LocalSavedStateRegistryOwner.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val provided = buildList<ProvidedValue<*>> {
        add(LocalContext provides localizedContext)
        add(LocalConfiguration provides configuration)
        add(LocalLayoutDirection provides layoutDirection)
        activity?.let { add(LocalActivity provides it) }
        registryOwner?.let { add(LocalActivityResultRegistryOwner provides it) }
        backDispatcherOwner?.let { add(LocalOnBackPressedDispatcherOwner provides it) }
        savedStateOwner?.let { add(LocalSavedStateRegistryOwner provides it) }
        lifecycleOwner?.let { add(LocalLifecycleOwner provides it) }
    }
    CompositionLocalProvider(*provided.toTypedArray()) {
        AppContent(onWelcomeDone = { coroutineScope.launch { appearance.setWelcomeDone() } })
    }
}

@Composable
private fun AppContent(onWelcomeDone: () -> Unit) {
    val appearance: AppearanceSettings = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val welcomeDone by appearance.observeWelcomeDone().collectAsState(initial = null)
    val onboardingDone by appearance.observeOnboardingDone().collectAsState(initial = null)
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    // A first run with no family anywhere opens the guide instead of an empty
    // list; once a family exists, the chat list is the home screen again.
    var screen by remember { mutableStateOf<Screen?>(null) }
    // The guided onboarding runs once: after it finished (or the user left it
    // to join a family by invitation) the app opens on the chat list, even
    // before a family exists, and the + button reopens the ceremony. The
    // gate waits for the flag to load, so the first (still-empty) read does
    // not pin the guide open on every later launch.
    LaunchedEffect(families.isNotEmpty(), onboardingDone) {
        if (screen == null && onboardingDone != null) {
            screen = if (families.isNotEmpty() || onboardingDone == true) {
                Screen.CHATS
            } else {
                Screen.ONBOARDING
            }
        }
    }
    var chatFamilySpaceId by remember { mutableStateOf("") }
    var chatPeerDeviceKeyId by remember { mutableStateOf("") }
    // The screen the help screen returns to, so opening help from the guided
    // first run comes back to the guide instead of dropping the user into a
    // chat list they have not set up yet.
    var helpOpen by remember { mutableStateOf(false) }
    // Pairing is the same kind of overlay: opening it from onboarding or from
    // the setup list must not discard the screen underneath.
    var pairingOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val bluetoothPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        // A granted permission is enough to hold the foreground service type;
        // the radio itself starts inside the service.
        if (granted.values.any { it }) {
            runCatching { context.startForegroundService(Intent(context, MeshService::class.java)) }
        }
    }
    LaunchedEffect(Unit) {
        MeshNotifications.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // The Bluetooth permissions are asked on the first run, so the radio
        // works without the user finding a radio button first; the chat
        // screen asks again for anything that was refused here.
        val bluetoothNeeded = arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
        )
        val missing = bluetoothNeeded.filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            bluetoothPermission.launch(missing.toTypedArray())
        } else {
            runCatching { context.startForegroundService(Intent(context, MeshService::class.java)) }
        }
    }
    val appLockRepository: AppLockRepository = koinInject()
    val lockEnabled by appLockRepository.observeEnabled().collectAsState(initial = false)
    var unlocked by remember { mutableStateOf(false) }
    // The lock is a gate for the whole app, so leaving the app ends the
    // session: the next return asks for the PIN again (ADR 0033).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) unlocked = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    if (lockEnabled && !unlocked) {
        AppLockScreen(onUnlocked = { unlocked = true })
        return
    }
    // The welcome screen runs once: null means "never shown", false means "shown
    // but not finished", true means "finished". Any value that is not true
    // opens it, so a fresh install (null) does not skip straight to onboarding.
    if (welcomeDone != true) {
        WelcomeScreen(onDone = onWelcomeDone)
        return
    }
    Scaffold(
        bottomBar = {
            // An overlay owns the whole screen while it is open, including
            // the tab bar's job: it hides the bar, and any tab that still
            // fires closes the overlay first, so a tap never lands behind it.
            if (screen != Screen.CHAT && !helpOpen && !pairingOpen) {
                BottomTabs(
                    selected = screen ?: Screen.CHATS,
                    onSelect = {
                        helpOpen = false
                        pairingOpen = false
                        screen = it
                    },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    (
                        fadeIn(tween(160)) +
                            slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                initialOffsetY = { it / 16 },
                            )
                        ).togetherWith(fadeOut(tween(110)))
                },
                label = "screen",
            ) { current ->
                when (current) {
                    null -> Unit
                    Screen.CHATS -> FamilyMeshChatsScreen(
                        onOpenChat = { familySpaceId, peerDeviceKeyId ->
                            chatFamilySpaceId = familySpaceId
                            chatPeerDeviceKeyId = peerDeviceKeyId
                            screen = Screen.CHAT
                        },
                        onOpenPairing = { pairingOpen = true },
                        onOpenHelp = { helpOpen = true },
                    )
                    Screen.CHAT -> FamilyMeshChatScreen(
                        initialFamilySpaceId = chatFamilySpaceId,
                        initialPeerDeviceKeyId = chatPeerDeviceKeyId,
                        onBack = { screen = Screen.CHATS },
                    )
                    Screen.SETUP -> SetupSettingsScreen(
                        onBack = { screen = Screen.CHATS },
                        onOpenPairing = { pairingOpen = true },
                    )
                    Screen.ONBOARDING -> OnboardingScreen(
                        onDone = {
                            coroutineScope.launch { appearance.setOnboardingDone() }
                            screen = Screen.CHATS
                        },
                        onOpenHelp = { helpOpen = true },
                        onOpenPairing = {
                            // Leaving the guide to join by invitation is
                            // finishing the guide: it never runs again.
                            coroutineScope.launch { appearance.setOnboardingDone() }
                            pairingOpen = true
                        },
                    )
                }
            }
            // Help sits above whatever the user was doing, so closing it returns
            // to that exact screen — including the guided first run, whose step
            // lives inside its own composition and would otherwise be lost.
            if (helpOpen) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SetupHelpScreen(onBack = { helpOpen = false })
                }
            }
            if (pairingOpen) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    PairingScreen(onBack = { pairingOpen = false })
                }
            }
        }
    }
}

@Composable
private fun BottomTabs(selected: Screen, onSelect: (Screen) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // The background reaches the screen edge, so the gesture navigation
            // bar's area reads as part of the bar, not as a panel floating
            // above it; the raised panel starts above the inset.
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .neuRaised(shape = MaterialTheme.shapes.large, elevation = 6.dp)
            .padding(vertical = 4.dp),
    ) {
        TabItem(
            glyph = MeshIcons.Chats,
            label = stringResource(R.string.nav_chats),
            selected = selected == Screen.CHATS,
            onClick = { onSelect(Screen.CHATS) },
        )
        TabItem(
            glyph = MeshIcons.Settings,
            label = stringResource(R.string.nav_setup),
            selected = selected == Screen.SETUP,
            onClick = { onSelect(Screen.SETUP) },
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    glyph: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.92f
            selected -> 1.06f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tabScale",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "tabTint",
    )
    val chipColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "tabChip",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.small)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(chipColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = glyph, fontFamily = FontAwesomeSolid, fontSize = 15.sp, color = tint)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = tint,
        )
    }
}

private enum class Screen {
    CHATS,
    CHAT,
    SETUP,
    ONBOARDING,
}
