package com.happyfamily1984.bungaevpn.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.happyfamily1984.bungaevpn.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onOpenApps: () -> Unit, onOpenPrivacy: () -> Unit, onOpenDiag: () -> Unit = {}) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("설정", onBack)
        Section("연결")
        Group {
            ToggleRow("앱 실행 시 자동 연결", "마지막 위치로 바로 연결", vm.autoConnect, vm::updateAutoConnect)
            Divider()
            ToggleRow("연결 끊김 시 재연결", "다른 빠른 서버로 자동 전환", vm.reconnect, vm::updateReconnect)
            Divider()
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("프로토콜", color = C.Fg, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Segmented(listOf("auto" to "자동", "udp" to "UDP", "tcp" to "TCP"), vm.protocol, vm::updateProtocol)
            }
        }
        Section("보안")
        Group {
            LinkRow("상시 VPN · 킬 스위치", "안드로이드 VPN 설정에서 켜기") {
                ctx.startActivity(Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            Divider()
            LinkRow("앱별 제외", "VPN을 거치지 않을 앱 선택", value = "${vm.excludedApps.size}개", onClick = onOpenApps)
        }
        Section("정보")
        Group {
            LinkRow("개인정보처리방침", null, onClick = onOpenPrivacy)
            Divider()
            if (com.happyfamily1984.bungaevpn.ads.Ads.privacyOptionsRequired()) {
                LinkRow("광고 개인정보 설정", "맞춤 광고 동의 변경") {
                    (ctx as? android.app.Activity)?.let { com.happyfamily1984.bungaevpn.ads.Ads.showPrivacyOptions(it) }
                }
                Divider()
            }
            LinkRow("진단 기록", "연결 문제가 있을 때 원인 확인", onClick = onOpenDiag)
            Divider()
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text("버전", color = C.Fg, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(BuildConfig.VERSION_NAME, color = C.Muted, fontSize = 15.sp)
            }
        }
        Text(
            "이 앱은 쓰쿠바 대학 VPN Gate 학술 실험의 공개 자원봉사 서버를 사용합니다. 서버 운영자는 접속 기록을 보관할 수 있으니 민감한 용도에는 사용하지 마세요.",
            color = C.Muted, fontSize = 12.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
        )
    }
}

@Composable
private fun Section(t: String) =
    Text(t, color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 24.dp, top = 18.dp, bottom = 8.dp))

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(C.CardHi.copy(alpha = 0.85f), C.Card.copy(alpha = 0.7f))))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(20.dp))
    ) { content() }
}

@Composable
private fun Divider() = HorizontalDivider(color = C.Line, thickness = 1.dp)

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Fg, fontSize = 16.sp)
            Text(sub, color = C.Muted, fontSize = 13.sp)
        }
        Switch(
            checked, onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = C.Purple, checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF2B2F70), uncheckedThumbColor = C.Muted, uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun LinkRow(title: String, sub: String?, value: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Fg, fontSize = 16.sp)
            if (sub != null) Text(sub, color = C.Muted, fontSize = 13.sp)
        }
        if (value != null) Text(value, color = C.Muted, fontSize = 15.sp)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
    }
}

@Composable
private fun Segmented(options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF14174C)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (k, label) ->
            val sel = k == value
            Box(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (sel) Brush.horizontalGradient(listOf(C.Purple, C.Blue)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable { onChange(k) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) { Text(label, color = if (sel) Color.White else C.Muted, fontSize = 14.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
        }
    }
}

private class AppEntry(val pkg: String, val label: String, val icon: Drawable?)

@Composable
fun AppExclusionScreen(vm: MainViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps(ctx) } }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("앱별 제외", onBack)
        Text("체크한 앱은 VPN을 거치지 않고 바로 인터넷에 연결됩니다. 다음 연결부터 적용됩니다.",
            color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        val list = apps
        if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = C.Cyan) }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(list, key = { it.pkg }) { a ->
                    val checked = a.pkg in vm.excludedApps
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                            .clickable { vm.updateExcluded(if (checked) vm.excludedApps - a.pkg else vm.excludedApps + a.pkg) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        a.icon?.let {
                            Image(it.toBitmap(96, 96).asImageBitmap(), null, Modifier.size(36.dp))
                        }
                        Text(a.label, color = C.Fg, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        Checkbox(checked, null, colors = CheckboxDefaults.colors(checkedColor = C.Purple, uncheckedColor = C.Muted))
                    }
                }
            }
        }
    }
}

private fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName != ctx.packageName }
        .map { AppEntry(it.packageName, pm.getApplicationLabel(it).toString(), runCatching { pm.getApplicationIcon(it) }.getOrNull()) }
        .sortedBy { it.label }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("개인정보처리방침", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp)) {
            PRIVACY_SECTIONS.forEach { (h, body) ->
                Text(h, color = C.Fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
                Text(body, color = C.Muted, fontSize = 14.sp, lineHeight = 21.sp)
            }
            Text("\n", fontSize = 8.sp)
        }
    }
}

val PRIVACY_SECTIONS = listOf(
    "1. 수집하는 정보" to "번개 VPN은 이름, 이메일, 전화번호 등 개인을 식별할 수 있는 정보를 수집하지 않으며 회원가입이 없습니다. 연결 설정(선택한 위치, 프로토콜, 앱별 제외 목록)은 기기 안에만 저장됩니다.",
    "2. VPN 서버와 트래픽" to "이 앱은 일본 쓰쿠바 대학의 학술 실험인 VPN Gate(www.vpngate.net)가 공개하는 자원봉사 서버 목록을 받아 OpenVPN으로 연결합니다. 연결 중에는 인터넷 트래픽이 선택한 서버를 거칩니다. 각 서버 운영자와 VPN Gate는 남용 방지를 위해 접속 기록(접속 시각, 접속 IP 등)을 일정 기간 보관할 수 있으며, 이는 VPN Gate의 정책을 따릅니다. 개발자는 이 기록에 접근하지 않으며, VPN을 통과하는 트래픽 내용을 수집하지 않습니다.",
    "3. 광고" to "무료 제공을 위해 Google AdMob 배너 광고를 표시합니다. AdMob은 광고 제공과 측정을 위해 광고 ID, 기기 정보, 대략적인 위치(IP 기반) 등을 수집할 수 있습니다. 유럽 등 동의가 필요한 지역에서는 광고 개인정보 동의를 먼저 받습니다. 휴대폰 설정에서 광고 ID를 재설정하거나 맞춤 광고를 끌 수 있습니다. 자세한 내용은 Google 개인정보처리방침(policies.google.com/privacy)을 따릅니다.",
    "4. 출시 알림과 이용 통계" to "'번개 전용 서버' 출시 알림을 신청하면 알림 발송을 위해 Firebase Cloud Messaging 알림 토큰이 사용되고, 신청 수 집계를 위해 Firebase Analytics에 익명 이용 통계가 전송될 수 있습니다. 알림은 위치 선택 화면에서 언제든 취소할 수 있습니다.",
    "5. 권한" to "VPN 연결(VpnService), 인터넷, 알림, 연결 유지 작업 예약 권한을 사용합니다. 앱별 제외 기능을 위해 기기에 설치된 실행 가능한 앱 목록을 기기 안에서만 조회합니다.",
    "6. 제3자 제공" to "개발자는 수집한 정보를 판매하지 않습니다. 위 3·4항의 Google 서비스(AdMob, Firebase) 외의 제3자에게 정보를 제공하지 않습니다.",
    "7. 주의 사항" to "공개 자원봉사 서버는 상업용 VPN만큼의 보안·안정성을 보장하지 않습니다. 금융 거래 등 민감한 용도에는 사용하지 마세요. 불법적인 목적으로 사용해서는 안 됩니다.",
    "8. 문의" to "happyfamily1984.3@gmail.com",
)

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val text = remember {
        val crash = java.io.File(ctx.filesDir, com.happyfamily1984.bungaevpn.BungaeApp.CRASH_FILE)
            .takeIf { it.exists() }?.readText()
        buildString {
            append("버전 ").append(BuildConfig.VERSION_NAME).append(" / Android ").append(android.os.Build.VERSION.RELEASE)
                .append(" / ").append(android.os.Build.MODEL).append("\n\n")
            if (crash != null) append("■ 마지막 비정상 종료\n").append(crash.take(4000)).append("\n\n")
            append("■ 최근 연결 기록\n").append(com.happyfamily1984.bungaevpn.vpn.VpnController.recentLog().ifBlank { "(기록 없음)" })
        }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("진단 기록", onBack) {
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(C.Purple)
                    .clickable {
                        val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("진단 기록", text))
                        android.widget.Toast.makeText(ctx, "복사했습니다", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("복사", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
        }
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                text, color = C.Muted, fontSize = 11.sp, lineHeight = 15.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            )
        }
    }
}
