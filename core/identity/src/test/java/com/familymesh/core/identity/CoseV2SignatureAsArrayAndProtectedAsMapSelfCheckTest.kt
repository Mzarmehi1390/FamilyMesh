package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for signature-as-array, protected-as-map, short COSE
 * arrays, and nested key-type constraints on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject signatures that are not byte strings,
 * protected headers that are not byte strings, incomplete COSE_Sign1 arrays, and
 * nested COSE_Key maps with the wrong key type.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2SignatureAsArrayAndProtectedAsMapSelfCheckTest {

    @Test
    fun coseSign1SignatureAsArrayIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). An array of two 32-byte bstrs would be 82 5820... 5820...
        // Closed schema must require the signature to be a single definite byte string of length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        // Replace the terminal 5840 + 64 bytes with an illustrative array start.
        val asArray = preferred.substring(0, preferred.length - 128) + "825820" + "00".repeat(32) + "5820" + "00".repeat(32)
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("825820"))
        // Future closed schema must accept only a 64-byte bstr for the COSE_Sign1 signature
    }

    @Test
    fun coseSign1ProtectedAsMapIsDifferentEncoding() {
        // Preferred protected is a bstr (5859a3...). A map would start with a3 instead of the length-prefixed bstr.
        // Closed schema must require the protected header to be a byte string containing a map.
        val preferred = ENROLLMENT_PROOF_COSE
        // Illustrative: replace the bstr length prefix 5859 with a map header a3 (shortened for illustration).
        val asMap = preferred.replaceFirst("5859", "a3")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("a3"))
        // Future closed schema must accept only bstr for the protected header
    }

    @Test
    fun coseSign1MissingSignatureIsShorterArray() {
        // Preferred is tag 18 + array of 4 (d284). Array of 3 would be d283.
        // Closed schema must require exactly four elements: protected, unprotected, payload, signature.
        val preferred = ENROLLMENT_PROOF_COSE
        val shortArray = preferred.replaceFirst("d284", "d283")
        assertTrue(shortArray != preferred)
        assertTrue(shortArray.startsWith("d283"))
        // Future closed schema must reject incomplete COSE_Sign1 arrays
    }

    @Test
    fun nestedCoseKeyWrongKtyIsDifferentEncoding() {
        // Preferred nested kty is 1 (OKP) or 2 (EC2). A wrong value (e.g. 0) must be rejected.
        // Closed schema must require the correct key type for P-256.
        val preferred = INITIAL_OWNER_TRUST_HEX
        // Illustrative replace of a kty label/value pair 01 02 with 01 00.
        val wrongKty = preferred.replace("0102", "0100")
        assertTrue(wrongKty != preferred)
        assertTrue(wrongKty.contains("0100"))
        // Future closed schema must accept only the expected kty/crv for nested public keys
    }

    companion object {
        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"
    }
}
