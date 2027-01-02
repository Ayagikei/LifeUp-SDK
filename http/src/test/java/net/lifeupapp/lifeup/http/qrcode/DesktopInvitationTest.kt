package net.lifeupapp.lifeup.http.qrcode

import java.net.Inet4Address
import java.net.InetAddress
import org.junit.Assert.*
import org.junit.Test

class DesktopInvitationTest {
    private val sample = "lifeupcloud://pair?v=1&ip=192.168.4.22&port=50000&nonce=0123456789abcdef0123456789abcdef"

    @Test
    fun onlyExactPrivateInvitations() {
        val invite = requireNotNull(DesktopInvitation.parse(sample))
        assertEquals(50000, invite.port)
        assertEquals("192.168.4.22", invite.address.hostAddress)
        for (ip in listOf("localhost", "127.0.0.1", "10.0.256.1", "192.168.004.1", "0.0.0.0",
                "169.254.1.9", "8.8.8.8", "10.0.0.2@example.org")) {
            assertNull(DesktopInvitation.parse(sample.replace("192.168.4.22", ip)))
        }
        assertNull(DesktopInvitation.parse(sample.replace("50000", "99999")))
        assertNull(DesktopInvitation.parse(sample.replace("50000", "22")))
        assertNull(DesktopInvitation.parse(sample + "&ip=10.0.0.9"))
        assertNull(DesktopInvitation.parse(sample.dropLast(1)))
        assertNull(DesktopInvitation.parse(sample.replace("pair?", "pair.evil?")))
    }

    @Test
    fun approvalOnlyOnTheSameNetwork() {
        val invite = requireNotNull(DesktopInvitation.parse(sample))
        val local = InetAddress.getByName("192.168.4.19") as Inet4Address
        assertTrue(invite.acceptsLocal(local, 24))
        assertTrue(invite.acceptsLocal(local, 28))
        assertFalse(invite.acceptsLocal(local, 30))
        assertFalse(invite.acceptsLocal(invite.address, 24))
        assertFalse(invite.acceptsLocal(InetAddress.getByName("192.168.3.12"), 24))
    }

    @Test
    fun proofDependsOnTheChallengeAndPhoneEndpoint() {
        val invite = requireNotNull(DesktopInvitation.parse(sample))
        val local = InetAddress.getByName("192.168.4.19") as Inet4Address
        val challenge = ByteArray(16) { it.toByte() }
        val proof = invite.proof(challenge, local, 13276)
        assertEquals(32, proof.size)
        val other = InetAddress.getByName("192.168.4.20") as Inet4Address
        assertFalse(proof.contentEquals(invite.proof(challenge, other, 13276)))
        assertFalse(proof.contentEquals(invite.proof(challenge, local, 13277)))
        assertFalse(proof.contentEquals(invite.proof(ByteArray(16), local, 13276)))
    }
}
