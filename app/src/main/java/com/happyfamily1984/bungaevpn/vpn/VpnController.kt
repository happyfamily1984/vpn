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
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.IOpenVPNServiceInternal
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import de.blinkt.openvpn.core.VpnStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.StringReader

sealed interface VpnState {
    data object Disconnected : VpnState
    data class Connecting(val server: VpnServer, val attempt: Int, val total: Int) : VpnState
    data class Connected(val server: VpnServer, val sinceElapsed: Long) : VpnState
    data class Failed(val message: String) : VpnState
}

data class Traffic(val downMbps: Double = 0.0, val upMbps: Double = 0.0)

/**
 * OpenVPN 엔진 제어. 후보 서버를 순서대로 시도하고, 정해진 시간 안에 연결되지 않으면 다음 서버로 넘어간다.
 */
object VpnController : VpnStatus.StateListener, VpnStatus.ByteCountListener {

    private const val ATTEMPT_TIMEOUT_MS = 20_000L

    private lateinit var app: Context
    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<VpnState>(VpnState.Disconnected)
    val state: StateFlow<VpnState> = _state

    private val _traffic = MutableStateFlow(Traffic())
    val traffic: StateFlow<Traffic> = _traffic

    private var candidates: List<VpnServer> = emptyList()
    private var index = 0
    private var userStopped = true
    private var lastCountAt = 0L
    private var attemptStartedAt = 0L

    private val timeout = Runnable { tryNext("응답 없음") }

    fun init(context: Context) {
        app = context.applicationContext
        prefs = Prefs(app)
        VpnStatus.addStateListener(this)
        VpnStatus.addByteCountListener(this)
    }

    /** VpnService.prepare() 승인 후 호출 */
    fun connect(servers: List<VpnServer>) {
        if (servers.isEmpty()) {
            _state.value = VpnState.Failed("연결할 서버가 없습니다")
            return
        }
        candidates = servers
        index = 0
        userStopped = false
        start(candidates[0])
    }

    fun disconnect() {
        userStopped = true
        main.removeCallbacks(timeout)
        stopService()
        _state.value = VpnState.Disconnected
        _traffic.value = Traffic()
    }

    private fun start(server: VpnServer) {
        _state.value = VpnState.Connecting(server, index + 1, candidates.size)
        attemptStartedAt = SystemClock.elapsedRealtime()
        _traffic.value = Traffic()
        try {
            val cp = ConfigParser()
            cp.parseConfig(StringReader(server.config))
            val profile = cp.convertProfile()
            profile.mName = "${server.countryCode} ${server.hostName}"
            profile.mAllowedAppsVpn = HashSet(prefs.excludedApps)
            profile.mAllowedAppsVpnAreDisallowed = true
            ProfileManager.setTemporaryProfile(app, profile)
            VPNLaunchHelper.startOpenVpn(profile, app, "사용자 연결", true)
            main.removeCallbacks(timeout)
            main.postDelayed(timeout, ATTEMPT_TIMEOUT_MS)
        } catch (e: Exception) {
            tryNext(e.message ?: "설정 오류")
        }
    }

    private fun tryNext(reason: String) {
        main.removeCallbacks(timeout)
        if (userStopped) return
        index++
        if (index < candidates.size) {
            start(candidates[index])
        } else {
            userStopped = true
            stopService()
            _state.value = VpnState.Failed("연결하지 못했습니다 ($reason). 다른 위치를 선택해 보세요.")
        }
    }

    // ---- 엔진 콜백 (임의 스레드) ----

    override fun updateState(
        state: String?, logmessage: String?, localizedResId: Int,
        level: ConnectionStatus?, intent: Intent?,
    ) {
        main.post { onLevel(level, state) }
    }

    private fun onLevel(level: ConnectionStatus?, raw: String?) {
        val current = _state.value
        when (level) {
            ConnectionStatus.LEVEL_CONNECTED -> {
                main.removeCallbacks(timeout)
                val server = when (current) {
                    is VpnState.Connecting -> current.server
                    is VpnState.Connected -> return
                    else -> candidates.getOrNull(index) ?: return
                }
                _state.value = VpnState.Connected(server, SystemClock.elapsedRealtime())
            }
            ConnectionStatus.LEVEL_AUTH_FAILED -> tryNext("인증 실패")
            ConnectionStatus.LEVEL_NOTCONNECTED -> {
                // 다음 서버로 교체 중에 오는 NOTCONNECTED 는 무시
                // (이전 프로세스 종료 신호가 새 시도 직후에 도착할 수 있음)
                if (current is VpnState.Connecting &&
                    (raw == "NOPROCESS" || SystemClock.elapsedRealtime() - attemptStartedAt < 4000)
                ) return
                when {
                    userStopped -> _state.value = VpnState.Disconnected
                    current is VpnState.Connected && prefs.reconnect -> {
                        index = (index + 1).coerceAtMost(candidates.size)
                        if (index < candidates.size) start(candidates[index])
                        else { userStopped = true; _state.value = VpnState.Disconnected }
                    }
                    current is VpnState.Connected -> {
                        userStopped = true
                        _state.value = VpnState.Disconnected
                    }
                    current is VpnState.Connecting -> tryNext("연결 종료")
                    else -> {}
                }
            }
            else -> {}
        }
    }

    override fun setConnectedVPN(uuid: String?) {}

    override fun updateByteCount(`in`: Long, out: Long, diffIn: Long, diffOut: Long) {
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastCountAt == 0L) 2.0 else ((now - lastCountAt) / 1000.0).coerceAtLeast(0.5)
        lastCountAt = now
        _traffic.value = Traffic(diffIn * 8 / dt / 1_000_000.0, diffOut * 8 / dt / 1_000_000.0)
    }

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
        app.bindService(intent, conn, Context.BIND_AUTO_CREATE)
    }

    /** 앱 재시작 시 엔진이 이미 연결 중이면 상태를 복원 */
    fun isEngineActive(): Boolean = VpnStatus.isVPNActive()
}
