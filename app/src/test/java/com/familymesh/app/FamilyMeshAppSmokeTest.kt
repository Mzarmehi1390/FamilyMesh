package com.familymesh.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.familymesh.app.ui.FamilyMeshApp
import com.familymesh.core.designsystem.FamilyMeshTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A launch smoke test: the app must compose its first frame without throwing.
 *
 * A crash that only shows on a device shows here too, with its stack trace in
 * the CI log, because this test runs the real graph — Koin, Room, DataStore,
 * and the whole first screen — the way `FamilyMeshApplication` starts it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = FamilyMeshApplication::class)
class FamilyMeshAppSmokeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appComposesItsFirstFrame() {
        composeRule.setContent {
            FamilyMeshTheme {
                FamilyMeshApp()
            }
        }
        composeRule.waitForIdle()
    }
}
