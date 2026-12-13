package app.vitune.android.ui.screens.welcome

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WelcomeBackground = Color(0xFF050609)
private val WelcomeBlue = Color(0xFFB9DFFF)
private val WelcomeMuted = Color(0xFF9AAFC0)
private val WelcomeCard = Color(0xAA151B24)

enum class WelcomeStyle {
    MaterialYou,
    Dynamic,
    PureBlack
}

@Composable
fun WelcomeExperience(
    onComplete: () -> Unit,
    onStyleSelected: (WelcomeStyle) -> Unit
) {
    var choosingStyle by remember { mutableStateOf(false) }
    var selectedStyle by remember { mutableStateOf(WelcomeStyle.MaterialYou) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF090D14), WelcomeBackground, Color(0xFF030405))
                )
            )
            .padding(horizontal = 28.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x2675BFFF), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            if (!choosingStyle) {
                BasicText(
                    text = "Welcome to",
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeBlue,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = "MUSIZZZ.",
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeBlue,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                )
                Spacer(Modifier.height(12.dp))
                BasicText(
                    text = "Your music. Your experience. Your style.",
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeMuted,
                        fontSize = 14.sp
                    )
                )
                Spacer(Modifier.height(42.dp))
                WelcomeAction(
                    text = "Enter MUSIZZZ",
                    onClick = { choosingStyle = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
                BasicText(
                    text = "New to MUSIZZZ?",
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "Choose the style you want  ›",
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { choosingStyle = true }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeMuted,
                        fontSize = 14.sp
                    )
                )
            } else {
                BasicText(
                    text = "Make it yours.",
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeBlue,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(Modifier.height(8.dp))
                BasicText(
                    text = "Choose an appearance for MUSIZZZ.",
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeMuted,
                        fontSize = 14.sp
                    )
                )
                Spacer(Modifier.height(28.dp))
                WelcomeStyle.entries.forEach { style ->
                    val title = when (style) {
                        WelcomeStyle.MaterialYou -> "Material You"
                        WelcomeStyle.Dynamic -> "Dynamic Colours"
                        WelcomeStyle.PureBlack -> "Pure Black"
                    }
                    val description = when (style) {
                        WelcomeStyle.MaterialYou -> "Expressive Material colours and shapes."
                        WelcomeStyle.Dynamic -> "Colours that adapt to your device."
                        WelcomeStyle.PureBlack -> "Deep black surfaces with cool blue accents."
                    }
                    val selected = selectedStyle == style
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) Color(0xAA193149) else WelcomeCard)
                            .border(
                                width = 1.dp,
                                color = if (selected) WelcomeBlue.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedStyle = style }
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = title,
                                    style = androidx.compose.ui.text.TextStyle(
                                        color = WelcomeBlue,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Spacer(Modifier.height(5.dp))
                                BasicText(
                                    text = description,
                                    style = androidx.compose.ui.text.TextStyle(
                                        color = WelcomeMuted,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(WelcomeBlue)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                WelcomeAction(
                    text = "Continue",
                    onClick = {
                        onStyleSelected(selectedStyle)
                        onComplete()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                BasicText(
                    text = "Back",
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { choosingStyle = false }
                        .padding(16.dp),
                    style = androidx.compose.ui.text.TextStyle(
                        color = WelcomeMuted,
                        fontSize = 14.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun WelcomeAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFB9DFFF), Color(0xFF79B9EA))
                )
            )
            .border(
                1.dp,
                Color.White.copy(alpha = 0.48f),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = text,
            style = androidx.compose.ui.text.TextStyle(
                color = Color(0xFF07111A),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
