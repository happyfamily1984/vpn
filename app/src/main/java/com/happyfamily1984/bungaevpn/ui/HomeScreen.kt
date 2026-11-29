package com.happyfamily1984.bungaevpn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import com.happyfamily1984.bungaevpn.data.VpnGateRepository
import com.happyfamily1984.bungaevpn.vpn.Traffic
import com.happyfamily1984.bungaevpn.vpn.VpnState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun HomeScreen(
    state: VpnState,
    traffic: Traffic,
    pingMs: Int?,
    selTitle: Pair<String, String>,
    selFlag: String,
    onPower: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        BottomWaves(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(140.dp))
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // 상단 바
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BoltMark(30.dp)
                Text("번개 VPN", color = C.Fg, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 10.dp).weight(1f))
                SettingsButton(onOpenSettings)
            }
            Spacer(Modifier.height(22.dp))

            // 상태
            when (state) {
                is VpnState.Connected -> if (state.reconnecting) Pill("재연결 중", C.Cyan) else Pill("보호 중", C.Green)
                is VpnState.Checking -> Pill("서버 확인 중", C.Cyan)
                is VpnState.Connecting -> Pill("연결 중", C.Cyan)
                is VpnState.Failed -> Pill("연결 실패", C.Red)
                VpnState.Disconnected -> Pill("보호되지 않음", C.Muted)
            }
            Spacer(Modifier.height(14.dp))
            val title = when (state) {
                is VpnState.Connected -> "${countryName(state.server.countryCode, state.server.countryName)}에 연결됨"
                is VpnState.Checking -> "빠른 서버 찾는 중"
                is VpnState.Connecting -> "${countryName(state.server.countryCode, state.server.countryName)} 서버에 연결 중"
                is VpnState.Failed -> "다시 시도해 주세요"
                VpnState.Disconnected -> "연결되지 않음"
            }
            Text(title, color = C.Fg, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)

            GlobePower(
                connected = state is VpnState.Connected,
                connecting = state is VpnState.Connecting || state is VpnState.Checking,
                onClick = onPower,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp),
            )

            when (state) {
                is VpnState.Connected -> ConnectedTimer(state.sinceElapsed)
                is VpnState.Failed -> Text(state.message, color = C.Red, fontSize = 14.sp, textAlign = TextAlign.Center)
                is VpnState.Checking -> Text("휴대폰에서 응답하는 서버를 확인하고 있습니다", color = C.Muted, fontSize = 15.sp)
                is VpnState.Connecting -> Text("${state.server.hostName} · ${state.server.proto.uppercase()} · 후보 ${state.total}곳",
                    color = C.Muted, fontSize = 15.sp)
                VpnState.Disconnected -> Text("버튼을 눌러 가장 빠른 서버에 연결합니다", color = C.Muted, fontSize = 15.sp)
            }

            Spacer(Modifier.height(16.dp))

            if (state is VpnState.Connected) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("다운 Mbps", fmt(traffic.downMbps), StatIcon.Down, Modifier.weight(1f))
                    StatTile("업 Mbps", fmt(traffic.upMbps), StatIcon.Up, Modifier.weight(1f))
                    StatTile("핑 ms", pingMs?.toString() ?: "—", StatIcon.Ping, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                GlassCard(Modifier.fillMaxWidth(), onClick = onOpenServers) {
                    FlagIcon(state.server.countryCode, 48.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text("${countryName(state.server.countryCode, state.server.countryName)} · ${state.server.hostName}",
                            color = C.Fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("IP ${state.server.ip} · ${state.server.proto.uppercase()}",
                            color = C.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
                }
            } else {
                Text("선택한 위치", color = C.Muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp))
                GlassCard(Modifier.fillMaxWidth(), onClick = onOpenServers) {
                    FlagIcon(selFlag, 48.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(selTitle.first, color = C.Fg, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selTitle.second, color = C.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun countryName(code: String, fallback: String) = VpnGateRepository.koreanName(code, fallback)

private fun fmt(v: Double) = String.format(Locale.US, if (v >= 100) "%.0f" else "%.1f", v)

@Composable
private fun ConnectedTimer(since: Long) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(since) {
        while (true) { now = SystemClock.elapsedRealtime(); delay(1000) }
    }
    val sec = ((now - since) / 1000).coerceAtLeast(0)
    Text(
        String.format(Locale.US, "%02d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60),
        color = C.Fg, fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
    )
}

enum class StatIcon { Down, Up, Ping }

@Composable
private fun StatTile(label: String, value: String, icon: StatIcon, modifier: Modifier) {
    GlassCard(modifier, radius = 20.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(24.dp)) {
                val w = size.width; val h = size.height; val sw = 2.6.dp.toPx()
                when (icon) {
                    StatIcon.Down, StatIcon.Up -> {
                        val col = if (icon == StatIcon.Down) Color(0xFF38B6FF) else Color(0xFFC77DFF)
                        val top = if (icon == StatIcon.Down) h * 0.12f else h * 0.88f
                        val bot = if (icon == StatIcon.Down) h * 0.88f else h * 0.12f
                        drawLine(col, Offset(w / 2, top), Offset(w / 2, bot), sw, StrokeCap.Round)
                        val dir = if (icon == StatIcon.Down) -1 else 1
                        drawLine(col, Offset(w / 2, bot), Offset(w * 0.2f, bot + dir * h * 0.3f), sw, StrokeCap.Round)
                        drawLine(col, Offset(w / 2, bot), Offset(w * 0.8f, bot + dir * h * 0.3f), sw, StrokeCap.Round)
                    }
                    StatIcon.Ping -> {
                        drawArc(C.Green, 180f, 180f, false, Offset(w * 0.08f, h * 0.2f),
                            androidx.compose.ui.geometry.Size(w * 0.84f, w * 0.84f), style = Stroke(sw, cap = StrokeCap.Round))
                        drawLine(C.Green, Offset(w / 2, h * 0.62f), Offset(w * 0.72f, h * 0.38f), sw, StrokeCap.Round)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(value, color = C.Fg, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(label, color = C.Muted, fontSize = 11.sp, maxLines = 1, softWrap = false)
        }
    }
}

