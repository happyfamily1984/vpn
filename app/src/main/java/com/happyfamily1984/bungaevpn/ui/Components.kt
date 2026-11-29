package com.happyfamily1984.bungaevpn.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** 반투명 유리 카드 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    var m = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                if (highlighted) listOf(Color(0xFF3A2C9E), Color(0xFF232A8C))
                else listOf(C.CardHi.copy(alpha = 0.85f), C.Card.copy(alpha = 0.7f))
            )
        )
        .border(
            width = if (highlighted) 2.dp else 1.dp,
            brush = if (highlighted) Brush.horizontalGradient(listOf(C.Violet, C.Blue, C.Cyan))
                    else Brush.linearGradient(listOf(Color(0x40FFFFFF), Color(0x10FFFFFF))),
            shape = shape,
        )
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
fun IconSquareButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2B2F86), Color(0xFF1C1F63))))
            .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun SettingsButton(onClick: () -> Unit) = IconSquareButton(onClick) {
    Icon(Icons.Filled.Settings, contentDescription = "설정", tint = C.Fg, modifier = Modifier.size(24.dp))
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로", tint = C.Fg)
        }
        Text(title, color = C.Fg, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 6.dp).weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun BoltMark(size: Dp) {
    Canvas(Modifier.size(size)) { drawBolt(this.size, C.Bolt) }
}

fun DrawScope.drawBolt(sz: Size, color: Color) {
    val w = sz.width; val h = sz.height
    val p = Path().apply {
        moveTo(w * 0.58f, h * 0.04f)
        lineTo(w * 0.16f, h * 0.56f)
        lineTo(w * 0.46f, h * 0.56f)
        lineTo(w * 0.38f, h * 0.96f)
        lineTo(w * 0.84f, h * 0.40f)
        lineTo(w * 0.54f, h * 0.40f)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFFE07A), color, Color(0xFFFF9F1C))))
}

/** 신호 막대 (속도 단계) */
@Composable
fun SignalBars(level: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 30.dp, height = 22.dp)) {
        val bw = size.width / 4f * 0.62f
        for (i in 0 until 4) {
            val h = size.height * (0.4f + 0.2f * i)
            val x = i * size.width / 4f
            drawRoundRect(
                color = if (i < level) C.Green else Color(0x33FFFFFF),
                topLeft = Offset(x, size.height - h),
                size = Size(bw, h),
                cornerRadius = CornerRadius(bw / 2, bw / 2),
            )
        }
    }
}

fun speedLevel(mbps: Int) = when {
    mbps >= 300 -> 4
    mbps >= 150 -> 3
    mbps >= 50 -> 2
    else -> 1
}

/** 원형 국기 */
@Composable
fun FlagIcon(code: String, size: Dp = 52.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        when (code) {
            "AUTO" -> Canvas(Modifier.size(size)) {
                drawCircle(Brush.radialGradient(listOf(Color(0xFF4A3BD6), Color(0xFF221F7A))))
                val s = this.size.minDimension * 0.5f
                withTransform({ translate((this@Canvas.size.width - s) / 2, (this@Canvas.size.height - s) / 2) }) {
                    drawBolt(Size(s, s), C.Bolt)
                }
            }
            "JP", "KR", "US", "TH" -> Canvas(Modifier.size(size)) { drawFlag(code) }
            else -> Text(flagEmoji(code), fontSize = (size.value * 0.62f).sp)
        }
    }
}

private fun flagEmoji(code: String): String =
    if (code.length == 2) code.uppercase().map { Character.toChars(0x1F1E6 + (it - 'A')) }
        .joinToString("") { String(it) } else "🌐"

