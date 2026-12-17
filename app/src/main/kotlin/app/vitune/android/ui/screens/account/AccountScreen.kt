package app.vitune.android.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.vitune.core.ui.LocalAppearance
import app.vitune.android.utils.semiBold
import app.vitune.android.utils.center

@Composable
fun AccountScreen(onListenTogether: () -> Unit = {}, onFriendActivity: () -> Unit = {}) {
    val (palette, typography) = LocalAppearance.current
    var showSetupNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background0)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText("Your MUSIZZZ account", style = typography.m.semiBold.copy(color = palette.text))
                BasicText(
                    "One place for your music identity.",
                    style = typography.xs.copy(color = palette.textSecondary),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.background2)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BasicText("M", style = typography.m.semiBold.copy(color = palette.accent))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.background2.copy(alpha = 0.98f),
                            palette.background1.copy(alpha = 0.92f)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.055f))
                    ),
                    RoundedCornerShape(30.dp)
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BasicText("♪", style = typography.m.copy(color = palette.accent))
            }
            BasicText(
                "Welcome to MUSIZZZ",
                style = typography.m.semiBold.copy(color = palette.text)
            )
            BasicText(
                "You're listening as a guest",
                style = typography.s.copy(color = palette.textSecondary)
            )
            BasicText(
                "Create an account to keep your profile and music preferences available across your devices.",
                style = typography.xs.copy(color = palette.textSecondary).center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.accent.copy(alpha = 0.30f),
                                palette.accent.copy(alpha = 0.16f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                    .clickable { showSetupNotice = true }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "Create an account",
                    style = typography.s.semiBold.copy(color = palette.text)
                )
            }
            BasicText(
                "Already have an account? Sign in",
                style = typography.xs.semiBold.copy(color = palette.accent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showSetupNotice = true }
                    .padding(8.dp)
            )
        }

        BasicText(
            "Your account features",
            style = typography.m.semiBold.copy(color = palette.text)
        )

        AccountFeatureRow("☁", "Cloud sync", "Keep supported playlists and preferences in sync")
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(palette.accent.copy(alpha = 0.16f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                .clickable(onClick = onListenTogether).padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText("Open Listen Together  →", style = typography.s.semiBold.copy(color = palette.accent))
        }
        AccountFeatureRow("♫", "Listening statistics", "Your top tracks, artists and listening trends")
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(palette.accent.copy(alpha = 0.13f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                .clickable(onClick = onFriendActivity).padding(2.dp)
        ) { AccountFeatureRow("♧", "Friend Activity", "Add friends with codes and share what you're listening to") }
        AccountFeatureRow("◈", "Privacy & security", "Control your account, visibility and data")

        Spacer(modifier = Modifier.weight(1f))
        BasicText(
            "Guest mode stays free to use. No account is required to play music.",
            style = typography.xs.copy(color = palette.textSecondary).center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showSetupNotice) {
        Dialog(onDismissRequest = { showSetupNotice = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.background2, palette.background1)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicText("Account setup", style = typography.m.semiBold.copy(color = palette.text))
                BasicText(
                    "The account screen design is in place. Secure sign-in and cloud services still need to be connected before account creation can be enabled.",
                    style = typography.s.copy(color = palette.textSecondary)
                )
                BasicText(
                    "Continue as guest",
                    style = typography.s.semiBold.copy(color = palette.accent),
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showSetupNotice = false }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun AccountFeatureRow(
    icon: String,
    title: String,
    description: String,
) {
    val (palette, typography) = LocalAppearance.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.background2.copy(alpha = 0.82f),
                        palette.background1.copy(alpha = 0.76f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(palette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            BasicText(icon, style = typography.m.semiBold.copy(color = palette.accent))
        }
        Column(modifier = Modifier.weight(1f)) {
            BasicText(title, style = typography.s.semiBold.copy(color = palette.text))
            BasicText(
                description,
                style = typography.xs.copy(color = palette.textSecondary),
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}
