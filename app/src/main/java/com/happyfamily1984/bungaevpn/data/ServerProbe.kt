package com.happyfamily1984.bungaevpn.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.InetSocketAddress
import java.net.Socket

/**
 * 휴대폰에서 직접 서버 포트에 TCP 연결을 시도해 응답하는 서버만 고른다.
 * (VPN Gate 목록의 속도는 VPN Gate 쪽에서 잰 값이라, 실제로는 닫혀 있는 서버가 많다)
 */
object ServerProbe {
    private const val TIMEOUT_MS = 2500
    const val MAX_REMOTES = 8

    data class Result(val server: VpnServer, val rttMs: Int?)

    suspend fun rank(pool: List<VpnServer>, pinnedFirst: VpnServer? = null): List<VpnServer> = coroutineScope {
        val tcp = pool.filter { it.proto == "tcp" }
        val udp = pool.filter { it.proto == "udp" }
        val probed = tcp.map { s -> async { Result(s, rtt(s)) } }.awaitAll()
        val reachable = probed.filter { it.rttMs != null }
            // 속도가 빠르고 내 휴대폰에서 가까운 서버 우선
            .sortedByDescending { it.server.speedMbps / (1.0 + it.rttMs!! / 80.0) }
            .map { it.server }
        // VPN Gate 가 직접 운영하는 public-vpn 서버는 안정적이므로 한 곳을 앞쪽(2번째)에 둔다
        val official = reachable.firstOrNull { it.hostName.startsWith("public-vpn") }
        val reachableOrdered = if (official != null && reachable.indexOf(official) > 1) {
            val rest = reachable.filter { it != official }
            rest.take(1) + official + rest.drop(1)
        } else reachable
        val ordered = buildList {
            if (pinnedFirst != null && (pinnedFirst.proto == "udp" || pinnedFirst in reachable)) add(pinnedFirst)
            addAll(reachableOrdered.filter { it != pinnedFirst })
            // UDP 서버는 미리 확인할 수 없으므로 뒤에 붙인다
            addAll(udp.filter { it != pinnedFirst }.sortedByDescending { it.speedBps }.take(3))
        }
        ordered.take(MAX_REMOTES)
    }

    private fun rtt(s: VpnServer): Int? = try {
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(s.ip, s.port), TIMEOUT_MS) }
        ((System.nanoTime() - start) / 1_000_000).toInt()
    } catch (_: Exception) {
        null
    }
}
