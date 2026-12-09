package com.familymesh.app.ui.chats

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.messaging.ChatSummary
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.designsystem.AvatarShape
import com.familymesh.core.designsystem.chatColors
import java.util.Date
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

/**
 * The chat list: every authenticated device of the chosen family, newest first.
 *
 * A row is a conversation, not a promise: it can show a message this device
 * still holds in its queue, and the peer's reachability is only the transport's
 * last-seen view.
 */
@Composable
fun FamilyMeshChatsScreen(
    onOpenChat: (familySpaceId: String, peerDeviceKeyId: String) -> Unit,
    onOpenInvitations: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val messagingRepository: MessagingRepository = koinInject()
    val colors = chatColors

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    var familySpaceId by remember { mutableStateOf("") }
    LaunchedEffect(families) {
        if (familySpaceId.isBlank() && families.isNotEmpty()) {
            familySpaceId = families.first().id
        } else if (families.none { it.id == familySpaceId }) {
            familySpaceId = families.firstOrNull()?.id.orEmpty()
        }
    }
    val devices by finalizationRepository
        .observeAuthenticatedDevices(familySpaceId)
        .collectAsState(initial = emptyList())
    val chats by messagingRepository
        .observeChats(familySpaceId)
        .collectAsState(initial = emptyList())

    val familyName = families.firstOrNull { it.id == familySpaceId }?.name
        ?: stringResource(R.string.chat_family)
    val rows = remember(devices, chats) {
        devices.map { device ->
            device to chats.firstOrNull { it.peerDeviceKeyId == device.deviceKeyId }
        }.sortedByDescending { it.second?.lastSentAtEpochMillis ?: 0L }
    }

    Scaffold(
        topBar = {
            ChatsTopBar(familyName = familyName, onOpenSetup = onOpenSetup)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenInvitations,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
            ) {
                Text("✚", fontSize = 22.sp)
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            if (families.isEmpty()) {
                EmptyChats()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    if (families.size > 1) {
                        item(key = "families") {
                            FamilyChips(
                                families = families.map { it.id to it.name },
                                selected = familySpaceId,
                                onSelect = { familySpaceId = it },
                            )
                        }
                    }
                    if (rows.isEmpty()) {
                        item(key = "empty") { EmptyChats() }
                    }
                    items(rows, key = { it.first.deviceKeyId }) { (device, chat) ->
                        ChatListRow(
                            title = familyName,
                            subtitle = chat?.let {
                                if (it.hasMessages) {
                                    previewOf(it)
                                } else {
                                    stringResource(R.string.chats_new_chat)
                                }
                            } ?: stringResource(R.string.chats_new_chat),
                            deviceKeyId = device.deviceKeyId,
                            chat = chat,
                            onClick = { onOpenChat(familySpaceId, device.deviceKeyId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun previewOf(chat: ChatSummary): String {
    val prefix = if (chat.lastOutgoing) {
        stringResource(R.string.chats_you)
    } else {
        ""
    }
    return prefix + (chat.lastBody ?: "")
}

@Composable
private fun ChatsTopBar(familyName: String, onOpenSetup: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = familyName,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSetup),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "⚙",
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FamilyChips(
    families: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        families.forEach { (id, name) ->
            val isSelected = id == selected
            Surface(
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shape = CircleShape,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(id) },
            ) {
                Text(
                    text = name,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun ChatListRow(
    title: String,
    subtitle: String,
    deviceKeyId: String,
    chat: ChatSummary?,
    onClick: () -> Unit,
) {
    val colors = chatColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(AvatarShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title.take(1),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = shortKey(deviceKeyId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.bubbleTextSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                chat?.lastDeliveryState?.let { state ->
                    if (chat.lastOutgoing) {
                        Text(
                            text = when (state) {
                                MessageDeliveryState.QUEUED -> "◷"
                                MessageDeliveryState.SENT -> "✓"
                                MessageDeliveryState.DELIVERED -> "✓✓"
                                MessageDeliveryState.FAILED -> "!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state == MessageDeliveryState.DELIVERED) {
                                colors.checkDelivered
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
        if ((chat?.queuedCount ?: 0) > 0) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
            ) {
                Text(
                    text = chat?.queuedCount.toString(),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun EmptyChats() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "✉",
                fontSize = 32.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.chats_empty),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.chats_empty_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun shortKey(value: String): String =
    if (value.length <= 12) value else value.take(12) + "…"
