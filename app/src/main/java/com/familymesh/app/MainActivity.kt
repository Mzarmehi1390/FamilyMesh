package com.familymesh.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import com.familymesh.app.ui.FamilyMeshApp
import com.familymesh.core.designsystem.FamilyMeshTheme

/** A FragmentActivity so the biometric prompt can host its fragment. */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FamilyMeshTheme {
                FamilyMeshApp()
            }
        }
    }
}
