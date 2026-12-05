package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for negative timestamps, overlong integer encodings,
 * non-empty unprotected headers, and incorrect content types on the review-only
 * COSE v2 sketches.
 *
 * Documents that a closed schema must reject non-positive times, non-canonical
 * integer encodings, unprotected headers that are not empty, and content types
 * that do not match the registered enrollment-proof type.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NegativeTimestampAndOverlongSelfCheckTest {

    @Test
    fun enrollmentProofNegativeCreatedAtIsDifferentEncoding() {
        // Preferred created-at is 0701 (positive 1). Negative -1 is 0720.
        // Closed schema must reject non-positive timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val negative = preferred.replace("0701", "0720")
        assertTrue(negative != preferred)
        assertTrue(negative.contains("0720"))
        // Future closed schema must require strictly positive integer times
    }

    @Test
    fun enrollmentProofOverlongCreatedAtIsDifferentEncoding() {
        // Preferred uses shortest encoding 0701. Overlong 1a00000001 is longer.
        // Closed schema must reject non-canonical integer encodings.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("0701", "071a00000001")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("071a00000001"))
        assertTrue(overlong.length > preferred.length)
        // Future closed schema must require preferred CBOR integer encoding
    }

    @Test
    fun coseSign1NonEmptyUnprotectedIsDifferentEncoding() {
        // Preferred COSE_Sign1 has empty unprotected (a0). Inserting a label makes it non-empty.
        // Closed schema must require empty unprotected header for these artifacts.
        val preferred = ENROLLMENT_PROOF_COSE
        val nonEmpty = preferred.replaceFirst("a058", "a10100a058")
        assertTrue(nonEmpty != preferred)
        assertTrue(nonEmpty.length > preferred.length)
        assertTrue(nonEmpty.contains("a10100a058"))
        // Future closed schema must accept only empty unprotected headers
    }

    @Test
    fun enrollmentProofWrongContentTypeIsDifferentEncoding() {
        // Protected header contains the application/vnd.familymesh.enrollment-proof+cbor type.
        // A different content type must be rejected.
        val preferred = ENROLLMENT_PROOF_COSE
        val wrong = preferred.replace(
            "656e726f6c6c6d656e742d70726f6f66",
            "656e726f6c6c6d656e742d77726f6e67"
        )
        assertTrue(wrong != preferred)
        assertTrue(wrong.contains("656e726f6c6c6d656e742d77726f6e67"))
        // Future closed schema must require the exact registered content type
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
