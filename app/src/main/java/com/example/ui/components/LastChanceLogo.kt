package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.PitchBlack

@Composable
fun LastChanceShieldEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    showWordmarkInside: Boolean = true
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Outer shield path
            val outerShield = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.18f)
                lineTo(w * 0.86f, h * 0.64f)
                lineTo(w * 0.5f, h * 0.96f)
                lineTo(w * 0.14f, h * 0.64f)
                lineTo(w * 0.08f, h * 0.18f)
                close()
            }

            // Inner shield path
            val innerShield = Path().apply {
                moveTo(w * 0.5f, h * 0.10f)
                lineTo(w * 0.85f, h * 0.22f)
                lineTo(w * 0.80f, h * 0.61f)
                lineTo(w * 0.5f, h * 0.89f)
                lineTo(w * 0.20f, h * 0.61f)
                lineTo(w * 0.15f, h * 0.22f)
                close()
            }

            // Crimson outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55DC2626), Color.Transparent),
                    center = Offset(w / 2f, h / 2f),
                    radius = w * 0.58f
                )
            )

            // Dark metallic shield body
            drawPath(
                path = outerShield,
                brush = Brush.linearGradient(
                    colors = listOf(CrimsonPrimary, PitchBlack, CrimsonDark),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Gold metallic outer rim
            drawPath(
                path = outerShield,
                brush = Brush.linearGradient(
                    colors = listOf(GoldBright, GoldAccent, Color(0xFF92400E), GoldBright),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                style = Stroke(width = w * 0.032f)
            )

            // Pitch black inner core
            drawPath(
                path = innerShield,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF141418), PitchBlack)
                )
            )

            // Inner crimson bevel
            drawPath(
                path = innerShield,
                color = CrimsonBright,
                style = Stroke(width = w * 0.014f)
            )

            // Crimson diagonal slash
            drawLine(
                brush = Brush.linearGradient(listOf(CrimsonBright, GoldBright)),
                start = Offset(w * 0.24f, h * 0.28f),
                end = Offset(w * 0.76f, h * 0.28f),
                strokeWidth = w * 0.015f
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_brand_emblem),
                contentDescription = "Last Chance crest",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.34f)
                    .clip(CircleShape)
                    .border(1.dp, GoldAccent.copy(alpha = 0.8f), CircleShape)
            )
            if (showWordmarkInside) {
                Text(
                    text = "LAST\nCHANCE",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.115f).sp,
                    lineHeight = (size.value * 0.125f).sp,
                    color = CrispWhite,
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun LastChanceHeaderBrand(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LastChanceShieldEmblem(
            size = 38.dp,
            showWordmarkInside = false
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = "LAST CHANCE",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = CrispWhite
            )
            Text(
                text = "ESPORTS ARENA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 1.6.sp
                ),
                color = GoldAccent
            )
        }
    }
}
