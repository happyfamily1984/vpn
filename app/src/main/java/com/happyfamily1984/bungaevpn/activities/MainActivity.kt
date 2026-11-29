package com.happyfamily1984.bungaevpn.activities

import android.Manifest
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.happyfamily1984.bungaevpn.BungaeApp
import com.happyfamily1984.bungaevpn.ads.Ads
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import com.happyfamily1984.bungaevpn.ads.BannerAd
import com.happyfamily1984.bungaevpn.data.PremiumInterest
import com.happyfamily1984.bungaevpn.ui.AppExclusionScreen
import com.happyfamily1984.bungaevpn.ui.PremiumDialog
import com.happyfamily1984.bungaevpn.ui.BungaeTheme
import com.happyfamily1984.bungaevpn.ui.C
import com.happyfamily1984.bungaevpn.ui.DiagnosticsScreen
import com.happyfamily1984.bungaevpn.ui.HomeScreen
import com.happyfamily1984.bungaevpn.ui.MainViewModel
import com.happyfamily1984.bungaevpn.ui.PrivacyScreen
import com.happyfamily1984.bungaevpn.ui.ServersScreen
import com.happyfamily1984.bungaevpn.ui.SettingsScreen
import com.happyfamily1984.bungaevpn.vpn.VpnController
import com.happyfamily1984.bungaevpn.vpn.VpnState

