package com.familymesh.app.ui.components

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.SignedFamilyInvitation
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
import com.familymesh.core.identity.DevicePublicIdentity

/**
 * One signed invitation together with the text that carries it: every screen
 * that invites shows the text, and reads the fingerprint from the artifact.
 */
class SignedInvitation(
    val invitation: SignedFamilyInvitation,
    val text: String,
)

/**
 * Creates, signs, and encodes one invitation — the one piece of work the
 * onboarding, the pairing ceremony, and the manual list all used to repeat.
 * Each caller chooses only its role and lifetime.
 */
suspend fun createSignedInvitationText(
    repository: InvitationRepository,
    signer: FamilyInvitationSigner,
    identity: DevicePublicIdentity,
    familySpaceId: String,
    role: FamilyRole,
    lifetimeMillis: Long,
    nowEpochMillis: Long,
): SignedInvitation {
    val invitation = repository.createInvitation(
        familySpaceId = familySpaceId,
        role = role,
        createdAtEpochMillis = nowEpochMillis,
        expiresAtEpochMillis = nowEpochMillis + lifetimeMillis,
    )
    val signed = signer.sign(invitation, identity)
    return SignedInvitation(
        invitation = signed,
        text = SignedFamilyInvitationTextCodec.encode(signed),
    )
}