private fun DrawScope.drawFlag(code: String) {
    val w = size.width; val h = size.height
    when (code) {
        "JP" -> {
            drawRect(Color.White)
            drawCircle(Color(0xFFBC002D), radius = w * 0.24f)
        }
        "TH" -> {
            drawRect(Color(0xFFA51931))
            drawRect(Color(0xFFF4F5F8), topLeft = Offset(0f, h / 6), size = Size(w, h * 4 / 6))
            drawRect(Color(0xFF2D2A4A), topLeft = Offset(0f, h / 3), size = Size(w, h / 3))
        }
        "US" -> {
            drawRect(Color.White)
            val sh = h / 13f
            for (i in 0 until 13 step 2) drawRect(Color(0xFFB22234), topLeft = Offset(0f, i * sh), size = Size(w, sh))
            drawRect(Color(0xFF3C3B6E), size = Size(w * 0.48f, sh * 7))
            for (r in 0 until 4) for (c in 0 until 4) {
                drawCircle(Color.White, radius = w * 0.018f,
                    center = Offset(w * (0.07f + c * 0.11f), sh * (0.9f + r * 1.6f)))
            }
        }
        "KR" -> {
            drawRect(Color.White)
            val cx = w / 2; val cy = h / 2; val r = w * 0.2f
            // 태극: 위 빨강, 아래 파랑 + S자 곡선
            drawArc(Color(0xFFCD2E3A), 180f, 180f, true, Offset(cx - r, cy - r), Size(2 * r, 2 * r))
            drawArc(Color(0xFF0047A0), 0f, 180f, true, Offset(cx - r, cy - r), Size(2 * r, 2 * r))
            drawCircle(Color(0xFFCD2E3A), r / 2, Offset(cx + r / 2, cy))
            drawCircle(Color(0xFF0047A0), r / 2, Offset(cx - r / 2, cy))
            // 4괘 (간략화)
            val d = w * 0.33f
            val corners = listOf(-45f, 45f, 135f, -135f)
            corners.forEachIndexed { idx, ang ->
                val rad = ang * PI.toFloat() / 180f
                val px = cx + d * cos(rad); val py = cy + d * sin(rad)
                rotate(ang + 90f, Offset(px, py)) {
                    for (k in -1..1) {
                        val y = py + k * w * 0.045f
                        val broken = (idx + k + 3) % 2 == 0 && idx != 0
                        if (broken) {
                            drawLine(Color.Black, Offset(px - w * 0.07f, y), Offset(px - w * 0.012f, y), w * 0.03f)
                            drawLine(Color.Black, Offset(px + w * 0.012f, y), Offset(px + w * 0.07f, y), w * 0.03f)
                        } else {
                            drawLine(Color.Black, Offset(px - w * 0.07f, y), Offset(px + w * 0.07f, y), w * 0.03f)
                        }
                    }
                }
            }
        }
    }
}

