package com.familymesh.core.common.domain

import kotlinx.coroutines.flow.Flow

/**
 * The appearance choices the app keeps on this device: the language every
 * screen reads, the theme mode, and whether the welcome screen has done its
 * job. Nothing here is family state; it is local to this installation.
 */
interface AppearanceSettings {
    /** `fa` or `en`, the code the resources switch on. */
    fun observeLanguage(): Flow<String>

    suspend fun setLanguage(code: String)

    /** `system`, `light`, or `dark`. */
    fun observeThemeMode(): Flow<String>

    suspend fun setThemeMode(mode: String)

    fun observeWelcomeDone(): Flow<Boolean>

    suspend fun setWelcomeDone()

    companion object {
        const val LANGUAGE_FA = "fa"
        const val LANGUAGE_EN = "en"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
