package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for unprotected-header and content-type constraints
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject non-empty unprotected headers
 * and content-type values that do not match the expected media type for the
 * enrollment artifact.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2UnprotectedHeaderAndContentTypeSelfCheckTest {

    @Test
    fun coseSign1NonEmptyUnprotectedIsDifferentEncoding() {
        // Preferred COSE_Sign1 has empty unprotected (a0). Non-empty would be a1... or larger.
        // Closed schema must require an empty unprotected header map.
        val preferred = ENROLLMENT_PROOF_COSE
        // Replace the empty unprotected map a0 with a one-element map a1 01 00 (illustrative).
        val nonEmpty = preferred.replaceFirst("a0", "a10100")
        assertTrue(nonEmpty != preferred)
        assertTrue(nonEmpty.contains("a10100"))
        assertTrue(nonEmpty.length > preferred.length)
        // Future closed schema must accept only empty unprotected headers
    }

    @Test
    fun protectedHeaderMissingContentTypeIsDifferentEncoding() {
        // Preferred protected begins a30128 03 ... (alg + content-type).
        // Dropping the content-type label/value reduces the map.
        // Closed schema must require the expected content-type.
        val preferred = ENROLLMENT_PROOF_COSE
        // a30128 -> a20128 and drop the content-type field 03 78 30 ... (illustrative truncation).
        val missingCt = preferred.replaceFirst("a30128", "a20128").replaceFirst("037830", "")
        assertTrue(missingCt != preferred)
        assertTrue(missingCt.length < preferred.length)
        // Future closed schema must require the content-type label and exact media type
    }

    @Test
    fun protectedHeaderWrongContentTypeIsDifferentEncoding() {
        // Preferred content-type is application/vnd.familymesh.enrollment-proof+cbor.
        // A different media type string must be rejected.
        val preferred = ENROLLMENT_PROOF_COSE
        val wrongCt = preferred.replace(
            "6170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72",
            "6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f746865722b63626f72"
        )
        assertTrue(wrongCt != preferred)
        assertTrue(wrongCt.contains("6f74686572"))
        // Future closed schema must require the exact content-type for the artifact
    }

    @Test
    fun coseSign1UnprotectedAsArrayIsDifferentEncoding() {
        // Preferred unprotected is empty map a0. An array would be 80 or 81.
        // Closed schema must require a map (empty) for the unprotected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val asArray = preferred.replaceFirst("a0", "80")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("80"))
        // Future closed schema must accept only maps for unprotected headers
    }

    companion object {
        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
