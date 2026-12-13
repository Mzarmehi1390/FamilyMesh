package com.familymesh.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A launch smoke test: the real [MainActivity] must reach its first composed
 * frame without throwing.
 *
 * A crash that only shows on a device shows here too, with its stack trace in
 * the CI log, because this test launches the activity itself over the real
 * graph — Koin, Room, DataStore, and every composition local the activity's
 * own `setContent` provides — the way the launcher starts the app.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = FamilyMeshApplication::class)
class FamilyMeshAppSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivityComposesItsFirstFrame() {
        composeRule.waitForIdle()
    }
}
