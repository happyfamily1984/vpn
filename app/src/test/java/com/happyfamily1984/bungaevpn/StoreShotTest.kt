package com.happyfamily1984.bungaevpn

import android.app.Application
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.happyfamily1984.bungaevpn.ui.BungaeTheme
import com.happyfamily1984.bungaevpn.ui.C
import com.happyfamily1984.bungaevpn.ui.HomeScreen
import com.happyfamily1984.bungaevpn.ui.MainViewModel
import com.happyfamily1984.bungaevpn.ui.PrivacyScreen
import com.happyfamily1984.bungaevpn.ui.ServersScreen
import com.happyfamily1984.bungaevpn.ui.SettingsScreen
import com.happyfamily1984.bungaevpn.vpn.Traffic
import com.happyfamily1984.bungaevpn.vpn.VpnState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** 스토어 등록용 원본 화면 (1080x2100). 제목 합성은 scripts/store_assets.py 가 한다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h700dp-xxhdpi", application = Application::class)
class StoreShotTest {
    @get:Rule val compose = createComposeRule()
    private val out = "build/store-raw"

    private fun vm(): MainViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "vpngate.csv").writeText(javaClass.classLoader!!.getResource("vpngate-sample.csv")!!.readText())
        app.getSharedPreferences("bungae_prefs", 0).edit().putBoolean("consent", true).commit()
        val vm = MainViewModel(app)
        repeat(100) {
            if (vm.countries.isNotEmpty()) return vm
            shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50)
        }
        return vm
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { BungaeTheme { Box(Modifier.fillMaxSize().background(C.screen).padding(top = 12.dp)) { content() } } }
        compose.mainClock.advanceTimeBy(1500)
        captureScreenRoboImage("$out/$name.png")
    }

    @Test fun s01() { val v = vm(); shot("01") { HomeScreen(VpnState.Disconnected, Traffic(), null, v.selectionTitle(), v.selectionFlag(), {}, {}, {}) } }
    @Test fun s02() { val v = vm(); val s = v.candidates().first()
        shot("02") { HomeScreen(VpnState.Connected(s, SystemClock.elapsedRealtime() - 1_847_000), Traffic(52.4, 14.8), 38, v.selectionTitle(), v.selectionFlag(), {}, {}, {}) } }
    @Test fun s03() { val v = vm(); shot("03") { ServersScreen(v, {}, {}, {}) } }
    @Test fun s04() { val v = vm(); shot("04") { HomeScreen(VpnState.Checking(null), Traffic(), null, v.selectionTitle(), v.selectionFlag(), {}, {}, {}) } }
    @Test fun s05() { val v = vm(); shot("05") { SettingsScreen(v, {}, {}, {}) } }
    @Test fun s06() { shot("06") { PrivacyScreen {} } }
}
