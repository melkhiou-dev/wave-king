package com.example.game.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.LocalizedStrings
import com.example.ui.theme.AdriaticCyan
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.MarbleIvory
import com.example.ui.theme.MutedMist
import com.example.ui.theme.VenetianGold

/**
 * Displayed cleanly whenever the device/window is in portrait orientation.
 * Enforces the game's horizontal (landscape-only) experience on every screen.
 */
@Composable
fun RotatePhoneOverlay(
    strings: LocalizedStrings,
    modifier: Modifier = Modifier
) {
    val angle by rememberInfiniteTransition(label = "rotate").animateFloat(
        initialValue = 0f,
        targetValue = -90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, delayMillis = 350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phoneAngle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xF0051621), LagoonDeep, Color(0xF404121B))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(28.dp)
            .testTag("rotate_phone_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xCC0A2230),
            border = BorderStroke(1.5.dp, AdriaticCyan.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = strings.rotatePhoneTitle,
                    tint = VenetianGold,
                    modifier = Modifier
                        .size(72.dp)
                        .rotate(angle)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.rotatePhoneTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    ),
                    color = MarbleIvory,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.rotatePhoneSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedMist,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
