package com.happyfamily1984.bungaevpn.vpn

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import com.happyfamily1984.bungaevpn.data.Prefs
import com.happyfamily1984.bungaevpn.data.VpnServer
import de.blinkt.openvpn.VpnProfile
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.IOpenVPNServiceInternal
import de.blinkt.openvpn.core.LogItem
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import de.blinkt.openvpn.core.VpnStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface VpnState {
    data object Disconnected : VpnState
    /** 휴대폰에서 서버 응답 여부를 확인하는 단계 */
    data class Checking(val countryCode: String?) : VpnState
    data class Connecting(val server: VpnServer, val total: Int) : VpnState
    /** reconnecting: 연결 유지 중 잠깐 끊겨 같은 서버에 다시 붙는 중 */
    data class Connected(val server: VpnServer, val sinceElapsed: Long, val reconnecting: Boolean = false) : VpnState
    data class Failed(val message: String) : VpnState
}

data class Traffic(val downMbps: Double = 0.0, val upMbps: Double = 0.0)

/**
 * OpenVPN 엔진 제어.
 *
 * VPN Gate 서버들은 CA·클라이언트 인증서·암호 설정이 모두 같으므로, 여러 서버를 remote 목록으로
 * 묶어 OpenVPN 세션 하나로 시작한다. 실패한 서버에서 다음 서버로 넘어가는 일은 OpenVPN 이 한다.
 * (서비스를 반복해서 다시 시작하면 안드로이드의 포그라운드 서비스 제한에 걸려 앱이 종료된다.)
 */
object VpnController : VpnStatus.StateListener, VpnStatus.ByteCountListener, VpnStatus.LogListener {

    private const val OVERALL_TIMEOUT_MS = 90_000L
    private const val SERVICE_STOP_WAIT_MS = 2_500L
    private val NOISE = listOf(
        "MANAGEMENT: CMD", "Control Channel MTU", "Data Channel MTU", "Socket Buffers",
        "Socket flags", "TCPv4_CLIENT link local", "TLS: move_session", "TLS: tls_multi_process",
        "VERIFY OK: depth=3", "VERIFY OK: depth=2", "VERIFY OK: depth=1", "WARNING: No server certificate",
        "Re-using SSL/TLS context", "TCP/UDP: Preserving", "library versions",
    )

    private lateinit var app: Context
    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<VpnState>(VpnState.Disconnected)
    val state: StateFlow<VpnState> = _state

    private val _traffic = MutableStateFlow(Traffic())
    val traffic: StateFlow<Traffic> = _traffic

    private var candidates: List<VpnServer> = emptyList()
    private var userStopped = true
    private var lastCountAt = 0L
    private var attemptStartedAt = 0L
    private var serviceMayRun = false
    private var lastAttemptIp: String? = null
    private val failedIps = HashSet<String>()
    /** 처음 받은 전체 후보. 인증 방식을 바꿔 다시 돌 때 사용 */
    private var allCandidates: List<VpnServer> = emptyList()
    /** true: 공용 계정(vpn/vpn) 전송, false: 인증서만 */
    private var useCredentials = true
    private var freshRequest = false
    /** 이전 세션을 끄고 새 세션을 띄우기 전 대기 중 */
    private var restartPending = false

    /** 진단 화면용 최근 로그 */
    private val logLines = ArrayDeque<String>()
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    /** 연결 유지 중 재접속이 60초 넘게 안 되면 서버를 바꿔 새로 연결 */
    private val reconnectWatchdog = Runnable {
        val cur = _state.value
        if (cur is VpnState.Connected && cur.reconnecting && !userStopped) {
            log("앱: 재접속이 오래 걸려 서버를 바꿔 다시 연결")
            reconnectAfterDrop(cur.server)
        }
    }

    private val timeout = Runnable {
        if (_state.value is VpnState.Connecting) {
            log("앱: 전체 시간 초과, 연결 중단")
            userStopped = true
            stopService()
            _state.value = VpnState.Failed("응답하는 서버가 없습니다. 잠시 후 다시 시도하거나 다른 위치를 선택해 보세요.")
        }
    }

