package com.familymesh.core.common.domain.invitation

import com.familymesh.core.common.domain.FamilyRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class InvitationLifecyclePolicyTest {

    private val createdAt = 1_000L
    private val expiresAt = createdAt + 60_000L
    private val now = createdAt + 1_000L

    @Test
    fun aPendingInvitationInsideItsWindowIsRedeemable() {
        val invitation = invitation()

        assertTrue(InvitationLifecyclePolicy.isRedeemable(invitation, now))
        assertEquals(
            InvitationState.PENDING,
            InvitationLifecyclePolicy.effectiveState(invitation, now),
        )
    }

    @Test
    fun redemptionBindsTheRedeemingDeviceOnce() {
        val redeemed = InvitationLifecyclePolicy.redeem(invitation(), "device-a", now)

        assertEquals(InvitationState.REDEEMED, redeemed.state)
        assertEquals("device-a", redeemed.redeemedByDeviceKeyId)
        assertEquals(now, redeemed.redeemedAtEpochMillis)
        assertFalse(InvitationLifecyclePolicy.isRedeemable(redeemed, now))
    }

    @Test
    fun aSecondRedemptionIsRefused() {
        val redeemed = InvitationLifecyclePolicy.redeem(invitation(), "device-a", now)

        assertThrows(InvitationException.AlreadyRedeemed::class.java) {
            InvitationLifecyclePolicy.redeem(redeemed, "device-b", now)
        }
    }

    @Test
    fun anExpiredInvitationIsRefused() {
        val invitation = invitation()

        assertEquals(
            InvitationState.EXPIRED,
            InvitationLifecyclePolicy.effectiveState(invitation, expiresAt),
        )
        assertThrows(InvitationException.Expired::class.java) {
            InvitationLifecyclePolicy.redeem(invitation, "device-a", expiresAt)
        }
    }

    @Test
    fun aRevokedInvitationIsRefused() {
        val revoked = InvitationLifecyclePolicy.revoke(invitation(), now)

        assertEquals(InvitationState.REVOKED, revoked.state)
        assertThrows(InvitationException.Revoked::class.java) {
            InvitationLifecyclePolicy.redeem(revoked, "device-a", now)
        }
    }

    @Test
    fun anExpiredOrRedeemedInvitationCannotBeRevoked() {
        val redeemed = InvitationLifecyclePolicy.redeem(invitation(), "device-a", now)

        assertThrows(InvitationException.NotRevocable::class.java) {
            InvitationLifecyclePolicy.revoke(redeemed, now)
        }
        assertThrows(InvitationException.NotRevocable::class.java) {
            InvitationLifecyclePolicy.revoke(invitation(), expiresAt)
        }
    }

    @Test
    fun aNegativeClockNeverMakesAnInvitationRedeemable() {
        assertFalse(InvitationLifecyclePolicy.isRedeemable(invitation(), -1L))
    }

    @Test
    fun theModelRejectsInconsistentRecords() {
        assertThrows(IllegalArgumentException::class.java) {
            invitation(expiresAtEpochMillis = createdAt)
        }
        assertThrows(IllegalArgumentException::class.java) {
            invitation(
                state = InvitationState.PENDING,
                redeemedByDeviceKeyId = "device-a",
                redeemedAtEpochMillis = now,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            invitation(state = InvitationState.REDEEMED)
        }
    }

    private fun invitation(
        expiresAtEpochMillis: Long = expiresAt,
        state: InvitationState = InvitationState.PENDING,
        redeemedByDeviceKeyId: String? = null,
        redeemedAtEpochMillis: Long? = null,
    ) = FamilyInvitation(
        id = "invitation-1",
        familySpaceId = "family-1",
        role = FamilyRole.MEMBER,
        createdAtEpochMillis = createdAt,
        expiresAtEpochMillis = expiresAtEpochMillis,
        state = state,
        redeemedByDeviceKeyId = redeemedByDeviceKeyId,
        redeemedAtEpochMillis = redeemedAtEpochMillis,
    )
}
