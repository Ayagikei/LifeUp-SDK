package net.lifeupapp.lifeup.http.qrcode

import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal class DesktopInvitation private constructor(
    val address: Inet4Address,
    val port: Int,
    private val key: ByteArray,
) {
    companion object {
        private val pattern = Regex(
            """lifeupcloud://pair\?v=1&ip=([0-9.]{7,15})&port=([1-9][0-9]{3,4})&nonce=([0-9a-f]{32})"""
        )

        fun parse(text: String): DesktopInvitation? {
            val match = pattern.matchEntire(text) ?: return null
            val (host, portText, nonce) = match.destructured
            val parts = host.split('.')
            if (parts.size != 4) return null
            val ip = ByteArray(4)
            for ((i, part) in parts.withIndex()) {
                val octet = part.toIntOrNull() ?: return null
                if (octet !in 0..255 || octet.toString() != part) return null
                ip[i] = octet.toByte()
            }
            val target = InetAddress.getByAddress(ip) as Inet4Address
            val port = portText.toInt()
            if (!target.isSiteLocalAddress || port !in 1024..65535) return null
            val key = ByteArray(16) { index ->
                val start = 2 * index
                nonce.substring(start, start + 2).toInt(16).toByte()
            }
            return DesktopInvitation(target, port, key)
        }
    }

    internal fun acceptsLocal(local: InetAddress, prefix: Int): Boolean {
        if (local !is Inet4Address || !local.isSiteLocalAddress || local == address || prefix !in 1..31) return false
        val a = local.address
        val b = address.address
        return (0 until prefix).all { bit ->
            (a[bit / 8].toInt() xor b[bit / 8].toInt()) and (128 shr (bit % 8)) == 0
        }
    }

    fun localInterface(): Inet4Address? {
        val networks = NetworkInterface.getNetworkInterfaces() ?: return null
        for (network in networks) {
            if (!network.isUp || network.isLoopback || network.isPointToPoint) continue
            for (binding in network.interfaceAddresses) {
                val local = binding.address as? Inet4Address ?: continue
                if (acceptsLocal(local, binding.networkPrefixLength.toInt())) return local
            }
        }
        return null
    }

    // Only after user approval. Never forward a URI, an access token, or arbitrary QR data.
    fun send(cloudPort: Int): Boolean {
        if (cloudPort !in 1024..65535) return false
        val local = localInterface() ?: return false
        Socket().use { socket ->
            socket.soTimeout = 3000
            socket.bind(InetSocketAddress(local, 0))
            socket.connect(InetSocketAddress(address, port), 3500)
            val input = DataInputStream(socket.getInputStream())
            if (input.readInt() != 0x4c555031) return false // LUP1
            val challenge = ByteArray(16)
            input.readFully(challenge)
            val output = DataOutputStream(socket.getOutputStream())
            output.writeShort(cloudPort)
            output.write(proof(challenge, local, cloudPort))
            output.flush()
            return input.read() == 1
        }
    }

    internal fun proof(challenge: ByteArray, local: Inet4Address, cloudPort: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        mac.update(challenge)
        mac.update(local.address)
        mac.update((cloudPort shr 8).toByte())
        mac.update(cloudPort.toByte())
        return mac.doFinal()
    }
}