    fun init(context: Context) {
        app = context.applicationContext
        prefs = Prefs(app)
        VpnStatus.addStateListener(this)
        VpnStatus.addByteCountListener(this)
        VpnStatus.addLogListener(this)
    }

    fun setChecking(countryCode: String?) {
        userStopped = false
        failedIps.clear()
        useCredentials = true
        freshRequest = true
        _state.value = VpnState.Checking(countryCode)
    }

    /** VpnService.prepare() 승인 후, 응답 확인을 마친 서버 목록으로 호출 */
    fun connect(servers: List<VpnServer>) {
        main.removeCallbacks(timeout)
        if (servers.isEmpty()) {
            userStopped = true
            _state.value = VpnState.Failed("응답하는 서버를 찾지 못했습니다. 인터넷 연결을 확인하거나 다른 위치를 선택해 보세요.")
            return
        }
        candidates = servers
        if (freshRequest) { allCandidates = servers; freshRequest = false }
        userStopped = false
        lastAttemptIp = null
        _state.value = VpnState.Connecting(servers.first(), servers.size)
        // 이전 세션이 남아 있으면 먼저 끄고 서비스가 내려간 뒤 시작한다
        if (serviceMayRun || VpnStatus.isVPNActive()) {
            restartPending = true
            stopService()
            main.postDelayed({ restartPending = false; if (!userStopped) launch() }, SERVICE_STOP_WAIT_MS)
        } else {
            launch()
        }
    }

    fun disconnect() {
        userStopped = true
        restartPending = false
        main.removeCallbacks(reconnectWatchdog)
        main.removeCallbacks(timeout)
        stopService()
        _state.value = VpnState.Disconnected
        _traffic.value = Traffic()
    }

    private fun launch() {
        try {
            val profile = buildProfile(candidates, prefs.excludedApps, useCredentials)
            lastAttemptIp = null
            ProfileManager.setTemporaryProfile(app, profile)
            attemptStartedAt = SystemClock.elapsedRealtime()
            serviceMayRun = true
            log("앱: 서버 ${candidates.size}곳으로 연결 시작, 인증=${if (useCredentials) "계정+인증서" else "인증서만"} (${candidates.joinToString { it.ip + ":" + it.port + "/" + it.proto }})")
            VPNLaunchHelper.startOpenVpn(profile, app, "사용자 연결", false)
            main.postDelayed(timeout, OVERALL_TIMEOUT_MS)
        } catch (e: Exception) {
            log("앱: 시작 오류 $e")
            userStopped = true
            _state.value = VpnState.Failed("연결을 시작하지 못했습니다: ${e.message}")
        }
    }

    /** 엔진에 넘길 VPN 프로필 */
    internal fun buildProfile(servers: List<VpnServer>, excluded: Set<String>, withCredentials: Boolean = true): VpnProfile {
        val cp = ConfigParser()
        cp.parseConfig(StringReader(buildMergedConfig(servers)))
        val profile = cp.convertProfile()
        profile.mName = "번개 VPN"
        profile.mAllowedAppsVpn = HashSet(excluded)
        profile.mAllowedAppsVpnAreDisallowed = true
        profile.mConnections.forEach { it.mConnectTimeout = 6 }
        if (withCredentials) {
            // VPN Gate(SoftEther) 서버 공용 계정. 인증서와 함께 보낸다.
            profile.mAuthenticationType = VpnProfile.TYPE_USERPASS_CERTIFICATES
            profile.mUsername = "vpn"
            profile.mPassword = "vpn"
        }
        // 인증에 실패하면 엔진이 종료되고, 앱이 그 서버를 빼고 다시 시작한다.
        // (auth-retry 를 쓰면 같은 서버만 10초 간격으로 되풀이한다)
        profile.mUseCustomConfig = true
        // 응답 없는 서버는 빨리 포기하고 다음 remote 로
        profile.mCustomConfigOptions = "server-poll-timeout 8\nhand-window 20\ndata-ciphers-fallback AES-128-CBC\n" +
            // 서버가 보내는 ping-restart 10 은 LTE 에서 잠깐만 끊겨도 세션을 끊으므로 무시하고 60초로 둔다
            "pull-filter ignore \"ping-restart\"\nping 10\nping-restart 60\n"
        return profile
    }

