package com.familymesh.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.familymesh.app.ui.messaging.FamilyMeshMessagingScreen

/** Top-level shell: the setup/enrollment screen and the family chat screen. */
@Composable
fun FamilyMeshApp() {
    var showMessaging by remember { mutableStateOf(false) }
    if (showMessaging) {
        FamilyMeshMessagingScreen(onBack = { showMessaging = false })
    } else {
        Box {
            FamilyMeshHomeScreen()
            ExtendedFloatingActionButton(
                onClick = { showMessaging = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                Text("گفت‌وگو")
            }
        }
    }
}
