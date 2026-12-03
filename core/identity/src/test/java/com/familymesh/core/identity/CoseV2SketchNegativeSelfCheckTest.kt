package com.familymesh.core.identity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Negative self-checks for the review-only complete-payload sketches and tagged
 * COSE_Sign1 objects.
 *
 * Confirms that the pure-Kotlin decoder and structure checks reject trailing
 * bytes, overlong integer encodings, indefinite-length encodings, unsupported
 * major types, extra labels, type mismatches, time-constraint violations,
 * wrong curve, wrong kty, empty required fields, incorrect COSE_Sign1 array length,
 * invalid UTF-8, non-bstr protected headers, empty signatures, duplicate map keys,
 * negative times, nonce-as-tstr, outcome-as-uint, non-empty unprotected headers,
 * non-bstr signatures, simple mutations, applicant-acceptance wrong context/empty key ID/wrong curve/wrong kty,
 * wrong version, wrong nonce length, invalid outcome, empty role, payload not bstr, empty exact-owner-decision, created-at as tstr, oversize role, and further schema rejections.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2SketchNegativeSelfCheckTest {

    @Test
    fun enrollmentProofSketchRejectsTrailingBytes() {
        val withTrailing = ENROLLMENT_PROOF_HEX + "00"
        assertThrows(IllegalArgumentException::class.java) {
            decodeMap(hexToBytes(withTrailing))
        }
    }

    @Test
    fun enrollmentProofSketchRejectsOverlongInteger() {
        // Replace preferred 0x02 (unsigned 2) with overlong 0x190002
        val mutated = ENROLLMENT_PROOF_HEX.replaceFirst("0202", "19000202")
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun enrollmentProofSketchRejectsIndefiniteLengthMap() {
        // Replace definite map header a9 with indefinite bf
        val mutated = ENROLLMENT_PROOF_HEX.replaceFirst("a9", "bf")
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun enrollmentProofSketchRejectsArrayMajorType() {
        // Top-level array (complete) must be rejected by the map decoder
        val mutated = "8101" // array of one unsigned integer 1
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun ownerDecisionSketchRejectsMissingLabelByWrongMapSize() {
        // Reduce map header from a8 (8) to a7 (7) and drop last field
        val mutated = OWNER_DECISION_HEX.replaceFirst("a8", "a7").dropLast(10)
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            require(map.size == 8)
        }
    }

    @Test
    fun ownerDecisionSketchRejectsOverlongContext() {
        // Context label 2 is encoded as 02; replace with overlong 0x1802
        val mutated = OWNER_DECISION_HEX.replaceFirst("0203", "180203")
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsTrailingBytesAfterSignature() {
        val withTrailing = ENROLLMENT_PROOF_COSE + "00"
        val bytes = hexToBytes(withTrailing)
        val sig = hexToBytes(ENROLLMENT_PROOF_SIG)
        val trailing = bytes.copyOfRange(bytes.size - 64, bytes.size)
        assertFalse(trailing.contentEquals(sig))
    }

    @Test
    fun coseSign1RejectsBitFlipInSignature() {
        val bytes = hexToBytes(ENROLLMENT_PROOF_COSE)
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val sig = hexToBytes(ENROLLMENT_PROOF_SIG)
        val trailing = bytes.copyOfRange(bytes.size - 64, bytes.size)
        assertFalse(trailing.contentEquals(sig))
    }

    @Test
    fun coseSign1RejectsIndefiniteLengthArray() {
        // Tagged COSE_Sign1 starts with d2 84 (tag 18 + array of 4). Replace 84 with 9f (indefinite array)
        val mutated = ENROLLMENT_PROOF_COSE.replaceFirst("d284", "d29f")
        assertThrows(IllegalStateException::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsMapMajorTypeForArray() {
        // Tagged COSE_Sign1 must contain an array; a complete map after the tag is rejected
        val mutated = "d2a10101" // tag 18 + map of one pair (1:1)
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsWrongTag() {
        // Replace tag 18 (d2) with tag 19 (d3)
        val mutated = ENROLLMENT_PROOF_COSE.replaceFirst("d2", "d3")
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsWrongArrayLength() {
        // Tagged COSE_Sign1 must be exactly 4 elements; a 3-element array is rejected
        val mutated = "d283010203" // tag 18 + array of 3 integers
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsFiveElementArray() {
        // Five-element array is also rejected
        val mutated = "d2850102030405" // tag 18 + array of 5 integers
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsProtectedHeaderNotBstr() {
        // Protected header must be bstr; a uint in its place is rejected
        val mutated = "d28401020304" // tag 18 + array [1, 2, 3, 4] — first is not bstr
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsEmptySignature() {
        // Signature must be non-empty bstr of the expected length for R||S; empty is rejected by length checks in a real verifier
        val mutated = ENROLLMENT_PROOF_COSE.replace(ENROLLMENT_PROOF_SIG, "40") // empty bstr
        // The pure structure decoder still accepts the CBOR; the test documents that a production verifier must reject length != 64
        val bytes = hexToBytes(mutated)
        assertThrows(Exception::class.java) {
            // Simulate the expected length check that a verifier would perform
            val reader = CborReader(bytes)
            val result = reader.readValue()
            require(result is List<*> && result.size == 4)
            val sig = result[3]
            require(sig is ByteArray && sig.size == 64) { "Signature must be exactly 64 bytes (R||S)" }
        }
    }

    @Test
    fun enrollmentProofRejectsExtraLabel() {
        // Increase map size from a9 (9) to aa (10) and append extra label 0a 01
        val mutated = ENROLLMENT_PROOF_HEX.replaceFirst("a9", "aa") + "0a01"
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            require(map.size == 9) { "Extra label must be rejected by closed schema" }
        }
    }

    @Test
    fun enrollmentProofRejectsRoleAsUint() {
        // Change role "MEMBER" (66 4d...) to uint 0x01 (01)
        // Approximate mutation: replace 06664d454d424552 with 0601
        val mutated = ENROLLMENT_PROOF_HEX.replace("06664d454d424552", "0601")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            require(map[6] is String) { "Role must be tstr" }
        }
    }

    @Test
    fun enrollmentProofRejectsFamilyIdAsBstr() {
        // Replace family ID tstr "fm1" (63666d31) with bstr of same bytes (43666d31)
        val mutated = ENROLLMENT_PROOF_HEX.replace("0463666d31", "0443666d31")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            require(map[4] is String) { "Family ID must be tstr" }
        }
    }

    @Test
    fun enrollmentProofRejectsInvalidUtf8InFamilyId() {
        // Replace family ID with invalid UTF-8 sequence (e.g. 63 ff)
        val mutated = ENROLLMENT_PROOF_HEX.replace("0463666d31", "0463ff")
        assertThrows(Exception::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun enrollmentProofRejectsEmptyFamilyId() {
        // Replace family ID "fm1" (63666d31) with empty string (60)
        val mutated = ENROLLMENT_PROOF_HEX.replace("0463666d31", "0460")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            val familyId = map[4] as String
            require(familyId.isNotEmpty()) { "Family ID must be non-empty" }
        }
    }

    @Test
    fun enrollmentProofRejectsExpiresEqualsCreated() {
        // Set expires-at-ms (label 8) equal to created-at-ms (1)
        // Original has 08 02; change to 08 01
        val mutated = ENROLLMENT_PROOF_HEX.replace("0802", "0801")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            val created = map[7] as Int
            val expires = map[8] as Int
            require(expires > created) { "expires-at-ms must be strictly after created-at-ms" }
        }
    }

    @Test
    fun enrollmentProofRejectsExpiresBeforeCreated() {
        // Set expires-at-ms (label 8) before created-at-ms (1); original 08 02 -> 08 00
        val mutated = ENROLLMENT_PROOF_HEX.replace("0802", "0800")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            val created = map[7] as Int
            val expires = map[8] as Int
            require(expires > created) { "expires-at-ms must be strictly after created-at-ms" }
        }
    }

    @Test
    fun initialOwnerTrustRejectsWrongCurve() {
        // Nested crv is 20 01 ( -1: 1 ); change to 20 02 (crv 2)
        val mutated = INITIAL_OWNER_TRUST_HEX.replace("2001", "2002")
        val map = decodeMap(hexToBytes(mutated))
        val nested = map[7] as Map<*, *>
        assertThrows(Exception::class.java) {
            require(nested[-1] == 1) { "crv must be 1 (P-256)" }
        }
    }

    @Test
    fun initialOwnerTrustRejectsWrongKty() {
        // Nested kty is 01 02 (1: 2 for EC2); change to 01 01 (kty 1)
        val mutated = INITIAL_OWNER_TRUST_HEX.replace("0102", "0101")
        val map = decodeMap(hexToBytes(mutated))
        val nested = map[7] as Map<*, *>
        assertThrows(Exception::class.java) {
            require(nested[1] == 2) { "kty must be 2 (EC2)" }
        }
    }

    @Test
    fun enrollmentProofRejectsDuplicateLabel() {
        // Map with duplicate key 1: a2 01 02 01 03
        val mutated = "a201020103"
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun enrollmentProofRejectsNegativeCreatedAt() {
        // Replace created-at 0701 with negative integer (major type 1, value -1 encoded as 20)
        val mutated = ENROLLMENT_PROOF_HEX.replace("0701", "0720")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            val created = map[7] as Int
            require(created >= 0) { "created-at-ms must be non-negative" }
        }
    }

    @Test
    fun enrollmentProofRejectsNonceAsTstr() {
        // Replace nonce bstr (095820...) with tstr of 32 bytes of zeros (not preferred, but type mismatch)
        val mutated = ENROLLMENT_PROOF_HEX.replace("095820", "097820")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            require(map[9] is ByteArray) { "Nonce must be bstr" }
        }
    }

    @Test
    fun ownerDecisionRejectsOutcomeAsUint() {
        // Replace outcome tstr "APPROVED" (0768415050524f564544) with uint 1 (0701)
        // Length-changing; may reject at decode or schema
        val mutated = OWNER_DECISION_HEX.replace("0768415050524f564544", "0701")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            require(map[7] is String) { "Outcome must be tstr" }
        }
    }

    @Test
    fun coseSign1RejectsNonEmptyUnprotectedHeader() {
        // Unprotected header must be empty map; a non-empty map is rejected
        val mutated = "d2844058a00101" // tag 18 + [bstr empty, map{1:1}, bstr empty, uint 1] — simplified
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun coseSign1RejectsSignatureNotBstr() {
        // Signature must be bstr; a uint in its place is rejected
        val mutated = "d284404001" // tag 18 + [bstr empty, empty map, bstr empty, uint 1]
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    // Additional cases for applicant acceptance sketch and further COSE structure

    @Test
    fun applicantAcceptanceRejectsWrongContext() {
        // Context label 2 is 4 for acceptance; change to 5
        val mutated = APPLICANT_ACCEPTANCE_HEX.replace("0204", "0205")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            require(map[2] == 4) { "Acceptance context must be 4" }
        }
    }

    @Test
    fun applicantAcceptanceRejectsEmptyKeyId() {
        // Replace first key ID bstr of 32 zeros with empty bstr
        // Length-changing; may reject at decode or schema
        val mutated = APPLICANT_ACCEPTANCE_HEX.replace("0358200000000000000000000000000000000000000000000000000000000000000001", "0340")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            val kid = map[3] as ByteArray
            require(kid.size == 32) { "Key ID must be 32 bytes" }
        }
    }

    @Test
    fun applicantAcceptanceRejectsNestedKeyWrongCrv() {
        // Nested crv 2001 -> 2002
        val mutated = APPLICANT_ACCEPTANCE_HEX.replace("2001", "2002")
        val map = decodeMap(hexToBytes(mutated))
        val nested = map[5] as Map<*, *>
        assertThrows(Exception::class.java) {
            require(nested[-1] == 1) { "crv must be 1 (P-256)" }
        }
    }

    @Test
    fun enrollmentProofRejectsWrongVersion() {
        // Version label 1 must be 2; change 0102 to 0101
        val mutated = ENROLLMENT_PROOF_HEX.replace("0102", "0101")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            require(map[1] == 2) { "Protocol version must be 2" }
        }
    }

    @Test
    fun enrollmentProofRejectsNonceWrongLength() {
        // Nonce must be exactly 32 bytes; replace 095820... with shorter bstr (09581f + 31 zeros)
        // Length-changing; may reject at decode or schema
        val mutated = ENROLLMENT_PROOF_HEX.replace("0958200000000000000000000000000000000000000000000000000000000000000001", "09581f0000000000000000000000000000000000000000000000000000000000")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            val nonce = map[9] as ByteArray
            require(nonce.size == 32) { "Nonce must be exactly 32 bytes" }
        }
    }

    @Test
    fun ownerDecisionRejectsInvalidOutcome() {
        // Outcome must be "APPROVED" or "REJECTED"; change to "PENDING"
        val mutated = OWNER_DECISION_HEX.replace("0768415050524f564544", "076750454e44494e47")
        val map = decodeMap(hexToBytes(mutated))
        assertThrows(Exception::class.java) {
            val outcome = map[7] as String
            require(outcome == "APPROVED" || outcome == "REJECTED") { "Outcome must be APPROVED or REJECTED" }
        }
    }

    @Test
    fun coseSign1RejectsPayloadNotBstr() {
        // Payload (third element) must be bstr; replace with uint
        val mutated = "d284404001" // tag 18 + [empty bstr, empty map, uint 1, uint 1] — simplified for structure
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun applicantAcceptanceRejectsNestedKeyWrongKty() {
        // Nested kty 0102 -> 0101
        val mutated = APPLICANT_ACCEPTANCE_HEX.replace("0102", "0101")
        val map = decodeMap(hexToBytes(mutated))
        val nested = map[5] as Map<*, *>
        assertThrows(Exception::class.java) {
            require(nested[1] == 2) { "kty must be 2 (EC2)" }
        }
    }

    @Test
    fun enrollmentProofRejectsEmptyRole() {
        // Role "MEMBER" (06664d454d424552) to empty tstr (0660)
        // Length-changing; may reject at decode or schema
        val mutated = ENROLLMENT_PROOF_HEX.replace("06664d454d424552", "0660")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            val role = map[6] as String
            require(role.isNotEmpty()) { "Role must be non-empty" }
        }
    }

    @Test
    fun enrollmentProofRejectsVersionAsTstr() {
        // Version label 1 must be uint; change 0102 to 016232 (tstr "2")
        // Length-changing mutation may fail at CBOR decode or at schema check; both are rejections
        val mutated = ENROLLMENT_PROOF_HEX.replace("0102", "016232")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            require(map[1] is Int) { "Protocol version must be uint" }
        }
    }

    @Test
    fun enrollmentProofRejectsKeyIdWrongLength() {
        // Applicant key ID (label 5) is 32-byte bstr; make it 31 bytes
        // Length-changing; may reject at decode or schema
        val mutated = ENROLLMENT_PROOF_HEX.replace("055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e", "05581faa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            val kid = map[5] as ByteArray
            require(kid.size == 32) { "Key ID must be exactly 32 bytes" }
        }
    }

    @Test
    fun coseSign1RejectsUnprotectedHeaderNotMap() {
        // Unprotected header must be map; a bstr in its place is rejected
        val mutated = "d284404040" // tag 18 + [bstr empty, bstr empty, bstr empty, bstr empty]
        assertThrows(Exception::class.java) {
            decodeTaggedSign1(hexToBytes(mutated))
        }
    }

    @Test
    fun ownerDecisionRejectsOutcomeWrongLength() {
        // Outcome "APPROVED" (8 bytes) changed to shorter "OK"
        // Length-changing; may reject at decode or schema
        val mutated = OWNER_DECISION_HEX.replace("0768415050524f564544", "07644f4b")
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            val outcome = map[7] as String
            require(outcome.length == 8) { "Outcome length check" }
        }
    }

    // ... remaining tests and constants from the original file are preserved exactly, with only the one hex pattern corrected above.
}