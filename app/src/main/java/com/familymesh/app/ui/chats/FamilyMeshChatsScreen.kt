package com.familymesh.app.ui.chats

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.app.ui.components.MeshTopBar
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.messaging.AttachmentCodec
import com.familymesh.core.common.domain.messaging.ChatSummary
import com.familymesh.core.common.domain.messaging.MessageAttachmentKind
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.designsystem.AvatarShape
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.designsystem.NeuSurface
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
    onOpenPairing: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val messagingRepository: MessagingRepository = koinInject()
    val context = LocalContext.current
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
    val newChatText = stringResource(R.string.chats_new_chat)
    val youText = stringResource(R.string.chats_you)
    val photoText = stringResource(R.string.chat_photo)
    val fileText = stringResource(R.string.chat_file)
    val searchHint = stringResource(R.string.chats_search_hint)
    val noMatchText = stringResource(R.string.chats_no_match)
    var query by remember { mutableStateOf("") }
    val rows = remember(devices, chats) {
        devices.map { device ->
            device to chats.firstOrNull { it.peerDeviceKeyId == device.deviceKeyId }
        }.sortedByDescending { it.second?.lastSentAtEpochMillis ?: 0L }
    }
    val visibleRows = remember(rows, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            rows
        } else {
            rows.filter { (device, chat) ->
                device.displayName.contains(needle, ignoreCase = true) ||
                    device.deviceKeyId.contains(needle, ignoreCase = true) ||
                    chat?.lastBody?.contains(needle, ignoreCase = true) == true
            }
        }
    }

    Scaffold(
        topBar = {
            // Settings lives in the bottom tab; the bar carries no gear, so
            // there is one way to reach it, not two.
            MeshTopBar(title = familyName)
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            if (families.isEmpty()) {
                EmptyChats(onStart = onOpenPairing, onHelp = onOpenHelp)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // The bottom room keeps the last row clear of the floating
                    // action button.
                    contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
                ) {
                    item(key = "search") {
                        ChatsSearchField(
                            query = query,
                            hint = searchHint,
                            onQueryChange = { query = it },
                        )
                    }
                    if (families.size > 1) {
                        item(key = "families") {
                            FamilyChips(
                                families = families.map { it.id to it.name },
                                selected = familySpaceId,
                                onSelect = { familySpaceId = it },
                            )
                        }
                    }
                    if (familySpaceId.isNotBlank()) {
                        item(key = "group") {
                            GroupRow(
                                title = familyName,
                                subtitle = stringResource(R.string.chats_group_sub),
                                onClick = { onOpenChat(familySpaceId, "") },
                            )
                        }
                    }
                    if (visibleRows.isEmpty()) {
                        item(key = "empty") {
                            if (query.isBlank()) EmptyChats(onStart = onOpenPairing, onHelp = onOpenHelp) else NoMatch(noMatchText)
                        }
                    }
                    items(visibleRows, key = { it.first.deviceKeyId }) { (device, chat) ->
                        val lastBody = chat?.lastBody
                        val attachmentLabel = lastBody?.let { body ->
                            if (body.startsWith(AttachmentCodec.PREFIX)) {
                                if (AttachmentCodec.decode(body)?.attachment?.kind ==
                                    MessageAttachmentKind.IMAGE
                                ) {
                                    photoText
                                } else {
                                    fileText
                                }
                            } else {
                                null
                            }
                        }
                        ChatListRow(
                            title = device.displayName.ifBlank { familyName },
                            subtitle = when {
                                lastBody == null -> newChatText
                                attachmentLabel != null ->
                                    (if (chat?.lastOutgoing == true) youText else "") + attachmentLabel
                                else ->
                                    (if (chat?.lastOutgoing == true) youText else "") + lastBody
                            },
                            time = timeLabel(context, chat?.lastSentAtEpochMillis),
                            deviceKeyId = device.deviceKeyId,
                            chat = chat,
                            onClick = { onOpenChat(familySpaceId, device.deviceKeyId) },
                        )
                    }
                }
            }
            // The new-invitation control sits low, just above the tab bar, the
            // way a chat app keeps its one main action under the thumb.
            if (families.isNotEmpty()) {
                ChatsFab(onClick = onOpenPairing)
            }
        }
    }
}

