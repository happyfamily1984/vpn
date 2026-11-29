package com.happyfamily1984.bungaevpn.data

import android.content.Context
import android.util.Base64
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class VpnServer(
    val hostName: String,
    val ip: String,
    val score: Long,
    val ping: Int,
    val speedBps: Long,
    val countryName: String,
    val countryCode: String,
    val sessions: Int,
    val proto: String,
    val port: Int,
    val config: String,
) {
    val speedMbps: Int get() = (speedBps / 1_000_000L).toInt()
}

data class CountryGroup(
    val code: String,
    val name: String,
    val servers: List<VpnServer>,
) {
    val bestSpeedMbps: Int get() = servers.maxOfOrNull { it.speedMbps } ?: 0
    val bestPing: Int get() = servers.filter { it.ping > 0 }.minOfOrNull { it.ping } ?: 0
}

/**
 * VPN Gate(쓰쿠바 대학 학술 실험) 공개 서버 목록을 받아와 빠른 국가만 추려낸다.
 */
class VpnGateRepository(private val context: Context) {

    private val cacheFile get() = File(context.filesDir, "vpngate.csv")

    /** 네트워크에서 받고, 실패하면 저장해 둔 목록을 쓴다. */
    fun load(forceRefresh: Boolean): List<VpnServer> {
        val fresh = cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_MS
        if (!forceRefresh && fresh) {
            parse(cacheFile.readText()).takeIf { it.isNotEmpty() }?.let { return it }
        }
        for (url in API_URLS) {
            try {
                val text = download(url)
                val list = parse(text)
                if (list.isNotEmpty()) {
                    cacheFile.writeText(text)
                    return list
                }
            } catch (_: Exception) {
            }
        }
        if (cacheFile.exists()) return parse(cacheFile.readText())
        throw IllegalStateException("서버 목록을 받지 못했습니다")
    }

    private fun download(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "BungaeVPN/1.0")
        try {
            if (c.responseCode != 200) throw IllegalStateException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    companion object {
        private const val CACHE_MS = 30 * 60 * 1000L
        private val API_URLS = listOf(
            "https://www.vpngate.net/api/iphone/",
            "https://vpngate.net/api/iphone/",
        )

        /** 국가 최고 속도가 이 값 이상인 나라만 노출 */
        const val MIN_COUNTRY_MBPS = 100
        const val MAX_COUNTRIES = 5
        const val SERVERS_PER_COUNTRY = 16

        fun parse(text: String): List<VpnServer> {
            val out = ArrayList<VpnServer>()
            text.lineSequence().forEach { line ->
                if (line.isBlank() || line.startsWith("*") || line.startsWith("#")) return@forEach
                val f = line.split(",")
                if (f.size < 15) return@forEach
                val config = try {
                    String(Base64.decode(f[14], Base64.DEFAULT))
                } catch (_: Exception) {
                    return@forEach
                }
                if (!config.contains("remote ")) return@forEach
                val proto = Regex("(?m)^proto\\s+(\\w+)").find(config)?.groupValues?.get(1) ?: "tcp"
                val port = Regex("(?m)^remote\\s+\\S+\\s+(\\d+)").find(config)?.groupValues?.get(1)?.toIntOrNull() ?: 443
                out += VpnServer(
                    hostName = f[0],
                    ip = f[1],
                    score = f[2].toLongOrNull() ?: 0,
                    ping = f[3].toIntOrNull() ?: 0,
                    speedBps = f[4].toLongOrNull() ?: 0,
                    countryName = f[5],
                    countryCode = f[6].uppercase(),
                    sessions = f[7].toIntOrNull() ?: 0,
                    proto = proto.lowercase(),
                    port = port,
                    config = config,
                )
            }
            return out
        }

        /** 빠른 국가만 남긴다. 기준을 넘는 나라가 없으면 상위 국가를 그대로 보여준다. */
        fun fastCountries(all: List<VpnServer>, protocol: String): List<CountryGroup> {
            val usable = all.filter { it.speedBps > 0 && (protocol == "auto" || it.proto == protocol) }
            val groups = usable.groupBy { it.countryCode }.map { (code, list) ->
                CountryGroup(
                    code = code,
                    name = koreanName(code, list.first().countryName),
                    // 속도 상위 + VPN Gate 공식(public-vpn) 서버는 순위와 무관하게 포함
                    servers = list.sortedByDescending { it.speedBps }.let { sorted ->
                        (sorted.take(SERVERS_PER_COUNTRY) + sorted.filter { it.hostName.startsWith("public-vpn") }).distinct()
                    },
                )
            }.sortedByDescending { it.bestSpeedMbps }
            val fast = groups.filter { it.bestSpeedMbps >= MIN_COUNTRY_MBPS }
            return (fast.ifEmpty { groups }).take(MAX_COUNTRIES)
        }

        fun koreanName(code: String, fallback: String): String = when (code) {
            "JP" -> "일본"; "KR" -> "대한민국"; "US" -> "미국"; "TH" -> "태국"
            "VN" -> "베트남"; "RU" -> "러시아"; "RO" -> "루마니아"; "SE" -> "스웨덴"
            "CA" -> "캐나다"; "ID" -> "인도네시아"; "TW" -> "대만"; "HK" -> "홍콩"
            "SG" -> "싱가포르"; "DE" -> "독일"; "GB" -> "영국"; "FR" -> "프랑스"
            "NL" -> "네덜란드"; "AR" -> "아르헨티나"; "SA" -> "사우디아라비아"
            "AU" -> "호주"; "IN" -> "인도"; "PH" -> "필리핀"; "MY" -> "말레이시아"
            "CN" -> "중국"; "BR" -> "브라질"; "UA" -> "우크라이나"; "PL" -> "폴란드"
            else -> fallback
        }
    }
}
