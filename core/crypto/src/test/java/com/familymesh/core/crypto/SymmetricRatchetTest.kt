package com.familymesh.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SymmetricRatchetTest {

    private val conversationKey = ByteArray(SymmetricRatchet.MESSAGE_KEY_LENGTH_BYTES) { it.toByte() }

    @Test
    fun bothDevicesDeriveTheSameDirectionChain() {
        val senderSide = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")
        val recipientSide = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")

        assertArrayEquals(senderSide, recipientSide)
        assertEquals(SymmetricRatchet.MESSAGE_KEY_LENGTH_BYTES, senderSide.size)
    }

    @Test
    fun theTwoDirectionsDeriveDifferentChains() {
        val forward = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")
        val backward = SymmetricRatchet.directionChainKey(conversationKey, "device-b", "device-a")

        assertNotEquals(forward.toList(), backward.toList())
    }

    @Test
    fun everyCounterGetsItsOwnMessageKey() {
        val chain = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")

        val first = SymmetricRatchet.advance(chain, 0, 0).messageKeyBytes
        val afterOne = SymmetricRatchet.advance(chain, 0, 1)
        val second = afterOne.messageKeyBytes
        val chainAtOne = SymmetricRatchet.advance(chain, 0, 0).nextChainKeyBytes
        val sameChainAtOne = SymmetricRatchet.advance(chainAtOne, 1, 1).messageKeyBytes

        assertNotEquals(first.toList(), second.toList())
        assertArrayEquals(second, sameChainAtOne)
    }

    @Test
    fun theChainMovesForwardWithEachMessage() {
        val chain = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")

        val step = SymmetricRatchet.advance(chain, 0, 3)

        assertEquals(3, step.counter)
        assertEquals(4, step.nextCounter)
        assertArrayEquals(SymmetricRatchet.advance(chain, 0, 3).messageKeyBytes, step.messageKeyBytes)
        assertNotEquals(
            SymmetricRatchet.advance(chain, 0, 2).messageKeyBytes.toList(),
            step.messageKeyBytes.toList(),
        )
        assertNotEquals(chain.toList(), step.nextChainKeyBytes.toList())
    }

    @Test
    fun movingToTheSameCounterIsIdempotent() {
        val chain = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")

        val atZero = SymmetricRatchet.advance(chain, 0, 0)
        val afterThree = SymmetricRatchet.advance(chain, 3, 3)

        assertArrayEquals(SymmetricRatchet.messageKey(chain, 0), atZero.messageKeyBytes)
        assertEquals(0, atZero.counter)
        assertThrows(IllegalArgumentException::class.java) {
            SymmetricRatchet.advance(chain, 3, 2)
        }
        assertEquals(4, afterThree.nextCounter)
    }

    @Test
    fun skippingTooFarIsRefused() {
        val chain = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")

        assertThrows(IllegalArgumentException::class.java) {
            SymmetricRatchet.advance(chain, 0, SymmetricRatchet.MAX_SKIP_MESSAGES + 1)
        }
    }

    @Test
    fun invalidInputsAreRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            SymmetricRatchet.directionChainKey(ByteArray(16), "device-a", "device-b")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-a")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SymmetricRatchet.messageKey(ByteArray(16), 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SymmetricRatchet.messageKey(ByteArray(SymmetricRatchet.MESSAGE_KEY_LENGTH_BYTES), -1)
        }
    }

    @Test
    fun stepBytesAreCopies() {
        val chain = SymmetricRatchet.directionChainKey(conversationKey, "device-a", "device-b")
        val step = SymmetricRatchet.advance(chain, 0, 0)
        val messageKey = step.messageKeyBytes
        val nextChainKey = step.nextChainKeyBytes
        messageKey[0] = (messageKey[0].toInt() xor 0x01).toByte()
        nextChainKey[0] = (nextChainKey[0].toInt() xor 0x01).toByte()

        assertNotEquals(messageKey.toList(), step.messageKeyBytes.toList())
        assertNotEquals(nextChainKey.toList(), step.nextChainKeyBytes.toList())
    }
}
