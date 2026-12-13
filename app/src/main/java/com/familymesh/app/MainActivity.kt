package com.familymesh.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import com.familymesh.app.ui.FamilyMeshApp
import com.familymesh.core.common.domain.AppearanceSettings
import com.familymesh.core.designsystem.FamilyMeshTheme
import org.koin.compose.koinInject

/** A FragmentActivity so the biometric prompt can host its fragment. */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // The theme follows the app's own choice first: light, dark, or the
            // system, decided on the welcome screen and in settings.
            val appearance: AppearanceSettings = koinInject()
            val themeMode by appearance.observeThemeMode()
                .collectAsState(initial = AppearanceSettings.THEME_SYSTEM)
            FamilyMeshTheme(
                darkTheme = when (themeMode) {
                    AppearanceSettings.THEME_LIGHT -> false
                    AppearanceSettings.THEME_DARK -> true
                    else -> isSystemInDarkTheme()
                },
            ) {
                FamilyMeshApp()
            }
        }
    }
}
