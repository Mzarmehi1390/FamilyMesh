package com.familymesh.core.identity

import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.PendingEnrollmentRequest

/** What the owner inbox can say about one pending request today. */
enum class OwnerInboxState {
    /** The request awaits a decision; nothing was issued for it yet. */
    PENDING_REVIEW,

    /** An approval was issued and the applicant has not finalized it here yet. */
    APPROVED_WAITING_ACCEPTANCE,

    /** A rejection was issued; no membership may be created from this request. */
    REJECTED,
}

/** One pending request with the state derived from the owner ledger. */
data class OwnerInboxEntry(
    val request: PendingEnrollmentRequest,
    val state: OwnerInboxState,
    /** The exact recorded artifact, when one was issued, so it can be re-sent. */
    val decisionText: String?,
) {
    val isTerminal: Boolean get() = state == OwnerInboxState.REJECTED
}

sealed interface OwnerInboxResult {
    data class Available(val entries: List<OwnerInboxEntry>) : OwnerInboxResult

    /** The ledger could not be read, so no state is reported. */
    data object Unavailable : OwnerInboxResult
}

/**
 * Derives the owner inbox state for the pending requests of this device.
 *
 * The state is derived, not stored: a request is `REJECTED` or
 * `APPROVED_WAITING_ACCEPTANCE` only when the owner ledger holds the exact
 * artifact for it, and `PENDING_REVIEW` otherwise. Nothing here mutates the
 * request, the ledger, or membership.
 *
 * A finalized request leaves the pending list, so `FINALIZED` is not a state
 * of this view, and `EXPIRED` is not derived because ADR 0006 leaves the
 * expiry policy open.
 */
class OwnerInboxService(
    private val ledger: OwnerDecisionLedgerRepository,
) {
    suspend fun entries(
        requests: List<PendingEnrollmentRequest>,
    ): OwnerInboxResult {
        val entries = mutableListOf<OwnerInboxEntry>()
        for (request in requests) {
            val recorded = try {
                ledger.findIssuedDecision(request.familySpaceId, request.requestId)
            } catch (_: Exception) {
                return OwnerInboxResult.Unavailable
            }
            val state = when {
                recorded == null -> OwnerInboxState.PENDING_REVIEW
                recorded.approved -> OwnerInboxState.APPROVED_WAITING_ACCEPTANCE
                else -> OwnerInboxState.REJECTED
            }
            entries += OwnerInboxEntry(
                request = request,
                state = state,
                decisionText = recorded?.decisionText,
            )
        }
        return OwnerInboxResult.Available(entries)
    }
}
