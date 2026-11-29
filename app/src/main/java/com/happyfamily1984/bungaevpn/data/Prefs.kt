package com.happyfamily1984.bungaevpn.data

import android.content.Context
import android.content.SharedPreferences

/** 사용자 설정 저장소 */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("bungae_prefs", Context.MODE_PRIVATE)

    var consentAccepted: Boolean
        get() = sp.getBoolean("consent", false)
        set(v) = sp.edit().putBoolean("consent", v).apply()

    var autoConnect: Boolean
        get() = sp.getBoolean("auto_connect", false)
        set(v) = sp.edit().putBoolean("auto_connect", v).apply()

    var reconnect: Boolean
        get() = sp.getBoolean("reconnect", true)
        set(v) = sp.edit().putBoolean("reconnect", v).apply()

    /** "auto" | "udp" | "tcp" */
    var protocol: String
        get() = sp.getString("protocol", "auto") ?: "auto"
        set(v) = sp.edit().putString("protocol", v).apply()

    var excludedApps: Set<String>
        get() = sp.getStringSet("excluded_apps", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("excluded_apps", v).apply()

    /** "auto" | "country:JP" | "server:호스트명" */
    var selection: String
        get() = sp.getString("selection", "auto") ?: "auto"
        set(v) = sp.edit().putString("selection", v).apply()

    /** 연결에 성공한 적이 있는 서버 IP */
    var goodIps: Set<String>
        get() = sp.getStringSet("good_ips", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("good_ips", v).apply()

    /** 최근(12시간 내) 접속을 거절한 서버 IP */
    fun badIps(): Set<String> {
        val now = System.currentTimeMillis()
        return (sp.getStringSet("bad_ips", emptySet()) ?: emptySet()).mapNotNull {
            val (ip, ts) = it.split("|").let { p -> if (p.size == 2) p[0] to (p[1].toLongOrNull() ?: 0L) else return@mapNotNull null }
            if (now - ts < 12 * 3600_000L) ip else null
        }.toSet()
    }

    fun markBad(ip: String) {
        val now = System.currentTimeMillis()
        val keep = (sp.getStringSet("bad_ips", emptySet()) ?: emptySet())
            .filter { !it.startsWith("$ip|") && now - (it.substringAfter("|").toLongOrNull() ?: 0L) < 12 * 3600_000L }
        sp.edit().putStringSet("bad_ips", (keep + "$ip|$now").toSet()).apply()
        goodIps = goodIps - ip
    }

    fun markGood(ip: String) {
        goodIps = (goodIps + ip).toList().takeLast(50).toSet()
        val keep = (sp.getStringSet("bad_ips", emptySet()) ?: emptySet()).filter { !it.startsWith("$ip|") }
        sp.edit().putStringSet("bad_ips", keep.toSet()).apply()
    }
}
