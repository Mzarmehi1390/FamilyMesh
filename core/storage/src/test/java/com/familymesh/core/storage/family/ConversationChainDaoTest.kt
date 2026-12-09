package com.familymesh.core.storage.family

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.RatchetDirection
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ConversationChainDaoTest {
    private lateinit var context: Context
    private lateinit var database: FamilyMeshDatabase
    private lateinit var repository: RoomConversationChainRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            FamilyMeshDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomConversationChainRepository(database.conversationChainDao())
        runBlocking {
            database.familySpaceDao().insertFamilySpace(
                FamilySpaceEntity(FAMILY_ID, "Test family", 1_000L)
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun aChainIsCreatedOnceAndThenUpdated() = runBlocking {
        val send = chain(RatchetDirection.SEND, nextCounter = 0)
        assertTrue(repository.insertChain(send))
        assertFalse(repository.insertChain(send.copy(nextCounter = 7)))
        assertEquals(0, repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.SEND)?.nextCounter)

        assertTrue(
            repository.updateChain(
                send.copy(chainKeyBase64 = "second-key", nextCounter = 1)
            )
        )
        val stored = repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.SEND)
        assertEquals("second-key", stored?.chainKeyBase64)
        assertEquals(1, stored?.nextCounter)
    }

    @Test
    fun theTwoDirectionsAreStoredSeparately() = runBlocking {
        repository.insertChain(chain(RatchetDirection.SEND, nextCounter = 2))
        repository.insertChain(chain(RatchetDirection.RECEIVE, nextCounter = 5))

        assertEquals(
            2,
            repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.SEND)?.nextCounter,
        )
        assertEquals(
            5,
            repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.RECEIVE)?.nextCounter,
        )
    }

    @Test
    fun updatingAMissingChainReportsFailure() = runBlocking {
        assertFalse(repository.updateChain(chain(RatchetDirection.RECEIVE, nextCounter = 1)))
        assertNull(repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.RECEIVE))
    }

    @Test
    fun deletingTheConversationsChainsRemovesBothDirections() = runBlocking {
        repository.insertChain(chain(RatchetDirection.SEND, nextCounter = 2))
        repository.insertChain(chain(RatchetDirection.RECEIVE, nextCounter = 5))

        assertTrue(repository.deleteChains(FAMILY_ID, PEER_ID))

        assertNull(repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.SEND))
        assertNull(repository.findChain(FAMILY_ID, PEER_ID, RatchetDirection.RECEIVE))
        assertFalse(repository.deleteChains(FAMILY_ID, PEER_ID))
    }

    private fun chain(
        direction: RatchetDirection,
        nextCounter: Int,
    ) = ConversationChainState(
        familySpaceId = FAMILY_ID,
        peerDeviceKeyId = PEER_ID,
        direction = direction,
        chainKeyBase64 = "first-key",
        nextCounter = nextCounter,
    )

    private companion object {
        const val FAMILY_ID = "family-1"
        const val PEER_ID = "device-b"
        const val DATABASE_NAME = "familymesh-chain-test.db"
    }
}
