package com.familymesh.core.storage.family

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familymesh.core.common.domain.FamilyRole
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalMembershipResolverTest {
    private lateinit var context: Context
    private lateinit var database: FamilyMeshDatabase
    private lateinit var resolver: LocalAuthenticatedMembershipResolver

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            FamilyMeshDatabase::class.java,
        ).allowMainThreadQueries().build()
        resolver = LocalAuthenticatedMembershipResolver(
            familySpaceDao = database.familySpaceDao(),
            enrollmentNonceDao = database.enrollmentNonceDao(),
        )
        runBlocking {
            database.familySpaceDao().insertFamilySpace(
                FamilySpaceEntity(
                    id = FAMILY_ID,
                    name = "Test family",
                    createdAtEpochMillis = 1_000L,
                )
            )
            database.familySpaceDao().insertTrustedOwner(
                TrustedInitialOwnerEntity(
                    familySpaceId = FAMILY_ID,
                    ownerMemberId = "owner-member",
                    ownerDeviceKeyId = "owner-device",
                    ownerPublicKeyBase64 = "cHVibGlj",
                    establishedAtEpochMillis = 1_100L,
                    pinnedAtEpochMillis = 1_200L,
                )
            )
            database.enrollmentNonceDao().insertAuthenticatedDevice(
                AuthenticatedFamilyDeviceEntity(
                    familySpaceId = FAMILY_ID,
                    requestId = "request-1",
                    deviceKeyId = "member-device",
                    publicKeyBase64 = "cHVibGlj",
                    role = FamilyRole.MEMBER.name,
                    joinedAtEpochMillis = 1_300L,
                    acceptanceSignatureBase64 = "c2ln",
                )
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun resolvesThePinnedOwnerAsOwner() = runBlocking {
        val actor = resolver.resolveActor(FAMILY_ID, "owner-device")

        assertEquals("owner-member", actor?.memberId)
        assertEquals(FamilyRole.OWNER, actor?.role)
        assertEquals(1_200L, actor?.membershipVersion)
    }

    @Test
    fun resolvesAnAuthenticatedDeviceToItsRecordedRole() = runBlocking {
        val actor = resolver.resolveActor(FAMILY_ID, "member-device")

        assertEquals("request-1", actor?.memberId)
        assertEquals(FamilyRole.MEMBER, actor?.role)
        assertEquals(1_300L, actor?.membershipVersion)
    }

    @Test
    fun refusesAnUnknownDevice() = runBlocking {
        assertNull(resolver.resolveActor(FAMILY_ID, "unknown-device"))
    }

    @Test
    fun refusesAnotherFamilyAndBlankIdentifiers() = runBlocking {
        assertNull(resolver.resolveActor("family-2", "owner-device"))
        assertNull(resolver.resolveActor(FAMILY_ID, ""))
        assertNull(resolver.resolveActor("", "owner-device"))
    }

    private companion object {
        const val FAMILY_ID = "family-1"
        const val DATABASE_NAME = "familymesh-resolver-test.db"
    }
}
