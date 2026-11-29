package com.happyfamily1984.bungaevpn

import com.happyfamily1984.bungaevpn.vpn.VpnController
import de.blinkt.openvpn.core.ICSOpenVPNApplication

class BungaeApp : ICSOpenVPNApplication() {
    override fun onCreate() {
        super.onCreate()
        // :openvpn 프로세스에서는 UI 컨트롤러가 필요 없다
        if (!isServiceProcess()) VpnController.init(this)
    }

    private fun isServiceProcess(): Boolean {
        val name = if (android.os.Build.VERSION.SDK_INT >= 28) getProcessName() else null
        return name?.endsWith(":openvpn") == true
    }
}
