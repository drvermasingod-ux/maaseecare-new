package com.example.ui.screens

import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Design tokens for the "I'm Pregnant" journey screens (matched to the approved design board).
internal val DsIndigo = Color(0xFF2E278E)
internal val DsIndigoLight = Color(0xFFECEBFF)
internal val DsRose = Color(0xFFE02B7A)
internal val DsRoseDark = Color(0xFFAD1457)
internal val DsRoseLight = Color(0xFFFFEBF3)
internal val DsInk = Color(0xFF1D1842)
internal val DsMuted = Color(0xFF5D577A)
internal val DsBorder = Color(0xFFE6DFF0)
internal val DsIvory = Color(0xFFFFFBF9)
internal val DsBlush = Color(0xFFFFF6F9)
internal val DsChipBg = Color(0xFFF4F1FB)
internal val DsSage = Color(0xFF1B8A6B)
internal val DsSageBg = Color(0xFFE4F6F0)
internal val DsAmber = Color(0xFFD97706)
internal val DsAmberBg = Color(0xFFFEF3C7)
internal val DsCrimson = Color(0xFFC62828)
internal val DsCrimsonBg = Color(0xFFFFEEF0)

/** Week-matched baby growth illustration (nearest available asset). */
internal fun babyArtForWeek(week: Int): Int = when {
    week <= 3 -> R.drawable.baby_w02
    week <= 6 -> R.drawable.baby_w04
    week <= 10 -> R.drawable.baby_w08
    week <= 14 -> R.drawable.baby_w12
    week <= 18 -> R.drawable.baby_w16
    week <= 22 -> R.drawable.baby_w20
    week <= 26 -> R.drawable.baby_w24
    week <= 30 -> R.drawable.baby_w28
    week <= 34 -> R.drawable.baby_w32
    week <= 38 -> R.drawable.baby_w36
    else -> R.drawable.baby_w40
}

@Composable
internal fun DsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 13.dp,
    background: Color = Color.White,
    pressStyle: PressStyle = PressStyle.LIFT,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    var m = modifier.fillMaxWidth().clip(shape).background(background).border(1.dp, DsBorder, shape)
    if (onClick != null) m = m.pressAnimation(pressStyle).clickable { onClick() }
    Column(modifier = m.padding(padding), content = content)
}

@Composable
internal fun DsPill(
    text: String,
    bg: Color,
    fg: Color,
    fontSize: TextUnit = 11.sp
) {
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            color = fg,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
