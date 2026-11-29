package com.happyfamily1984.bungaevpn

import android.app.Application
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.happyfamily1984.bungaevpn.data.VpnGateRepository
import com.happyfamily1984.bungaevpn.ui.BungaeTheme
import com.happyfamily1984.bungaevpn.ui.C
import com.happyfamily1984.bungaevpn.ui.HomeScreen
import com.happyfamily1984.bungaevpn.ui.MainViewModel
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

/** 실제 앱 화면을 렌더링해 이미지로 저장 (디자인 확인·스토어 스크린샷용) */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi", application = Application::class)
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val out = System.getProperty("shotDir") ?: "build/shots"

    private fun sampleText() = javaClass.classLoader!!.getResource("vpngate-sample.csv")!!.readText()

    private fun viewModel(): MainViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "vpngate.csv").writeText(sampleText())
        app.getSharedPreferences("bungae_prefs", 0).edit().putBoolean("consent", true).commit()
        val vm = MainViewModel(app)
        repeat(100) {
            if (vm.countries.isNotEmpty()) return vm
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50)
        }
        return vm
    }

    @Composable
    private fun Frame(content: @Composable () -> Unit) = BungaeTheme {
        Box(Modifier.fillMaxSize().background(C.screen).padding(top = 28.dp)) { content() }
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { Frame(content) }
        compose.mainClock.advanceTimeBy(1200)
        captureScreenRoboImage("$out/$name.png")
    }

    @Test
    fun home() {
        val vm = viewModel()
        shot("01-home") {
            HomeScreen(VpnState.Disconnected, Traffic(), null, vm.selectionTitle(), vm.selectionFlag(), {}, {}, {})
        }
    }

    @Test
    fun connected() {
        val vm = viewModel()
        val server = vm.candidates().first()
        shot("02-connected") {
            HomeScreen(
                VpnState.Connected(server, SystemClock.elapsedRealtime() - 767_000),
                Traffic(48.2, 12.6), 34, vm.selectionTitle(), vm.selectionFlag(), {}, {}, {},
            )
        }
    }

    @Test
    fun servers() {
        val vm = viewModel()
        shot("03-servers") { ServersScreen(vm, {}, {}, {}) }
    }

    @Test
    fun settings() {
        val vm = viewModel()
        shot("04-settings") { SettingsScreen(vm, {}, {}, {}) }
    }

    @Test
    fun connecting() {
        val vm = viewModel()
        val server = vm.candidates().first()
        shot("05-connecting") {
            HomeScreen(VpnState.Connecting(server, 1, 5), Traffic(), null, vm.selectionTitle(), vm.selectionFlag(), {}, {}, {})
        }
    }

    @Test
    fun exitDialog() {
        val vm = viewModel()
        shot("06-exit") {
            HomeScreen(VpnState.Disconnected, Traffic(), null, vm.selectionTitle(), vm.selectionFlag(), {}, {}, {})
            AlertDialog(
                onDismissRequest = {}, containerColor = C.CardHi,
                title = { Text("앱을 종료하겠습니까?", color = C.Fg, fontWeight = FontWeight.Bold) },
                text = { Text("번개 VPN을 종료합니다.", color = C.Muted) },
                confirmButton = { TextButton({}) { Text("예", color = C.Cyan, fontSize = 16.sp) } },
                dismissButton = { TextButton({}) { Text("아니요", color = C.Muted, fontSize = 16.sp) } },
            )
        }
    }

    @Test
    fun parsesAndFiltersFastCountries() {
        val list = VpnGateRepository.parse(sampleText())
        val countries = VpnGateRepository.fastCountries(list, "auto")
        assert(list.isNotEmpty())
        assert(countries.isNotEmpty() && countries.size <= VpnGateRepository.MAX_COUNTRIES)
        assert(countries.all { it.bestSpeedMbps >= VpnGateRepository.MIN_COUNTRY_MBPS })
    }
}
