package com.familymesh.app.ui.invitations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.InvitationLifecyclePolicy
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.common.domain.invitation.InvitationState
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.EnrollmentProofTextCodec
import com.familymesh.core.messaging.InvitationAcceptanceResult
import com.familymesh.core.messaging.InvitationClaimIssuanceResult
import com.familymesh.core.messaging.InvitationClaimIssuanceService
import com.familymesh.core.messaging.InvitationOnboardingResult
import com.familymesh.core.messaging.InvitationOnboardingService
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Creates, shares, and revokes signed invitations for one family space.
 *
 * An invitation is a bearer offer: the screen says so explicitly, keeps the
 * lifetime inside the accepted bound, and never claims that redeeming one
 * enrolls a device. Redemption on another device is a separate flow that is
 * not implemented yet.
 */
@Composable
fun FamilyMeshInvitationsScreen(onBack: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val invitationRepository: InvitationRepository = koinInject()
    val invitationSigner: FamilyInvitationSigner = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val onboardingService: InvitationOnboardingService = koinInject()
    val receivedInvitations: ReceivedInvitationRepository = koinInject()
    val claimIssuanceService: InvitationClaimIssuanceService = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    var familySpaceId by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(FamilyRole.MEMBER) }
    var lifetimeHours by remember { mutableStateOf(24) }
    var status by remember { mutableStateOf<String?>(null) }
    var lastText by remember { mutableStateOf("") }
    var importedInvitationText by remember { mutableStateOf("") }
    var inspectedInvitation by remember { mutableStateOf<InvitationAcceptanceResult?>(null) }
    var confirmedFingerprint by remember { mutableStateOf("") }
    var receivedStatus by remember { mutableStateOf<String?>(null) }
    var enrollmentRequestCode by remember { mutableStateOf("") }
    var claimText by remember { mutableStateOf("") }
    var claimStatus by remember { mutableStateOf<String?>(null) }
    val received by receivedInvitations.observeReceivedInvitations()
        .collectAsState(initial = emptyList())

    LaunchedEffect(families) {
        if (familySpaceId.isBlank() && families.isNotEmpty()) {
            familySpaceId = families.first().id
        }
    }

    val invitationsFlow = remember(familySpaceId) {
        if (familySpaceId.isBlank()) {
            kotlinx.coroutines.flow.flowOf(emptyList<FamilyInvitation>())
        } else {
            invitationRepository.observeInvitations(familySpaceId)
        }
    }
    val invitations by invitationsFlow.collectAsState(initial = emptyList())
    val now = remember(invitations) { System.currentTimeMillis() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "دعوت‌نامه‌ها",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        OutlinedButton(onClick = onBack) { Text("بازگشت") }

        Text("خانواده", fontWeight = FontWeight.SemiBold)
        if (families.isEmpty()) {
            Text("ابتدا در صفحه اصلی یک خانواده بساز.")
        }
        families.forEach { family ->
            OutlinedButton(onClick = { familySpaceId = family.id }) {
                Text(if (family.id == familySpaceId) "✓ ${family.name}" else family.name)
            }
        }

        Text("نقش پیشنهادی", fontWeight = FontWeight.SemiBold)
        FamilyRole.entries.forEach { candidate ->
            OutlinedButton(onClick = { role = candidate }) {
                Text(if (candidate == role) "✓ ${candidate.name}" else candidate.name)
            }
        }

        Text("مدت اعتبار", fontWeight = FontWeight.SemiBold)
        listOf(1, 24, 168).forEach { hours ->
            OutlinedButton(onClick = { lifetimeHours = hours }) {
                Text(if (hours == lifetimeHours) "✓ $hours ساعت" else "$hours ساعت")
            }
        }

        Button(
            onClick = {
                if (familySpaceId.isBlank()) {
                    status = "ابتدا خانواده را انتخاب کن."
                } else {
                    scope.launch {
                        try {
                            val identity = deviceKeyManager.getPublicIdentity()
                            if (identity == null) {
                                status = "هویت دستگاه وجود ندارد."
                                return@launch
                            }
                            val createdAt = System.currentTimeMillis()
                            val invitation = invitationRepository.createInvitation(
                                familySpaceId = familySpaceId,
                                role = role,
                                createdAtEpochMillis = createdAt,
                                expiresAtEpochMillis = createdAt + lifetimeHours * 60L * 60L * 1000L,
                            )
                            val signed = invitationSigner.sign(invitation, identity)
                            lastText = SignedFamilyInvitationTextCodec.encode(signed)
                            status = "دعوت‌نامه ساخته شد. اثر انگشت کلید شما: " +
                                signed.inviterKeyFingerprint().take(16) + "…"
                        } catch (_: Exception) {
                            status = "ساخت دعوت‌نامه ناموفق بود."
                        }
                    }
                }
            }
        ) { Text("ساخت دعوت‌نامه") }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        if (lastText.isNotEmpty()) {
            Text(lastText, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(lastText))
                    status = "متن دعوت‌نامه کپی شد."
                }
            ) { Text("کپی متن دعوت‌نامه") }
            Text(
                text = "این متن رمزنگاری نشده است؛ هر کسی آن را داشته باشد تا زمانی " +
                    "که منقضی نشده بتواند درخواست پیوستن بدهد. پیوستن هنوز به‌صورت " +
                    "خودکار انجام نمی‌شود.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Text("دعوت‌نامه‌های این خانواده", fontWeight = FontWeight.SemiBold)
        if (invitations.isEmpty()) {
            Text("هنوز دعوت‌نامه‌ای ثبت نشده.")
        }
        invitations.forEach { invitation ->
            InvitationRow(
                invitation = invitation,
                nowEpochMillis = now,
                onRevoke = {
                    scope.launch {
                        val revoked = invitationRepository.revokeInvitation(
                            invitationId = invitation.id,
                            nowEpochMillis = System.currentTimeMillis(),
                        )
                        status = if (revoked) {
                            "دعوت‌نامه لغو شد."
                        } else {
                            "این دعوت‌نامه قابل لغو نیست."
                        }
                    }
                },
            )
        }

        Text("دریافت دعوت‌نامه", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = importedInvitationText,
            onValueChange = {
                importedInvitationText = it
                inspectedInvitation = null
            },
            label = { Text("متن دعوت‌نامه (FMIV1.)") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = {
                inspectedInvitation = onboardingService.inspect(
                    text = importedInvitationText,
                    nowEpochMillis = System.currentTimeMillis(),
                )
            }
        ) { Text("بررسی دعوت‌نامه") }

        val inspected = inspectedInvitation
        if (inspected is InvitationAcceptanceResult.Accepted) {
            Text("خانواده: ${shortId(inspected.invitation.familySpaceId)}")
            Text("نقش پیشنهادی: ${inspected.invitation.role.name}")
            Text("اثر انگشت کلید دعوت‌کننده:")
            Text(inspected.inviterKeyFingerprint, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "این اثر انگشت را از یک کانال دیگر با دعوت‌کننده مقایسه کن. " +
                    "بدون این مقایسه، دعوت‌نامه معتبر نیست.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = confirmedFingerprint,
                onValueChange = { confirmedFingerprint = it },
                label = { Text("اثر انگشت تأییدشده") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    scope.launch {
                        val result = onboardingService.confirmAndStore(
                            text = importedInvitationText,
                            confirmedFingerprint = confirmedFingerprint,
                            nowEpochMillis = System.currentTimeMillis(),
                        )
                        receivedStatus = when (result) {
                            is InvitationOnboardingResult.Stored ->
                                "دعوت‌نامه ذخیره شد؛ ثبت دستگاه هنوز انجام نشده است."
                            InvitationOnboardingResult.FingerprintMismatch ->
                                "اثر انگشت واردشده با کلید دعوت‌کننده یکی نیست."
                            InvitationOnboardingResult.Conflict ->
                                "برای این دعوت‌نامه رکورد دیگری ذخیره شده است."
                            is InvitationOnboardingResult.Refused ->
                                "دعوت‌نامه پذیرفته نشد: ${result.result}"
                        }
                        if (result is InvitationOnboardingResult.Stored) {
                            importedInvitationText = ""
                            confirmedFingerprint = ""
                            inspectedInvitation = null
                        }
                    }
                }
            ) { Text("تأیید و ذخیره") }
        } else if (inspected != null) {
            Text("نتیجه: $inspected", style = MaterialTheme.typography.bodySmall)
        }
        receivedStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        Text("ثبت دعوت در درخواست پیوستن", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = enrollmentRequestCode,
            onValueChange = {
                enrollmentRequestCode = it
                claimText = ""
                claimStatus = null
            },
            label = { Text("کد درخواست دستگاه‌تان (FMER1.)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        Text(
            text = "این کد را در بخش «ثبت دستگاه» ساخته‌اید. ادعای دعوت فقط برای " +
                "دعوت‌نامه‌ای ساخته می‌شود که همین دستگاه تأیید کرده باشد.",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("دعوت‌نامه‌های دریافتی", fontWeight = FontWeight.SemiBold)
        if (received.isEmpty()) {
            Text("هنوز دعوت‌نامه‌ای دریافت و تأیید نشده.")
        }
        received.forEach { invitation ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("${invitation.role.name} • ${shortId(invitation.familySpaceId)}")
                    Text(
                        text = "اثر انگشت: ${invitation.inviterKeyFingerprint.take(16)}…",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    val decoded = EnrollmentProofTextCodec.decode(
                                        enrollmentRequestCode.trim()
                                    )
                                    val identity = deviceKeyManager.getPublicIdentity()
                                    if (identity == null || decoded.identity.keyId != identity.keyId) {
                                        claimStatus = "این کد درخواست مربوط به همین دستگاه نیست."
                                        return@launch
                                    }
                                    claimStatus = when (
                                        val issued = claimIssuanceService.issue(
                                            familySpaceId = invitation.familySpaceId,
                                            invitationId = invitation.invitationId,
                                            requestId = decoded.proof.requestId,
                                            applicantIdentity = identity,
                                            nowEpochMillis = System.currentTimeMillis(),
                                        )
                                    ) {
                                        is InvitationClaimIssuanceResult.Issued -> {
                                            claimText = issued.claimText
                                            "ادعای دعوت ساخته شد. آن را همراه کد درخواست برای " +
                                                "مدیر خانواده بفرست."
                                        }
                                        InvitationClaimIssuanceResult.RequestNotSpecified ->
                                            "ابتدا کد درخواست دستگاه را وارد کن."
                                        InvitationClaimIssuanceResult.InvitationNotConfirmed ->
                                            "این دعوت‌نامه روی همین دستگاه تأیید نشده است."
                                        InvitationClaimIssuanceResult.InvitationTextMissing ->
                                            "متن این دعوت‌نامه ذخیره نشده؛ دعوت را دوباره بررسی و تأیید کن."
                                        InvitationClaimIssuanceResult.MalformedInvitation ->
                                            "متن ذخیره‌شده دعوت‌نامه معتبر نیست."
                                        InvitationClaimIssuanceResult.ConfirmedInvitationMismatch ->
                                            "متن ذخیره‌شده با رکورد تأییدشده یکی نیست."
                                        InvitationClaimIssuanceResult.InvitationExpired ->
                                            "این دعوت‌نامه منقضی شده و دیگر قابل استفاده نیست."
                                        InvitationClaimIssuanceResult.Unavailable ->
                                            "ساخت ادعا انجام نشد. دوباره تلاش کن."
                                    }
                                } catch (_: Exception) {
                                    claimStatus = "کد درخواست خوانده نشد."
                                }
                            }
                        },
                        enabled = enrollmentRequestCode.isNotBlank(),
                    ) { Text("ساخت ادعای دعوت (FMRC1.)") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val deleted = receivedInvitations.deleteReceivedInvitation(
                                    familySpaceId = invitation.familySpaceId,
                                    invitationId = invitation.invitationId,
                                )
                                receivedStatus = if (deleted) {
                                    "دعوت‌نامه دریافتی حذف شد."
                                } else {
                                    "حذف انجام نشد."
                                }
                            }
                        }
                    ) { Text("حذف") }
                }
            }
        }
        claimStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (claimText.isNotEmpty()) {
            Text(claimText, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(claimText))
                    claimStatus = "متن ادعای دعوت کپی شد."
                }
            ) { Text("کپی ادعای دعوت") }
        }
    }
}

@Composable
private fun InvitationRow(
    invitation: FamilyInvitation,
    nowEpochMillis: Long,
    onRevoke: () -> Unit,
) {
    val state = InvitationLifecyclePolicy.effectiveState(invitation, nowEpochMillis)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("${invitation.role.name} • ${state.name}")
            Text(
                text = "شناسه: ${shortId(invitation.id)}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (state == InvitationState.PENDING) {
                OutlinedButton(onClick = onRevoke) { Text("لغو") }
            }
        }
    }
}

private fun shortId(value: String): String =
    if (value.length <= 8) value else value.take(8) + "…"
