package com.happyfamily1984.bungaevpn

import com.happyfamily1984.bungaevpn.vpn.VpnController
import de.blinkt.openvpn.core.ICSOpenVPNApplication
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BungaeApp : ICSOpenVPNApplication() {
    override fun onCreate() {
        installCrashRecorder()
        super.onCreate()
        // :openvpn 프로세스에서는 UI 컨트롤러가 필요 없다
        if (!isServiceProcess()) VpnController.init(this)
    }

    /** 앱이 비정상 종료되면 원인을 파일에 남긴다 (설정 > 진단 기록에서 확인) */
    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                val proc = if (android.os.Build.VERSION.SDK_INT >= 28) getProcessName() else "?"
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                File(filesDir, CRASH_FILE).writeText("[$time] 버전=${BuildConfig.VERSION_NAME} 프로세스=$proc 스레드=${t.name}\n$sw")
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(t, e)
        }
    }

    private fun isServiceProcess(): Boolean {
        val name = if (android.os.Build.VERSION.SDK_INT >= 28) getProcessName() else null
        return name?.endsWith(":openvpn") == true
    }

    companion object {
        const val CRASH_FILE = "last_crash.txt"
    }
}