    /** 첫 서버 설정을 바탕으로 remote 를 후보 수만큼 나열한 설정을 만든다 */
    internal fun buildMergedConfig(servers: List<VpnServer>): String {
        val base = servers.first().config.lineSequence()
            .filterNot { line ->
                val t = line.trim()
                t.startsWith("remote ") || t.startsWith("proto ") || t.startsWith("resolv-retry")
            }
            .joinToString("\n")
        val remotes = servers.joinToString("\n") { s ->
            "remote ${s.ip} ${s.port} ${if (s.proto == "udp") "udp" else "tcp-client"}"
        }
        return "$remotes\n$base\n"
    }

    // ---- 엔진 콜백 (임의 스레드) ----

    override fun updateState(
        state: String?, logmessage: String?, localizedResId: Int,
        level: ConnectionStatus?, intent: Intent?,
    ) {
        main.post { onLevel(level, state, logmessage) }
    }

    private fun onLevel(level: ConnectionStatus?, raw: String?, msg: String?) {
        val current = _state.value
        when (level) {
            ConnectionStatus.LEVEL_CONNECTED -> {
                main.removeCallbacks(timeout)
                main.removeCallbacks(reconnectWatchdog)
                if (current is VpnState.Connected) {
                    if (current.reconnecting) {
                        log("앱: 재접속 완료")
                        _state.value = current.copy(reconnecting = false)
                    }
                    return
                }
                if (userStopped) return
                // CONNECTED 메시지에 실제 접속한 서버 IP 가 들어 있다
                val server = candidates.firstOrNull { msg?.contains(it.ip) == true }
                    ?: (current as? VpnState.Connecting)?.server
                    ?: candidates.firstOrNull() ?: return
                log("앱: 연결됨 → ${server.hostName} (${server.ip})")
                prefs.markGood(server.ip)
                // 정상 연결됐으니 예전 비정상 종료 기록은 지운다
                try { java.io.File(app.filesDir, "last_crash.txt").delete() } catch (_: Exception) {}
                _state.value = VpnState.Connected(server, SystemClock.elapsedRealtime())
            }
            ConnectionStatus.LEVEL_CONNECTING_NO_SERVER_REPLY_YET,
            ConnectionStatus.LEVEL_CONNECTING_SERVER_REPLIED,
            ConnectionStatus.LEVEL_NONETWORK -> {
                // 연결된 상태에서 엔진이 다시 접속 중이면 화면에 '재연결 중' 표시
                if (current is VpnState.Connected && !current.reconnecting && !userStopped) {
                    log("앱: 연결 잠시 끊김 ($raw), 재접속 중")
                    _state.value = current.copy(reconnecting = true)
                    main.removeCallbacks(reconnectWatchdog)
                    main.postDelayed(reconnectWatchdog, 60_000L)
                }
                // 지금 시도 중인 서버를 화면에 표시
                if (current is VpnState.Connecting) {
                    candidates.firstOrNull { msg?.contains(it.ip) == true }?.let {
                        _state.value = VpnState.Connecting(it, candidates.size)
                    }
                }
            }
            ConnectionStatus.LEVEL_AUTH_FAILED -> {
                log("앱: 인증 실패 (${lastAttemptIp ?: "?"})")
                lastAttemptIp?.let { failedIps += it; prefs.markBad(it) }
            }
            ConnectionStatus.LEVEL_NOTCONNECTED -> {
                if (raw == "NOPROCESS") serviceMayRun = false
                if (userStopped) {
                    if (current !is VpnState.Failed) _state.value = VpnState.Disconnected
                    return
                }
                // 이번 시도에서 아직 어떤 서버에도 접속하지 않았다면 이전 세션의 종료 신호
                // (서버 접속을 한 번도 시도하지 못한 채 엔진이 죽는 경우는 전체 시간 초과가 처리)
                if (raw == "NOPROCESS" || restartPending || lastAttemptIp == null) return
                when (current) {
                    is VpnState.Connected -> {
                        log("앱: 연결이 끊어짐 (상태=$raw, $msg)")
                        if (prefs.reconnect) {
                            reconnectAfterDrop(current.server)
                        } else {
                            userStopped = true
                            _state.value = VpnState.Failed("VPN 연결이 끊어졌습니다. 다시 연결해 주세요.")
                        }
                    }
                    is VpnState.Connecting -> {
                        main.removeCallbacks(timeout)
                        // 엔진이 끝나 버렸으면 실패한 서버를 빼고 남은 서버로 다시 시작
                        lastAttemptIp?.let { failedIps += it }
                        val rest = candidates.filter { it.ip !in failedIps }
                        if (rest.isNotEmpty() && rest.size < candidates.size) {
                            log("앱: 남은 서버 ${rest.size}곳으로 다시 시도")
                            connect(rest)
                        } else if (rest.isEmpty() && useCredentials && allCandidates.isNotEmpty()) {
                            // 모든 서버가 계정 인증을 거절 → 인증서만으로 한 바퀴 더
                            log("앱: 인증 방식을 바꿔 전체 서버 다시 시도")
                            useCredentials = false
                            failedIps.clear()
                            connect(allCandidates)
                        } else {
                            userStopped = true
                            _state.value = VpnState.Failed("연결이 종료되었습니다 (${raw ?: "알 수 없음"}). 다시 시도해 주세요.")
                        }
                    }
                    else -> {}
                }
            }
            else -> {}
        }
    }

