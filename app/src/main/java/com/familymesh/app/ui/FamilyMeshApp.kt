package com.familymesh.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.familymesh.app.ui.invitations.FamilyMeshInvitationsScreen
import com.familymesh.app.ui.messaging.FamilyMeshMessagingScreen

/** Top-level shell: setup/enrollment, family chat, and invitations. */
@Composable
fun FamilyMeshApp() {
    var screen by remember { mutableStateOf(Screen.SETUP) }
    when (screen) {
        Screen.SETUP -> Box {
            FamilyMeshHomeScreen()
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                ExtendedFloatingActionButton(
                    onClick = { screen = Screen.MESSAGING },
                ) {
                    Text("گفت‌وگو")
                }
                ExtendedFloatingActionButton(
                    onClick = { screen = Screen.INVITATIONS },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text("دعوت‌نامه")
                }
            }
        }
        Screen.MESSAGING -> FamilyMeshMessagingScreen(onBack = { screen = Screen.SETUP })
        Screen.INVITATIONS -> FamilyMeshInvitationsScreen(onBack = { screen = Screen.SETUP })
    }
}

private enum class Screen {
    SETUP,
    MESSAGING,
    INVITATIONS,
}
