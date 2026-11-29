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
        val built = VpnController.buildProfile(servers, emptySet())
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val generated = built.getConfigFile(ctx, false)
        File("build/engine-generated.conf").writeText(generated)
        assertTrue(generated.contains("<ca>") && generated.contains("<cert>") && generated.contains("<key>"))
        assertTrue(generated.contains("auth-user-pass\n"))
        assertTrue(!generated.contains("auth-retry"))
        assertTrue(generated.contains("pull-filter ignore \"ping-restart\"") && generated.contains("ping-restart 60"))
        val certOnly = VpnController.buildProfile(servers, emptySet(), withCredentials = false).getConfigFile(ctx, false)
        assertTrue(!certOnly.contains("auth-user-pass"))
        assertEquals("vpn", built.getPasswordAuth())
    }
}
