package com.familymesh.core.storage.family

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs every supported migration against a historical schema this test builds
 * itself.
 *
 * The historical databases are created from the statements the migration chain
 * assumes, then opened through Room so the real migrations execute. This does
 * not prove the statements match an authentic historical export; the exported
 * schema snapshots remain the reference for that.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FamilyMeshMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        for (version in 1..16) {
            context.deleteDatabase(databaseName(version))
        }
    }

    @Test
    fun everySupportedStartVersion_migratesToCurrentAndPreservesRowsAndConstraints() {
        for (startVersion in 1..16) {
            val name = databaseName(startVersion)
            context.deleteDatabase(name)

            val fixture = createHistoricalDatabase(name, startVersion)
            try {
                seedRows(fixture.writableDatabase, startVersion)
            } finally {
                fixture.close()
            }

            val migrated = Room.databaseBuilder(
                context,
                FamilyMeshDatabase::class.java,
                name,
            ).addMigrations(*FamilyMeshDatabase.migrationsForTesting())
                .allowMainThreadQueries()
                .build()
            try {
                val database = migrated.openHelper.writableDatabase
                assertEquals(1, count(database, "family_spaces"))
                assertEquals(1, count(database, "family_members"))
                assertEquals(
                    1_000L,
                    scalarLong(
                        database,
                        "SELECT createdAtEpochMillis FROM family_spaces WHERE id = 'family-$startVersion'",
                    ),
                )
                assertEquals(if (startVersion >= 2) 1 else 0, count(database, "consumed_enrollment_nonces"))
                assertEquals(if (startVersion >= 3) 1 else 0, count(database, "pending_enrollment_requests"))
                assertEquals(if (startVersion >= 4) 1 else 0, count(database, "initial_owner_trust"))
                assertEquals(if (startVersion >= 5) 1 else 0, count(database, "trusted_initial_owners"))
                assertEquals(if (startVersion >= 6) 1 else 0, count(database, "enrollment_decisions"))
                assertEquals(if (startVersion >= 7) 1 else 0, count(database, "authenticated_family_devices"))
                assertEquals(0, count(database, "conversations"))
                assertEquals(0, count(database, "chat_messages"))
                assertEquals(0, count(database, "peer_agreement_keys"))
                assertEquals(0, count(database, "family_invitations"))
                assertEquals(if (startVersion >= 10) 1 else 0, count(database, "received_invitations"))
                if (startVersion >= 10) {
                    assertEquals(
                        if (startVersion >= 12) "FMIV1.seeded" else null,
                        scalarText(
                            database,
                            "SELECT invitationText FROM received_invitations " +
                                "WHERE invitationId = 'received-$startVersion'",
                        ),
                    )
                }
                if (startVersion >= 14) {
                    assertEquals(
                        "Preserved applicant",
                        scalarText(
                            database,
                            "SELECT displayName FROM pending_enrollment_requests " +
                                "WHERE requestId = 'pending-$startVersion'",
                        ),
                    )
                    assertEquals(
                        "Preserved device",
                        scalarText(
                            database,
                            "SELECT displayName FROM authenticated_family_devices " +
                                "WHERE requestId = 'authenticated-$startVersion'",
                        ),
                    )
                    // A row written before v16 arrives unbound: the migration
                    // invents no invitation for it (ADR 0037); a v16 row keeps
                    // the invitation it was bound to.
                    assertEquals(
                        if (startVersion >= 16) "invitation-$startVersion" else "",
                        scalarText(
                            database,
                            "SELECT invitationId FROM pending_enrollment_requests " +
                                "WHERE requestId = 'pending-$startVersion'",
                        ),
                    )
                }
                assertEquals(0, count(database, "conversation_chains"))
                assertEquals(0, count(database, "owner_issued_decisions"))
                assertFinalConstraints(database, startVersion)
            } finally {
                migrated.close()
                context.deleteDatabase(name)
            }
        }
    }

    private fun createHistoricalDatabase(name: String, version: Int): SupportSQLiteOpenHelper {
        val callback = object : SupportSQLiteOpenHelper.Callback(version) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                db.setForeignKeyConstraintsEnabled(true)
            }

            override fun onCreate(db: SupportSQLiteDatabase) {
                createSchema(db, version)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                throw AssertionError("The fixture must be created at its start version.")
            }

            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                throw AssertionError("The fixture must not be downgraded.")
            }
        }
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(callback)
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        helper.writableDatabase
        return helper
    }

    private fun createSchema(database: SupportSQLiteDatabase, version: Int) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS family_spaces (" +
                "id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL)"
        )
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS family_members (" +
                "id TEXT NOT NULL PRIMARY KEY, familySpaceId TEXT NOT NULL, displayName TEXT NOT NULL, " +
                "role TEXT NOT NULL, joinedAtEpochMillis INTEGER NOT NULL, " +
                "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_family_members_familySpaceId " +
                "ON family_members(familySpaceId)"
        )

        if (version >= 2) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS consumed_enrollment_nonces (" +
                    "nonceDigest TEXT NOT NULL PRIMARY KEY, familySpaceId TEXT NOT NULL, " +
                    "requestId TEXT NOT NULL, consumedAtEpochMillis INTEGER NOT NULL, " +
                    "expiresAtEpochMillis INTEGER NOT NULL)"
            )
        }
        if (version >= 3) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS pending_enrollment_requests (" +
                    "requestId TEXT NOT NULL, familySpaceId TEXT NOT NULL, deviceKeyId TEXT NOT NULL, " +
                    "requestedRole TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, " +
                    "expiresAtEpochMillis INTEGER NOT NULL, receivedAtEpochMillis INTEGER NOT NULL" +
                    (if (version >= 14) ", displayName TEXT NOT NULL DEFAULT ''" else "") +
                    (if (version >= 16) ", invitationId TEXT NOT NULL DEFAULT ''" else "") +
                    ", " +
                    "PRIMARY KEY(familySpaceId, requestId), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_pending_enrollment_requests_receivedAtEpochMillis " +
                    "ON pending_enrollment_requests(receivedAtEpochMillis)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_pending_enrollment_requests_deviceKeyId " +
                    "ON pending_enrollment_requests(deviceKeyId)"
            )
        }
        if (version >= 4) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS initial_owner_trust (" +
                    "familySpaceId TEXT NOT NULL PRIMARY KEY, ownerMemberId TEXT NOT NULL, " +
                    "ownerDeviceKeyId TEXT NOT NULL, establishedAtEpochMillis INTEGER NOT NULL, " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_initial_owner_trust_ownerDeviceKeyId " +
                    "ON initial_owner_trust(ownerDeviceKeyId)"
            )
        }
        if (version >= 5) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS trusted_initial_owners (" +
                    "familySpaceId TEXT NOT NULL PRIMARY KEY, ownerMemberId TEXT NOT NULL, " +
                    "ownerDeviceKeyId TEXT NOT NULL, ownerPublicKeyBase64 TEXT NOT NULL, " +
                    "establishedAtEpochMillis INTEGER NOT NULL, pinnedAtEpochMillis INTEGER NOT NULL)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_trusted_initial_owners_ownerDeviceKeyId " +
                    "ON trusted_initial_owners(ownerDeviceKeyId)"
            )
        }
        if (version >= 6) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS enrollment_decisions (" +
                    "familySpaceId TEXT NOT NULL, requestId TEXT NOT NULL, applicantDeviceKeyId TEXT NOT NULL, " +
                    "ownerDeviceKeyId TEXT NOT NULL, outcome TEXT NOT NULL, decidedAtEpochMillis INTEGER NOT NULL, " +
                    "signatureBase64 TEXT NOT NULL, recordedAtEpochMillis INTEGER NOT NULL, " +
                    "PRIMARY KEY(familySpaceId, requestId), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_enrollment_decisions_ownerDeviceKeyId " +
                    "ON enrollment_decisions(ownerDeviceKeyId)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_enrollment_decisions_recordedAtEpochMillis " +
                    "ON enrollment_decisions(recordedAtEpochMillis)"
            )
        }
        if (version >= 7) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS authenticated_family_devices (" +
                    "familySpaceId TEXT NOT NULL, requestId TEXT NOT NULL, deviceKeyId TEXT NOT NULL, " +
                    "publicKeyBase64 TEXT NOT NULL, role TEXT NOT NULL, joinedAtEpochMillis INTEGER NOT NULL, " +
                    "acceptanceSignatureBase64 TEXT NOT NULL" +
                    (if (version >= 14) ", displayName TEXT NOT NULL DEFAULT ''" else "") +
                    ", PRIMARY KEY(familySpaceId, requestId), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "index_authenticated_family_devices_familySpaceId_deviceKeyId " +
                    "ON authenticated_family_devices(familySpaceId, deviceKeyId)"
            )
        }
        if (version >= 8) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS conversations (" +
                    "conversationId TEXT NOT NULL, familySpaceId TEXT NOT NULL, " +
                    "peerDeviceKeyId TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, " +
                    "PRIMARY KEY(familySpaceId, peerDeviceKeyId), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_conversations_conversationId " +
                    "ON conversations(conversationId)"
            )
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS chat_messages (" +
                    "id TEXT NOT NULL, conversationId TEXT NOT NULL, familySpaceId TEXT NOT NULL, " +
                    "senderDeviceKeyId TEXT NOT NULL, recipientDeviceKeyId TEXT NOT NULL, " +
                    "body TEXT NOT NULL, sentAtEpochMillis INTEGER NOT NULL, deliveryState TEXT NOT NULL, " +
                    "outgoing INTEGER NOT NULL" +
                    (if (version >= 15) {
                        ", attachmentKind TEXT, fileName TEXT, attachmentByteCount INTEGER"
                    } else {
                        ""
                    }) +
                    ", PRIMARY KEY(id), " +
                    "FOREIGN KEY(conversationId) REFERENCES conversations(conversationId) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_chat_messages_conversationId_sentAtEpochMillis " +
                    "ON chat_messages(conversationId, sentAtEpochMillis)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_chat_messages_senderDeviceKeyId " +
                    "ON chat_messages(senderDeviceKeyId)"
            )
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS peer_agreement_keys (" +
                    "familySpaceId TEXT NOT NULL, deviceKeyId TEXT NOT NULL, agreementKeyId TEXT NOT NULL, " +
                    "publicKeyBase64 TEXT NOT NULL, verifiedAtEpochMillis INTEGER NOT NULL, " +
                    "PRIMARY KEY(familySpaceId, deviceKeyId), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_peer_agreement_keys_agreementKeyId " +
                    "ON peer_agreement_keys(agreementKeyId)"
            )
        }
        if (version >= 9) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS family_invitations (" +
                    "id TEXT NOT NULL, familySpaceId TEXT NOT NULL, role TEXT NOT NULL, " +
                    "createdAtEpochMillis INTEGER NOT NULL, expiresAtEpochMillis INTEGER NOT NULL, " +
                    "state TEXT NOT NULL, redeemedByDeviceKeyId TEXT, redeemedAtEpochMillis INTEGER, " +
                    "PRIMARY KEY(id), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_family_invitations_familySpaceId_createdAtEpochMillis " +
                    "ON family_invitations(familySpaceId, createdAtEpochMillis)"
            )
        }
        if (version >= 10) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS received_invitations (" +
                    "familySpaceId TEXT NOT NULL, invitationId TEXT NOT NULL, role TEXT NOT NULL, " +
                    "expiresAtEpochMillis INTEGER NOT NULL, inviterDeviceKeyId TEXT NOT NULL, " +
                    "inviterKeyFingerprint TEXT NOT NULL, confirmedAtEpochMillis INTEGER NOT NULL" +
                    (if (version >= 12) ", invitationText TEXT" else "") +
                    ", PRIMARY KEY(familySpaceId, invitationId))"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_received_invitations_inviterDeviceKeyId " +
                    "ON received_invitations(inviterDeviceKeyId)"
            )
        }
        if (version >= 11) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS conversation_chains (" +
                    "familySpaceId TEXT NOT NULL, peerDeviceKeyId TEXT NOT NULL, " +
                    "direction TEXT NOT NULL, chainKeyBase64 TEXT NOT NULL, nextCounter INTEGER NOT NULL, " +
                    "PRIMARY KEY(familySpaceId, peerDeviceKeyId, direction), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_conversation_chains_familySpaceId " +
                    "ON conversation_chains(familySpaceId)"
            )
        }
        if (version >= 13) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS owner_issued_decisions (" +
                    "familySpaceId TEXT NOT NULL, requestId TEXT NOT NULL, " +
                    "applicantDeviceKeyId TEXT NOT NULL, ownerDeviceKeyId TEXT NOT NULL, " +
                    "outcome TEXT NOT NULL, decidedAtEpochMillis INTEGER NOT NULL, " +
                    "decisionText TEXT NOT NULL, recordedAtEpochMillis INTEGER NOT NULL" +
                    (if (version >= 16) ", invitationId TEXT NOT NULL DEFAULT ''" else "") +
                    ", PRIMARY KEY(familySpaceId, requestId), " +
                    "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS " +
                    "index_owner_issued_decisions_familySpaceId_recordedAtEpochMillis " +
                    "ON owner_issued_decisions(familySpaceId, recordedAtEpochMillis)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_owner_issued_decisions_ownerDeviceKeyId " +
                    "ON owner_issued_decisions(ownerDeviceKeyId)"
            )
        }
    }

    private fun seedRows(database: SupportSQLiteDatabase, version: Int) {
        database.execSQL(
            "INSERT INTO family_spaces (id, name, createdAtEpochMillis) VALUES (?, ?, ?)",
            arrayOf("family-$version", "Preserved family", 1_000L),
        )
        database.execSQL(
            "INSERT INTO family_members (id, familySpaceId, displayName, role, joinedAtEpochMillis) " +
                "VALUES (?, ?, ?, ?, ?)",
            arrayOf("member-$version", "family-$version", "Preserved member", "OWNER", 1_100L),
        )
        if (version >= 2) {
            database.execSQL(
                "INSERT INTO consumed_enrollment_nonces VALUES (?, ?, ?, ?, ?)",
                arrayOf("nonce-$version", "family-$version", "nonce-request-$version", 1_200L, 9_000L),
            )
        }
        if (version >= 3) {
            val values = mutableListOf<Any?>(
                "pending-$version", "family-$version", "device-$version", "MEMBER", 1_300L, 8_000L, 1_400L,
            )
            var columns = ""
            var placeholders = ""
            if (version >= 14) {
                columns += ", displayName"
                placeholders += ", ?"
                values.add("Preserved applicant")
            }
            if (version >= 16) {
                columns += ", invitationId"
                placeholders += ", ?"
                values.add("invitation-$version")
            }
            database.execSQL(
                "INSERT INTO pending_enrollment_requests " +
                    "(requestId, familySpaceId, deviceKeyId, requestedRole, " +
                    "createdAtEpochMillis, expiresAtEpochMillis, receivedAtEpochMillis" +
                    "$columns) VALUES (?, ?, ?, ?, ?, ?, ?$placeholders)",
                values.toTypedArray(),
            )
        }
        if (version >= 4) {
            database.execSQL(
                "INSERT INTO initial_owner_trust VALUES (?, ?, ?, ?)",
                arrayOf("family-$version", "member-$version", "owner-device-$version", 1_500L),
            )
        }
        if (version >= 5) {
            database.execSQL(
                "INSERT INTO trusted_initial_owners VALUES (?, ?, ?, ?, ?, ?)",
                arrayOf("family-$version", "member-$version", "trusted-device-$version", "cHVibGlj", 1_500L, 1_600L),
            )
        }
        if (version >= 6) {
            database.execSQL(
                "INSERT INTO enrollment_decisions VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf("family-$version", "decision-$version", "applicant-$version", "owner-$version", "APPROVED", 1_700L, "c2ln", 1_800L),
            )
        }
        if (version >= 7) {
            val values = mutableListOf<Any?>(
                "family-$version", "authenticated-$version", "authenticated-device-$version",
                "cHVibGlj", "MEMBER", 1_900L, "c2ln",
            )
            val nameColumn = if (version >= 14) ", displayName" else ""
            val namePlaceholder = if (version >= 14) ", ?" else ""
            if (version >= 14) values.add("Preserved device")
            database.execSQL(
                "INSERT INTO authenticated_family_devices " +
                    "(familySpaceId, requestId, deviceKeyId, publicKeyBase64, role, " +
                    "joinedAtEpochMillis, acceptanceSignatureBase64$nameColumn) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?$namePlaceholder)",
                values.toTypedArray(),
            )
        }
        if (version >= 10) {
            val values = mutableListOf<Any?>(
                "family-$version",
                "received-$version",
                "MEMBER",
                8_100L,
                "inviter-$version",
                "fingerprint-$version",
                2_100L,
            )
            val textColumn = if (version >= 12) ", invitationText" else ""
            val textPlaceholder = if (version >= 12) ", ?" else ""
            if (version >= 12) values.add("FMIV1.seeded")
            database.execSQL(
                "INSERT INTO received_invitations (familySpaceId, invitationId, role, " +
                    "expiresAtEpochMillis, inviterDeviceKeyId, inviterKeyFingerprint, " +
                    "confirmedAtEpochMillis$textColumn) VALUES (?, ?, ?, ?, ?, ?, ?$textPlaceholder)",
                values.toTypedArray(),
            )
        }
    }

    private fun assertFinalConstraints(database: SupportSQLiteDatabase, startVersion: Int) {
        val expectedIndices = listOf(
            "index_family_members_familySpaceId",
            "index_pending_enrollment_requests_receivedAtEpochMillis",
            "index_pending_enrollment_requests_deviceKeyId",
            "index_initial_owner_trust_ownerDeviceKeyId",
            "index_trusted_initial_owners_ownerDeviceKeyId",
            "index_enrollment_decisions_ownerDeviceKeyId",
            "index_enrollment_decisions_recordedAtEpochMillis",
            "index_authenticated_family_devices_familySpaceId_deviceKeyId",
            "index_conversations_conversationId",
            "index_chat_messages_conversationId_sentAtEpochMillis",
            "index_chat_messages_senderDeviceKeyId",
            "index_peer_agreement_keys_agreementKeyId",
            "index_family_invitations_familySpaceId_createdAtEpochMillis",
            "index_received_invitations_inviterDeviceKeyId",
            "index_conversation_chains_familySpaceId",
            "index_owner_issued_decisions_familySpaceId_recordedAtEpochMillis",
            "index_owner_issued_decisions_ownerDeviceKeyId",
        )
        expectedIndices.forEach { indexName ->
            assertEquals(
                1,
                scalarLong(
                    database,
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = '$indexName'",
                ),
            )
        }

        val uniqueDeviceIndex = database
            .query("PRAGMA index_list('authenticated_family_devices')")
            .use { cursor ->
                var found = false
                while (cursor.moveToNext()) {
                    val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    val unique = cursor.getInt(cursor.getColumnIndexOrThrow("unique")) == 1
                    if (name ==
                        "index_authenticated_family_devices_familySpaceId_deviceKeyId" && unique
                    ) {
                        found = true
                    }
                }
                found
            }
        assertTrue("Authenticated device family/key index must remain unique", uniqueDeviceIndex)

        if (startVersion < 7) {
            database.execSQL(
                "INSERT INTO authenticated_family_devices " +
                    "(familySpaceId, requestId, deviceKeyId, publicKeyBase64, role, " +
                    "joinedAtEpochMillis, acceptanceSignatureBase64) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf("family-$startVersion", "migration-test-device", "authenticated-device-$startVersion", "cHVibGlj", "MEMBER", 1_950L, "c2ln"),
            )
        }
        try {
            database.execSQL(
                "INSERT INTO authenticated_family_devices " +
                    "(familySpaceId, requestId, deviceKeyId, publicKeyBase64, role, " +
                    "joinedAtEpochMillis, acceptanceSignatureBase64) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf("family-$startVersion", "duplicate-device", "authenticated-device-$startVersion", "cHVibGlj", "MEMBER", 2_000L, "c2ln"),
            )
            throw AssertionError("Expected unique family/device constraint to reject duplicate device.")
        } catch (_: SQLiteConstraintException) {
            // Expected: the unique composite index is enforced by SQLite.
        }

        database.execSQL("DELETE FROM family_spaces WHERE id LIKE 'family-%'")
        listOf(
            "family_members",
            "pending_enrollment_requests",
            "initial_owner_trust",
            "enrollment_decisions",
            "authenticated_family_devices",
            "conversations",
            "chat_messages",
            "peer_agreement_keys",
            "family_invitations",
            "owner_issued_decisions",
        ).forEach { table -> assertEquals(0, count(database, table)) }
        // Historical v5 intentionally has no FK, so this row survives family deletion.
        assertEquals(if (startVersion >= 5) 1 else 0, count(database, "trusted_initial_owners"))
    }

    private fun count(database: SupportSQLiteDatabase, table: String): Int =
        scalarLong(database, "SELECT COUNT(*) FROM $table").toInt()

    private fun scalarLong(database: SupportSQLiteDatabase, sql: String): Long =
        database.query(sql).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getLong(0)
        }

    private fun scalarText(database: SupportSQLiteDatabase, sql: String): String? =
        database.query(sql).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getString(0)
        }

    private fun databaseName(version: Int): String = "familymesh-migration-v$version.db"
}
