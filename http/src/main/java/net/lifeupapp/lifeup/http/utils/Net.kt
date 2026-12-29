package net.lifeupapp.lifeup.http.utils

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketException

fun getIpAddressInLocalNetwork(): String? = getIpAddressListInLocalNetwork().firstOrNull()

fun getIpAddressListInLocalNetwork(): List<String> = try {
    val interfaces = NetworkInterface.getNetworkInterfaces()?.asSequence() ?: emptySequence()
    localAddressList(interfaces.flatMap { it.inetAddresses.asSequence() })
} catch (_: SocketException) {
    // An interface can disappear between a network change and the next address refresh.
    emptyList()
}

internal fun localAddressList(addresses: Sequence<InetAddress>): List<String> =
    addresses.filter { it.isSiteLocalAddress && !it.isLoopbackAddress }
        .sortedBy { it !is Inet4Address }
        .mapNotNull { it.hostAddress }
        .distinct()
        .toList()

internal fun ipv4Hint(addresses: List<String>): String? = addresses.firstOrNull { ':' !in it }

internal fun hostAndPort(host: String, port: Int): String =
    if (':' in host && !host.startsWith('[')) "[$host]:$port" else "$host:$port"
