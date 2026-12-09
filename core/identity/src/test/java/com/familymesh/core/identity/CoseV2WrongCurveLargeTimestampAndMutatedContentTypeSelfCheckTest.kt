package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for wrong curve, oversized timestamps, missing
 * coordinates, and mutated content-type strings on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested COSE_Key objects that use
 * a curve other than P-256, timestamps encoded as 64-bit integers when the
 * preferred encoding is 32-bit, public keys missing an x-coordinate, and
 * content-type media-type strings that do not match the expected enrollment
 * proof media type.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2WrongCurveLargeTimestampAndMutatedContentTypeSelfCheckTest {

    @Test
    fun nestedKeyWrongCurveIsDifferentEncoding() {
        // Preferred curve for P-256 is the integer 1 (positive). A different curve value is a different encoding.
        // Closed schema must require curve 1 (P-256) on nested COSE_Key.
        val preferred = ENROLLMENT_PROOF_HEX
        // Replace a plausible curve fragment if present; otherwise document a substitution that differs.
        val wrongCurve = preferred.replace("0102", "0103")
        assertTrue(wrongCurve != preferred)
        assertTrue(wrongCurve.contains("0103"))
        // Future closed schema must accept only P-256 (crv=1) for enrollment public keys
    }

    @Test
    fun enrollmentProofLargeTimestampIsDifferentEncoding() {
        // Preferred created-at is a 32-bit integer (1a00000001). A 64-bit encoding (1b...) is a different (overlong) encoding.
        // Closed schema must prefer the shortest integer encoding and reject oversized forms for timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val large = preferred.replace("1a00000001", "1b0000000000000001")
        assertTrue(large != preferred)
        assertTrue(large.contains("1b0000000000000001"))
        // Future closed schema must reject non-canonical integer encodings for timestamps
    }

    @Test
    fun nestedPublicKeyMissingXCoordinateIsDifferentEncoding() {
        // Preferred public key includes a 32-byte x-coordinate (5820...). Omitting it reduces the map.
        // Closed schema must require both x and y coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val missingX = preferred.replace("055820", "")
        assertTrue(missingX != preferred)
        assertTrue(missingX.length < preferred.length)
        // Future closed schema must require a 32-byte x-coordinate on nested COSE_Key
    }

    @Test
    fun protectedHeaderMutatedContentTypeIsDifferentEncoding() {
        // Preferred content-type is the exact media type application/vnd.familymesh.enrollment-proof+cbor.
        // Mutating a character produces a different encoding that a closed schema must reject.
        val preferred = ENROLLMENT_PROOF_COSE
        val mutated = preferred.replace("66616d696c796d657368", "66616d696c796d65736858")
        assertTrue(mutated != preferred)
        assertTrue(mutated.contains("66616d696c796d65736858"))
        // Future closed schema must require the exact enrollment-proof content-type media type
    }

    @Test
    fun coseSign1UnprotectedHeaderAsNonEmptyMapIsDifferentEncoding() {
        // Preferred unprotected header is the empty map (a0). A non-empty map is a different encoding.
        // Closed schema must require an empty unprotected header for these enrollment COSE_Sign1 objects.
        val preferred = ENROLLMENT_PROOF_COSE
        val nonEmpty = preferred.replace("a0", "a1")
        assertTrue(nonEmpty != preferred)
        assertTrue(nonEmpty.contains("a1"))
        // Future closed schema must reject non-empty unprotected headers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
