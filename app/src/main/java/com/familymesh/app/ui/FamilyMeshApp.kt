package com.familymesh.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.app.ui.chats.FamilyMeshChatsScreen
import com.familymesh.app.ui.invitations.FamilyMeshInvitationsScreen
import com.familymesh.app.ui.lock.AppLockScreen
import com.familymesh.app.ui.messaging.FamilyMeshChatScreen
import com.familymesh.app.ui.setup.SetupHelpScreen
import com.familymesh.app.ui.setup.SetupSettingsScreen
import com.familymesh.app.mesh.MeshNotifications
import com.familymesh.app.mesh.MeshService
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.AppLockRepository
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.neuRaised
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.koin.compose.koinInject

/** The app: the chat list, one chat, invitations, and setup. */
@Composable
fun FamilyMeshApp() {
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    // A first run with no family anywhere opens the guide instead of an empty
    // list; once a family exists, the chat list is the home screen again.
    var screen by remember { mutableStateOf<Screen?>(null) }
    LaunchedEffect(families.isNotEmpty()) {
        if (screen == null) {
            screen = if (families.isEmpty()) Screen.HELP else Screen.CHATS
        }
    }
    var chatFamilySpaceId by remember { mutableStateOf("") }
    var chatPeerDeviceKeyId by remember { mutableStateOf("") }
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        MeshNotifications.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // The service needs Bluetooth permission to hold its foreground type.
        // Without it the chat screen still opens the radio itself, so the start
        // is skipped rather than refused by the system.
        val bluetoothGranted = context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        if (bluetoothGranted) {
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
    Scaffold(
        bottomBar = {
            if (screen != Screen.CHAT) {
                BottomTabs(selected = screen ?: Screen.CHATS, onSelect = { screen = it })
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            when (screen) {
                null -> Unit
                Screen.CHATS -> FamilyMeshChatsScreen(
                    onOpenChat = { familySpaceId, peerDeviceKeyId ->
                        chatFamilySpaceId = familySpaceId
                        chatPeerDeviceKeyId = peerDeviceKeyId
                        screen = Screen.CHAT
                    },
                    onOpenInvitations = { screen = Screen.INVITATIONS },
                    onOpenSetup = { screen = Screen.SETUP },
                    onOpenHelp = { screen = Screen.HELP },
                )
                Screen.CHAT -> FamilyMeshChatScreen(
                    initialFamilySpaceId = chatFamilySpaceId,
                    initialPeerDeviceKeyId = chatPeerDeviceKeyId,
                    onBack = { screen = Screen.CHATS },
                )
                Screen.INVITATIONS ->
                    FamilyMeshInvitationsScreen(onBack = { screen = Screen.CHATS })
                Screen.SETUP -> SetupSettingsScreen(onBack = { screen = Screen.CHATS })
                Screen.HELP -> SetupHelpScreen(onBack = { screen = Screen.CHATS })
            }
        }
    }
}

@Composable
private fun BottomTabs(selected: Screen, onSelect: (Screen) -> Unit) {
    Row(
        modifier = Modifier
            // Android 15 enforces edge-to-edge, so without this the gesture
            // navigation bar sits on top of the tabs. On older versions the
            // inset is zero and nothing changes.
            .navigationBarsPadding()
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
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
                glyph = MeshIcons.Invitations,
                label = stringResource(R.string.nav_invitations),
                selected = selected == Screen.INVITATIONS,
                onClick = { onSelect(Screen.INVITATIONS) },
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
    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = glyph, fontFamily = FontAwesomeSolid, fontSize = 15.sp, color = color)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = color,
        )
    }
}

private enum class Screen {
    CHATS,
    CHAT,
    INVITATIONS,
    SETUP,
    HELP,
}