enum class Screen { Home, Servers, Settings, Apps, Privacy, Diag }

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()
    private var pendingConnect = false

    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) doConnect()
        else pendingConnect = false
    }

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestVpnThenConnect()
    }

    /** 출시 알림 신청 시 알림 권한 요청 (결과와 관계없이 신청은 기록) */
    private val newsPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val firstLaunch = savedInstanceState == null
        // 직전 실행이 비정상 종료됐으면 광고 없이 시작하고 원인을 보여준다
        val crashText = if (firstLaunch) BungaeApp.recentCrash(this) else null
        Ads.safeMode = crashText != null
        // 첫 실행 안내에 동의한 뒤에만 광고를 시작
        if (vm.prefs.consentAccepted) Ads.init(this)

        setContent {
            BungaeTheme {
                val stack = remember { mutableStateListOf(Screen.Home) }
                var showExit by remember { mutableStateOf(false) }
                var showConsent by remember { mutableStateOf(!vm.prefs.consentAccepted) }
                var showPremium by remember { mutableStateOf(false) }
                var showCrash by remember { mutableStateOf(crashText) }
                var premiumSignedUp by remember { mutableStateOf(PremiumInterest.isSignedUp(this@MainActivity)) }
                val state by vm.vpnState.collectAsState()
                val traffic by vm.traffic.collectAsState()

                fun go(s: Screen) { stack.add(s) }
                fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

                // 앱 실행 시 자동 연결
                LaunchedEffect(vm.countries.isNotEmpty()) {
                    if (firstLaunch && vm.autoConnect && vm.prefs.consentAccepted &&
                        vm.countries.isNotEmpty() && state == VpnState.Disconnected
                    ) onPower()
                }

                // 뒤로가기: 하위 화면 → 이전 화면, 홈 → 종료 확인
                BackHandler(enabled = !showExit) {
                    if (stack.size > 1) back() else showExit = true
                }

                Column(Modifier.fillMaxSize().background(C.screen).systemBarsPadding()) {
                  Box(Modifier.weight(1f)) {
                    AnimatedContent(stack.last(), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "nav") { screen ->
                        when (screen) {
                            Screen.Home -> HomeScreen(
                                state = state, traffic = traffic, pingMs = vm.pingMs,
                                selTitle = vm.selectionTitle(), selFlag = vm.selectionFlag(),
                                onPower = { onPower() },
                                onOpenServers = { go(Screen.Servers) },
                                onOpenSettings = { go(Screen.Settings) },
                            )
                            Screen.Servers -> ServersScreen(
                                vm, onBack = { back() }, onOpenSettings = { go(Screen.Settings) },
                                onPicked = {
                                    back()
                                    // 연결 중이면 새 위치로 바로 다시 연결
                                    if (state is VpnState.Connected || state is VpnState.Connecting || state is VpnState.Checking) requestVpnThenConnect()
                                },
                                premiumSignedUp = premiumSignedUp,
                                onPremium = { showPremium = true },
                            )
                            Screen.Settings -> SettingsScreen(vm, onBack = { back() },
                                onOpenApps = { go(Screen.Apps) }, onOpenPrivacy = { go(Screen.Privacy) },
                                onOpenDiag = { go(Screen.Diag) })
                            Screen.Apps -> AppExclusionScreen(vm, onBack = { back() })
                            Screen.Privacy -> PrivacyScreen(onBack = { back() })
                            Screen.Diag -> DiagnosticsScreen(onBack = { back() })
                        }
                    }
                  }
                    // 하단 배너: 홈과 위치 선택 화면에만 (설정·약관 화면에는 없음)
                    if (stack.last() == Screen.Home || stack.last() == Screen.Servers) BannerAd()
                }

                showCrash?.let { text ->
                    AlertDialog(
                        onDismissRequest = {},
                        containerColor = C.CardHi,
                        title = { Text("앱이 비정상 종료되었습니다", color = C.Fg, fontWeight = FontWeight.Bold) },
                        text = {
                            androidx.compose.foundation.layout.Column {
                                Text("이번에는 광고 없이 실행합니다. 아래 기록을 복사해 개발자에게 보내 주세요.",
                                    color = C.Muted, fontSize = 13.sp)
                                Text(
                                    text.take(2500), color = C.Muted, fontSize = 10.sp, lineHeight = 13.sp,
                                    modifier = Modifier.padding(top = 8.dp).heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState()),
                                )
                            }
                        },
                        confirmButton = {
                            TextButton({
                                runCatching {
                                    getSystemService(android.content.ClipboardManager::class.java)
                                        .setPrimaryClip(android.content.ClipData.newPlainText("오류 기록", text))
                                }
                                java.io.File(filesDir, BungaeApp.CRASH_FILE).delete()
                                showCrash = null
                            }) { Text("복사하고 닫기", color = C.Cyan, fontSize = 16.sp) }
                        },
                        dismissButton = {
                            TextButton({ java.io.File(filesDir, BungaeApp.CRASH_FILE).delete(); showCrash = null }) {
                                Text("닫기", color = C.Muted, fontSize = 16.sp)
                            }
                        },
                    )
                }

                if (showPremium) {
                    PremiumDialog(
                        signedUp = premiumSignedUp,
                        onSignUp = {
                            PremiumInterest.signUp(this@MainActivity)
                            premiumSignedUp = true
                            if (Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) newsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        onCancelSignUp = {
                            PremiumInterest.cancel(this@MainActivity)
                            premiumSignedUp = false
                            showPremium = false
                        },
                        onDismiss = { showPremium = false },
                    )
                }

                if (showExit) {
                    AlertDialog(
                        onDismissRequest = { showExit = false },
                        containerColor = C.CardHi,
                        title = { Text("앱을 종료하겠습니까?", color = C.Fg, fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                if (state is VpnState.Connected) "VPN 연결은 종료 후에도 유지됩니다. 끊으려면 전원 버튼을 눌러 주세요."
                                else "번개 VPN을 종료합니다.",
                                color = C.Muted,
                            )
                        },
                        confirmButton = { TextButton({ showExit = false; finish() }) { Text("예", color = C.Cyan, fontSize = 16.sp) } },
                        dismissButton = { TextButton({ showExit = false }) { Text("아니요", color = C.Muted, fontSize = 16.sp) } },
                    )
                }

                if (showConsent) {
                    AlertDialog(
                        onDismissRequest = {},
                        containerColor = C.CardHi,
                        title = { Text("시작하기 전에", color = C.Fg, fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                "번개 VPN은 쓰쿠바 대학 VPN Gate 학술 실험의 무료 공개 서버를 사용합니다.\n\n" +
                                    "• 연결하면 인터넷 트래픽이 자원봉사 서버를 거칩니다.\n" +
                                    "• 서버 운영자는 남용 방지를 위해 접속 기록을 보관할 수 있습니다.\n" +
                                    "• 금융 거래 등 민감한 용도에는 사용하지 마세요.\n\n" +
                                    "개발자는 이름·연락처 같은 개인정보를 수집하지 않습니다. 무료 제공을 위해 화면 하단에 광고가 표시됩니다.",
                                color = C.Muted, lineHeight = 20.sp,
                            )
                        },
                        confirmButton = {
                            TextButton({ vm.prefs.consentAccepted = true; showConsent = false; Ads.init(this@MainActivity) }) {
                                Text("동의하고 시작", color = C.Cyan, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = { TextButton({ finish() }) { Text("종료", color = C.Muted, fontSize = 16.sp) } },
                    )
                }
            }
        }
    }

    private fun onPower() {
        when (vm.vpnState.value) {
            is VpnState.Connected, is VpnState.Connecting, is VpnState.Checking -> VpnController.disconnect()
            else -> {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else requestVpnThenConnect()
            }
        }
    }

    private fun requestVpnThenConnect() {
        pendingConnect = true
        val intent = VpnService.prepare(this)
        if (intent != null) vpnPermission.launch(intent) else doConnect()
    }

    private fun doConnect() {
        pendingConnect = false
        vm.startConnect()
    }
}