/** 점으로 된 지구본 + 궤도 링 + 전원 버튼 */
@Composable
fun GlobePower(
    connected: Boolean,
    connecting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = rememberInfiniteTransition(label = "globe")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "spin")
    val arc by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "arc")
    val pulse by t.animateFloat(0.85f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "pulse")
    val active = connected || connecting
    val dots = remember { globeDots() }

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val cx = size.width / 2; val cy = size.height / 2
            val R = min(size.width, size.height) * 0.47f
            // 지구 몸체
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        if (active) Color(0xFF3B44E0).copy(alpha = 0.55f) else Color(0xFF2A2F8A).copy(alpha = 0.45f),
                        Color(0xFF14186A).copy(alpha = 0.35f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy), radius = R * 1.08f,
                ),
                radius = R * 1.08f, center = Offset(cx, cy),
            )
            drawCircle(
                Brush.sweepGradient(listOf(C.Cyan.copy(alpha = 0.0f), C.Cyan.copy(alpha = 0.55f), C.Violet.copy(alpha = 0.0f)), Offset(cx, cy)),
                radius = R, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()),
            )
            // 회전하는 점 지구본
            val rot = (spin * PI / 180).toFloat()
            for (d in dots) {
                val lon = d.second + rot
                val x = cos(d.first) * sin(lon)
                val z = cos(d.first) * cos(lon)
                if (z < 0f) continue
                val y = -sin(d.first)
                drawCircle(
                    color = (if (active) Color(0xFF8FA2FF) else Color(0xFF6C77C9)).copy(alpha = 0.15f + 0.55f * z),
                    radius = (0.9f + 0.8f * z).dp.toPx(),
                    center = Offset(cx + x * R, cy + y * R),
                )
            }
            // 궤도 링
            rotate(-18f, Offset(cx, cy)) {
                val rw = R * 2.25f; val rh = R * 0.62f
                drawOval(
                    Brush.horizontalGradient(
                        listOf(C.Violet.copy(alpha = 0.9f), C.Blue.copy(alpha = 0.3f), C.Cyan.copy(alpha = 0.9f)),
                        startX = cx - rw / 2, endX = cx + rw / 2,
                    ),
                    topLeft = Offset(cx - rw / 2, cy - rh / 2 + R * 0.12f), size = Size(rw, rh),
                    style = Stroke(2.dp.toPx()),
                )
                val a = ((spin * 4) % 360) * PI.toFloat() / 180f
                val sx = cx + rw / 2 * cos(a); val sy = cy + R * 0.12f + rh / 2 * sin(a)
                drawCircle(Brush.radialGradient(listOf(Color.White, C.Cyan.copy(alpha = 0f)), Offset(sx, sy), 9.dp.toPx()),
                    9.dp.toPx(), Offset(sx, sy))
            }
            // 전원 버튼
            val br = R * 0.52f
            drawCircle(
                Brush.radialGradient(listOf((if (active) C.Cyan else C.Blue).copy(alpha = 0.35f * pulse), Color.Transparent),
                    Offset(cx, cy), br * 1.6f),
                br * 1.6f, Offset(cx, cy),
            )
            drawCircle(Color(0xFF0E1150), br * 1.16f, Offset(cx, cy))
            drawCircle(
                Brush.sweepGradient(
                    if (active) listOf(C.Cyan, C.Violet, Color(0xFFE07BFF), C.Cyan)
                    else listOf(Color(0xFF5560B8), Color(0xFF3A3F8C), Color(0xFF5560B8)),
                    Offset(cx, cy),
                ),
                br * 1.12f, Offset(cx, cy), style = Stroke(3.dp.toPx()),
            )
            drawCircle(
                Brush.radialGradient(
                    if (connected) listOf(Color(0xFF6A4BFF), Color(0xFF3A2FD0), Color(0xFF241F96))
                    else listOf(Color(0xFF3B3F9E), Color(0xFF262A78), Color(0xFF1B1E5E)),
                    Offset(cx - br * 0.25f, cy - br * 0.3f), br * 1.3f,
                ),
                br, Offset(cx, cy),
            )
            if (connecting) {
                drawArc(
                    Brush.sweepGradient(listOf(Color.Transparent, C.Cyan), Offset(cx, cy)),
                    arc, 110f, false,
                    Offset(cx - br * 1.12f, cy - br * 1.12f), Size(br * 2.24f, br * 2.24f),
                    style = Stroke(5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // 전원 아이콘
            val ir = br * 0.42f
            val iconColor = if (active) Color.White else Color(0xFFB4BAEE)
            val sw = br * 0.11f
            drawArc(iconColor, -55f, 290f, false, Offset(cx - ir, cy - ir), Size(2 * ir, 2 * ir),
                style = Stroke(sw, cap = StrokeCap.Round))
            drawLine(iconColor, Offset(cx, cy - ir * 1.25f), Offset(cx, cy - ir * 0.15f), sw, StrokeCap.Round)
        }
        // 버튼 터치 영역
        Box(
            Modifier.size(150.dp).clip(CircleShape).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null, onClick = onClick,
            )
        )
    }
}

/** 위도/경도 격자 점 (대륙 느낌을 위해 일부 생략) */
private fun globeDots(): List<Pair<Float, Float>> {
    val out = ArrayList<Pair<Float, Float>>()
    var lat = -72
    while (lat <= 72) {
        val n = (64 * cos(lat * PI / 180)).toInt().coerceAtLeast(8)
        for (i in 0 until n) {
            val lon = i * 360f / n
            val la = lat.toFloat()
            // 여러 주파수를 겹친 덩어리 노이즈로 대륙 모양 흉내
            val v = sin(lon * 0.035f) * cos(la * 0.06f) +
                0.7f * sin(lon * 0.071f + la * 0.043f + 1.3f) +
                0.5f * cos(lon * 0.023f - la * 0.09f + 0.4f)
            if (v > 0.35f) out += Pair((la * PI / 180).toFloat(), (lon * PI / 180).toFloat())
        }
        lat += 4
    }
    return out
}

/** 하단 물결 장식 */
@Composable
fun BottomWaves(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        for (k in 0 until 3) {
            val p = Path().apply {
                moveTo(0f, h * (0.55f + k * 0.12f))
                cubicTo(w * 0.3f, h * (0.15f + k * 0.15f), w * 0.6f, h * (0.95f - k * 0.1f), w, h * (0.2f + k * 0.1f))
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(p, Brush.horizontalGradient(
                listOf(C.Purple.copy(alpha = 0.10f + k * 0.06f), C.Blue.copy(alpha = 0.12f + k * 0.07f), C.Cyan.copy(alpha = 0.05f + k * 0.04f))
            ))
        }
    }
}

@Composable
fun Pill(text: String, color: Color, dot: Boolean = true) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (dot) Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
