package com.happyfamily1984.bungaevpn

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.happyfamily1984.bungaevpn.data.VpnGateRepository
import com.happyfamily1984.bungaevpn.vpn.VpnController
import de.blinkt.openvpn.core.ConfigParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.StringReader

/** 여러 서버를 묶은 설정을 엔진 파서가 제대로 읽는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MergedConfigTest {
    @Test
    fun mergedConfigParsesWithAllRemotes() {
        val text = javaClass.classLoader!!.getResource("vpngate-sample.csv")!!.readText()
        val servers = VpnGateRepository.parse(text).sortedByDescending { it.speedBps }.take(6)
        val merged = VpnController.buildMergedConfig(servers)
        val cp = ConfigParser()
        cp.parseConfig(StringReader(merged))
        val profile = cp.convertProfile()
        assertEquals(servers.size, profile.mConnections.size)
        servers.forEachIndexed { i, s ->
            assertEquals(s.ip, profile.mConnections[i].mServerName)
            assertEquals(s.port.toString(), profile.mConnections[i].mServerPort)
            assertEquals(s.proto == "udp", profile.mConnections[i].mUseUdp)
        }
        profile.mConnections.forEach { it.mConnectTimeout = 6 }
        profile.mUseCustomConfig = true
        profile.mCustomConfigOptions = "server-poll-timeout 8\nhand-window 20\n"
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val generated = profile.getConfigFile(ctx, false)
        File("build/engine-generated.conf").writeText(generated)
        assertTrue(generated.contains("<ca>") && generated.contains("<cert>") && generated.contains("<key>"))
    }
}
