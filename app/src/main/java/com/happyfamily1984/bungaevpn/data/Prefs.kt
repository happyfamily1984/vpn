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
}
