package net.lifeupapp.lifeup.http.service

import net.lifeupapp.lifeup.http.utils.Settings
import net.lifeupapp.lifeup.http.utils.ipv4Hint
import net.lifeupapp.lifeup.http.utils.localAddressList
import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Test

class KtorServicePortSelectionTest {

    @Test
    fun resolveStartPort_usesRetryOverrideBeforeDefaultPort() {
        assertEquals(
            13277,
            resolveStartPort(customPort = 0, retryPortOverride = 13277)
        )
    }

    @Test
    fun resolveStartPort_usesCustomPortWhenNoRetryOverride() {
        assertEquals(
            24567,
            resolveStartPort(customPort = 24567, retryPortOverride = null)
        )
    }

    @Test
    fun nextAutoRetryPort_wrapsToMinPortAfterMaxPort() {
        assertEquals(
            Settings.MIN_PORT,
            nextAutoRetryPort(Settings.MAX_PORT)
        )
    }

    @Test
    fun preferIPv4ForTheServerPageAndNeverAdvertiseAnIPv6AddressAsIPv4() {
        val v6 = InetAddress.getByName("fec0::31")
        val v4 = InetAddress.getByName("192.168.5.2")
        val loopback = InetAddress.getByName("127.0.0.1")
        val addresses = localAddressList(sequenceOf(v6, loopback, v4, v4))
        assertEquals(listOf(v4.hostAddress, v6.hostAddress), addresses)
        assertEquals(v4.hostAddress, ipv4Hint(addresses))
        assertEquals(null, ipv4Hint(listOf(v6.hostAddress!!)))
    }

    @Test
    fun ipv6AddressAndPortAreSeparateInTheCloudPage() {
        assertEquals("http://[fd00::31]:13276", buildServerBaseUrl("fd00::31", 13276))
    }

    @Test
    fun buildServerBaseUrl_formatsHostAndPort() {
        assertEquals(
            "http://10.0.2.15:13276",
            buildServerBaseUrl(host = "10.0.2.15", port = 13276)
        )
    }
}
