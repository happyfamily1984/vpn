package com.happyfamily1984.bungaevpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happyfamily1984.bungaevpn.data.CountryGroup

@Composable
fun ServersScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onPicked: () -> Unit,
    premiumSignedUp: Boolean = false,
    onPremium: () -> Unit = {},
) {
    var expanded by remember { mutableStateOf<String?>(vm.countries.firstOrNull()?.code) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("위치 선택", onBack) { SettingsButton(onOpenSettings) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("속도순", selected = !vm.sortByPing, icon = { BoltMark(20.dp) }) { vm.sortByPing = false }
            Chip("핑순", selected = vm.sortByPing, icon = {
                Icon(Icons.Filled.Speed, null, tint = C.Fg, modifier = Modifier.size(20.dp))
            }) { vm.sortByPing = true }
            Chip("새로고침", selected = false, icon = {
                if (vm.loading) CircularProgressIndicator(Modifier.size(18.dp), color = C.Fg, strokeWidth = 2.dp)
                else Icon(Icons.Filled.Refresh, null, tint = C.Fg, modifier = Modifier.size(20.dp))
            }) { vm.refresh(true) }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(Modifier.fillMaxWidth(), highlighted = vm.selection == "auto",
                    onClick = { vm.select("auto"); onPicked() }) {
                    FlagIcon("AUTO", 52.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text("자동 선택", color = C.Fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("가장 빠른 서버로 연결", color = C.Muted, fontSize = 14.sp)
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(C.Purple)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) { Text("추천", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
                }
            }
            item { PremiumCard(premiumSignedUp, onPremium) }
            if (vm.loadError != null && vm.countries.isEmpty()) {
                item { Text(vm.loadError!!, color = C.Red, fontSize = 14.sp, modifier = Modifier.padding(8.dp)) }
            }
            if (vm.loading && vm.countries.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = C.Cyan)
                    }
                }
            }
            items(vm.sortedCountries(), key = { it.code }) { c ->
                CountryBlock(
                    c = c,
                    selected = vm.selection == "country:${c.code}",
                    selectedServer = vm.selection.removePrefix("server:"),
                    expanded = expanded == c.code,
                    onToggle = { expanded = if (expanded == c.code) null else c.code },
                    onPickCountry = { vm.select("country:${c.code}"); onPicked() },
                    onPickServer = { vm.select("server:$it"); onPicked() },
                )
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF3550E0), Color(0xFF1E2370)))),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.VerifiedUser, null, tint = C.Cyan, modifier = Modifier.size(28.dp)) }
                    Text(
                        "빠른 국가만 표시합니다. 서버 목록은 공개 VPN Gate 자원봉사 서버에서 실시간으로 받아옵니다.",
                        color = C.Muted, fontSize = 13.sp, lineHeight = 19.sp,
                        modifier = Modifier.padding(start = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(listOf(C.Purple, C.Blue))
                else Brush.horizontalGradient(listOf(C.Card, C.Card))
            )
            .border(1.dp, if (selected) Color(0x55FFFFFF) else Color(0x22FFFFFF), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon()
        Text(text, color = C.Fg, fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun CountryBlock(
    c: CountryGroup,
    selected: Boolean,
    selectedServer: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPickCountry: () -> Unit,
    onPickServer: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassCard(Modifier.fillMaxWidth(), highlighted = selected, onClick = onPickCountry) {
            FlagIcon(c.code, 52.dp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(c.name, color = C.Fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("서버 ${c.servers.size}개", color = C.Muted, fontSize = 14.sp)
            }
            SignalBars(speedLevel(c.bestSpeedMbps))
            Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                Text("${c.bestSpeedMbps}", color = C.Fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Mbps", color = C.Muted, fontSize = 13.sp)
            }
            Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "서버 펼치기", tint = C.Muted,
                )
            }
        }
        if (expanded) {
            c.servers.take(3).forEach { s ->
                val sel = selectedServer == s.hostName
                Row(
                    Modifier
                        .padding(start = 44.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (sel) Color(0xFF33307F) else Color(0xFF1E2160))
                        .border(1.dp, if (sel) C.Violet else Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
                        .clickable { onPickServer(s.hostName) }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(s.hostName, color = C.Muted, fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 10.dp))
                    Text("${s.speedMbps} Mbps · ${s.proto.uppercase()}", color = C.Fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

/** 유료 전용 서버 자리(준비 중). 누르면 출시 알림 신청 창 */
@Composable
private fun PremiumCard(signedUp: Boolean, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Box(
            Modifier.size(52.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFFD66B), Color(0xFFE79A1E)))),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Lock, null, tint = Color(0xFF3A2400), modifier = Modifier.size(24.dp)) }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text("번개 전용 서버", color = C.Fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                if (signedUp) "출시 알림 신청 완료" else "더 빠르고 안정적인 전용 서버 · 출시 알림 받기",
                color = if (signedUp) C.Green else C.Muted, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFC83D))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) { Text("준비 중", color = C.Bolt, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    }
}
