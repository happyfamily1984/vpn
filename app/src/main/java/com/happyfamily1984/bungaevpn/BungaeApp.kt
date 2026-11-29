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
    // 자동 시작 구성요소(ContentProvider)는 onCreate 보다 먼저 실행되므로
    // 그 단계의 종료 원인도 남기려면 여기서 기록기를 설치해야 한다
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        installCrashRecorder()
    }

    override fun onCreate() {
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

        /**
         * 이번 버전에서 최근 10분 안에 비정상 종료가 있었으면 그 기록을 돌려준다.
         * (있으면 이번 실행은 광고 없이 안전 모드로 시작하고 기록을 보여준다)
         */
        fun recentCrash(context: android.content.Context): String? {
            val f = File(context.filesDir, CRASH_FILE)
            if (!f.exists() || System.currentTimeMillis() - f.lastModified() > 10 * 60_000L) return null
            val text = f.readText()
            return if (text.contains("버전=${BuildConfig.VERSION_NAME} ")) text else null
        }
    }
}
