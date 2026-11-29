package com.happyfamily1984.bungaevpn.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.happyfamily1984.bungaevpn.data.CountryGroup
import com.happyfamily1984.bungaevpn.data.Prefs
import com.happyfamily1984.bungaevpn.data.ServerProbe
import com.happyfamily1984.bungaevpn.data.VpnGateRepository
import com.happyfamily1984.bungaevpn.data.VpnServer
import com.happyfamily1984.bungaevpn.vpn.VpnController
import com.happyfamily1984.bungaevpn.vpn.VpnState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    private val repo = VpnGateRepository(app)

    private var allServers: List<VpnServer> = emptyList()
    var countries by mutableStateOf<List<CountryGroup>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var loadError by mutableStateOf<String?>(null); private set
    var sortByPing by mutableStateOf(false)
    var selection by mutableStateOf(prefs.selection); private set
    var autoConnect by mutableStateOf(prefs.autoConnect); private set
    var reconnect by mutableStateOf(prefs.reconnect); private set
    var protocol by mutableStateOf(prefs.protocol); private set
    var excludedApps by mutableStateOf(prefs.excludedApps); private set
    var pingMs by mutableStateOf<Int?>(null); private set

    val vpnState = VpnController.state
    val traffic = VpnController.traffic

    private var pingJob: Job? = null

    init {
        refresh(false)
        viewModelScope.launch {
            VpnController.state.collect { st ->
                if (st is VpnState.Connected) startPing() else { pingJob?.cancel(); pingMs = null }
            }
        }
    }

    fun refresh(force: Boolean, then: (() -> Unit)? = null) {
        if (loading) return
        loading = true
        loadError = null
        viewModelScope.launch {
            try {
                allServers = withContext(Dispatchers.IO) { repo.load(force) }
                rebuild()
                then?.invoke()
            } catch (e: Exception) {
                loadError = "서버 목록을 불러오지 못했습니다. 인터넷 연결을 확인해 주세요."
            } finally {
                loading = false
            }
        }
    }

    private fun rebuild() {
        countries = VpnGateRepository.fastCountries(allServers, protocol)
    }

    fun sortedCountries(): List<CountryGroup> =
        if (sortByPing) countries.sortedBy { if (it.bestPing > 0) it.bestPing else Int.MAX_VALUE }
        else countries

    fun select(sel: String) {
        selection = sel
        prefs.selection = sel
    }

    /** 현재 선택에 맞는 후보 서버 (빠른 순) */
    fun candidates(): List<VpnServer> {
        val pool = countries.flatMap { it.servers }.sortedByDescending { it.speedBps }
        return when {
            selection.startsWith("country:") -> {
                val code = selection.removePrefix("country:")
                pool.filter { it.countryCode == code }
            }
            selection.startsWith("server:") -> {
                val host = selection.removePrefix("server:")
                val s = pool.firstOrNull { it.hostName == host }
                if (s == null) pool
                else listOf(s) + pool.filter { it.countryCode == s.countryCode && it != s }
            }
            else -> pool
        }
    }

    /** 응답 확인 후 연결. (VPN 권한 승인 뒤 호출) */
    fun startConnect() {
        VpnController.setChecking(if (selection == "auto") null else selectionFlag())
        viewModelScope.launch {
            if (countries.isEmpty()) {
                try {
                    allServers = withContext(Dispatchers.IO) { repo.load(false) }
                    rebuild()
                } catch (_: Exception) {
                }
            }
            val all = candidates()
            val pool = (all.take(24) + all.filter { it.hostName.startsWith("public-vpn") || it.ip in prefs.goodIps }).distinct()
            val pinned = if (selection.startsWith("server:")) pool.firstOrNull() else null
            val ranked = withContext(Dispatchers.IO) { ServerProbe.rank(pool, pinned, prefs.goodIps, prefs.badIps()) }
            VpnController.log("앱: 응답 확인 ${pool.size}곳 중 ${ranked.size}곳 사용")
            // 확인하는 동안 사용자가 취소했으면 연결하지 않음
            if (VpnController.state.value is VpnState.Checking) VpnController.connect(ranked)
        }
    }

    /** 홈 카드에 표시할 선택 요약 */
    fun selectionTitle(): Pair<String, String> {
        val best = candidates().firstOrNull()
        return when {
            selection.startsWith("country:") -> {
                val c = countries.firstOrNull { it.code == selection.removePrefix("country:") }
                (c?.name ?: "선택한 국가") to (c?.let { "서버 ${it.servers.size}개 · 최고 ${it.bestSpeedMbps} Mbps" } ?: "목록을 불러오는 중")
            }
            selection.startsWith("server:") ->
                (best?.let { "${VpnGateRepository.koreanName(it.countryCode, it.countryName)} · ${it.hostName}" } ?: "선택한 서버") to
                    (best?.let { "${it.speedMbps} Mbps · ${it.proto.uppercase()}" } ?: "목록을 불러오는 중")
            else -> "자동 · 가장 빠른 서버" to (best?.let {
                "지금은 ${VpnGateRepository.koreanName(it.countryCode, it.countryName)} · ${it.speedMbps} Mbps"
            } ?: if (loading) "서버 목록을 불러오는 중" else "목록 없음")
        }
    }

    fun selectionFlag(): String = when {
        selection.startsWith("country:") -> selection.removePrefix("country:")
        selection.startsWith("server:") -> candidates().firstOrNull()?.countryCode ?: "AUTO"
        else -> "AUTO"
    }

    fun updateAutoConnect(v: Boolean) { autoConnect = v; prefs.autoConnect = v }
    fun updateReconnect(v: Boolean) { reconnect = v; prefs.reconnect = v }
    fun updateProtocol(v: String) { protocol = v; prefs.protocol = v; rebuild() }
    fun updateExcluded(v: Set<String>) { excludedApps = v; prefs.excludedApps = v }

    private fun startPing() {
        pingJob?.cancel()
        pingJob = viewModelScope.launch {
            while (isActive) {
                pingMs = withContext(Dispatchers.IO) { tcpPing() }
                delay(3000)
            }
        }
    }

    private fun tcpPing(): Int? = try {
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress("1.1.1.1", 443), 3000) }
        ((System.nanoTime() - start) / 1_000_000).toInt()
    } catch (_: Exception) {
        null
    }
}