    /** 끊긴 서버를 먼저 다시 시도하고, 안 되면 처음 후보 목록의 다른 서버로 */
    private fun reconnectAfterDrop(server: VpnServer) {
        main.removeCallbacks(reconnectWatchdog)
        failedIps.clear()
        val pool = (listOf(server) + allCandidates.filter { it.ip != server.ip })
            .ifEmpty { listOf(server) }
        log("앱: 자동 재연결 (${pool.size}곳)")
        connect(pool)
    }

    override fun setConnectedVPN(uuid: String?) {}

    override fun updateByteCount(`in`: Long, out: Long, diffIn: Long, diffOut: Long) {
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastCountAt == 0L) 2.0 else ((now - lastCountAt) / 1000.0).coerceAtLeast(0.5)
        lastCountAt = now
        _traffic.value = Traffic(diffIn * 8 / dt / 1_000_000.0, diffOut * 8 / dt / 1_000_000.0)
    }

    override fun newLog(logItem: LogItem?) {
        val text = try { logItem?.getString(app) } catch (_: Exception) { null } ?: return
        // 지금 접속을 시도하는 서버 IP 기록
        if (text.startsWith("Attempting to establish") || text.contains("link remote:")) {
            Regex("\\[AF_INET\\]([0-9.]+)").find(text)?.groupValues?.get(1)?.let { ip ->
                lastAttemptIp = ip
                main.post {
                    val cur = _state.value
                    if (cur is VpnState.Connecting) candidates.firstOrNull { it.ip == ip }?.let {
                        _state.value = VpnState.Connecting(it, candidates.size)
                    }
                }
            }
        }
        // 설정 덤프처럼 긴 디버그 출력은 진단 기록에서 제외
        if (text.startsWith("  ") || text.startsWith("Connection profiles")) return
        // 반복되는 저수준 출력도 제외해 여러 서버 시도가 한 화면에 담기게 한다
        if (NOISE.any { text.startsWith(it) }) return
        log(text)
    }

    @Synchronized
    fun log(text: String) {
        logLines.addLast("${timeFmt.format(Date())} $text")
        while (logLines.size > 600) logLines.removeFirst()
    }

    @Synchronized
    fun recentLog(): String = logLines.joinToString("\n")

    private fun stopService() {
        val intent = Intent(app, OpenVPNService::class.java).setAction(OpenVPNService.START_SERVICE)
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                try {
                    IOpenVPNServiceInternal.Stub.asInterface(service).stopVPN(false)
                } catch (_: Exception) {
                }
                try { app.unbindService(this) } catch (_: Exception) {}
            }
            override fun onServiceDisconnected(name: ComponentName?) {}
        }
        try {
            app.bindService(intent, conn, Context.BIND_AUTO_CREATE)
        } catch (_: Exception) {
        }
    }
}