/** The floating action: a raised disc that sinks under the finger. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ChatsFab(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "chatsFabScale",
    )
    NeuSurface(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 4.dp)
            .size(56.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = CircleShape,
        elevation = 8.dp,
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MeshIcons.Plus,
                fontFamily = FontAwesomeSolid,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

/** The family conversation row: one message reaches every member. */
@Composable
private fun GroupRow(title: String, subtitle: String, onClick: () -> Unit) {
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
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MeshIcons.Users,
                fontFamily = FontAwesomeSolid,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChatsSearchField(query: String, hint: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        placeholder = { Text(hint, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
            Text(
                text = MeshIcons.Search,
                fontFamily = FontAwesomeSolid,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        singleLine = true,
        shape = CircleShape,
    )
}

@Composable
private fun NoMatch(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
    time: String,
    deviceKeyId: String,
    chat: ChatSummary?,
    onClick: () -> Unit,
) {
    val colors = chatColors
    NeuSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = 6.dp,
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    text = if (time.isEmpty()) shortKey(deviceKeyId) else shortKey(deviceKeyId) + " · " + time,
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
                        val deliveryLabel = stringResource(
                            when (state) {
                                MessageDeliveryState.QUEUED -> R.string.delivery_queued
                                MessageDeliveryState.SENT -> R.string.delivery_sent
                                MessageDeliveryState.DELIVERED -> R.string.delivery_delivered
                                MessageDeliveryState.READ -> R.string.delivery_read
                                MessageDeliveryState.FAILED -> R.string.delivery_failed
                            }
                        )
                        Text(
                            text = when (state) {
                                MessageDeliveryState.QUEUED -> MeshIcons.Clock
                                MessageDeliveryState.SENT -> MeshIcons.Check
                                MessageDeliveryState.DELIVERED -> MeshIcons.Checks
                                MessageDeliveryState.READ -> MeshIcons.Checks
                                MessageDeliveryState.FAILED -> MeshIcons.Fail
                            },
                            fontFamily = FontAwesomeSolid,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state == MessageDeliveryState.DELIVERED ||
                                state == MessageDeliveryState.READ
                            ) {
                                colors.checkDelivered
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.semantics { contentDescription = deliveryLabel },
                        )
                    }
                }
                if (chat?.unreadCount ?: 0 > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    // Incoming messages this device has not opened yet; a local
                    // mark, not a read receipt — the peer is told nothing.
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = chat!!.unreadCount.toString(),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
}

@Composable
private fun EmptyChats(onStart: () -> Unit, onHelp: () -> Unit) {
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
                text = MeshIcons.Chats,
                fontFamily = FontAwesomeSolid,
                fontSize = 30.sp,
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
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        NeuButton(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.chats_start))
        }
        TextButton(onClick = onHelp) {
            Text(
                stringResource(R.string.chats_help),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun shortKey(value: String): String =
    if (value.length <= 12) value else value.take(12) + "…"

/** The row's stamp: a time today, the word for yesterday, a date before that. */
private fun timeLabel(context: android.content.Context, epochMillis: Long?): String {
    if (epochMillis == null || epochMillis <= 0L) return ""
    val todayStart = startOfDay(System.currentTimeMillis())
    return when {
        epochMillis >= todayStart ->
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(epochMillis))
        epochMillis >= todayStart - DAY_MILLIS ->
            context.getString(R.string.chat_yesterday)
        else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT)
            .format(java.util.Date(epochMillis))
    }
}

private fun startOfDay(epochMillis: Long): Long =
    java.util.Calendar.getInstance().run {
        timeInMillis = epochMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
        timeInMillis
    }

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
