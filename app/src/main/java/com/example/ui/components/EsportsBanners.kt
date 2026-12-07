package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.GameMode
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack

@Composable
fun GameModeBannerArt(
    mode: GameMode,
    modifier: Modifier = Modifier
) {
    val (accentA, accentB) = when (mode) {
        GameMode.BR_FULL_MAP -> CrimsonPrimary to GoldAccent
        GameMode.CS_1V1_2V2 -> CrimsonBright to Color(0xFFFB7185)
        GameMode.BR_SURVIVAL -> Color(0xFFEA580C) to GoldAccent
        GameMode.LW_1V1_2V2 -> CrimsonPrimary to EmeraldGreen
        GameMode.BR_SURVIVAL_2 -> Color(0xFFB91C1C) to GoldAccent
        GameMode.CS_ONETAP -> Color(0xFFE11D48) to Color(0xFFFBBF24)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PitchBlack)
            .border(1.dp, accentA.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Atmospheric gradient base
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        PitchBlack,
                        accentA.copy(alpha = 0.28f),
                        CrimsonDark.copy(alpha = 0.45f),
                        PitchBlack
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Tactical grid lines
            val gridStep = w / 8f
            var x = gridStep
            while (x < w) {
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += gridStep
            }

            // Diagonal slash geometry
            val slash = Path().apply {
                moveTo(w * 0.55f, 0f)
                lineTo(w * 0.85f, 0f)
                lineTo(w * 0.58f, h)
                lineTo(w * 0.28f, h)
                close()
            }
            drawPath(
                path = slash,
                brush = Brush.verticalGradient(
                    colors = listOf(accentA.copy(alpha = 0.24f), accentB.copy(alpha = 0.10f))
                )
            )

            // Tactical crosshair reticle in top-right
            val cx = w * 0.82f
            val cy = h * 0.34f
            val r = h * 0.24f
            drawCircle(
                color = accentB.copy(alpha = 0.45f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2f)
            )
            drawCircle(
                color = accentA.copy(alpha = 0.7f),
                radius = r * 0.45f,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
            drawLine(
                color = accentB.copy(alpha = 0.65f),
                start = Offset(cx - r * 1.3f, cy),
                end = Offset(cx + r * 1.3f, cy),
                strokeWidth = 1.8f
            )
            drawLine(
                color = accentB.copy(alpha = 0.65f),
                start = Offset(cx, cy - r * 1.3f),
                end = Offset(cx, cy + r * 1.3f),
                strokeWidth = 1.8f
            )

            // Mode-specific tactical silhouette accents
            when (mode) {
                GameMode.BR_FULL_MAP, GameMode.BR_SURVIVAL, GameMode.BR_SURVIVAL_2 -> {
                    // Safe zone concentric rings
                    drawCircle(
                        color = accentB.copy(alpha = 0.22f),
                        radius = h * 0.55f,
                        center = Offset(w * 0.22f, h * 0.75f),
                        style = Stroke(width = 2.5f)
                    )
                }
                GameMode.CS_1V1_2V2, GameMode.LW_1V1_2V2, GameMode.CS_ONETAP -> {
                    // Crossed arena chevrons
                    val chevron = Path().apply {
                        moveTo(w * 0.12f, h * 0.80f)
                        lineTo(w * 0.26f, h * 0.45f)
                        lineTo(w * 0.40f, h * 0.80f)
                    }
                    drawPath(
                        path = chevron,
                        color = accentB.copy(alpha = 0.35f),
                        style = Stroke(width = 3.5f)
                    )
                }
            }
        }
    }
}
