package ru.zifra42.app.core.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class DeviceTunnelSecurityTest {
    @Test
    fun `allows only port 443`() {
        assertTrue(DeviceTunnelGuard.isAllowedPort(443))
        for (port in listOf(0, -1, 22, 80, 8080, 5555, 65535)) {
            assertFalse("port $port must be rejected", DeviceTunnelGuard.isAllowedPort(port))
        }
    }

    @Test
    fun `allowlists college and api hosts and rejects spoofs or literals`() {
        val apiHost = "api.example.org"
        assertTrue(DeviceTunnelGuard.isAllowedHost("j.zifra42.ru", apiHost))
        assertTrue(DeviceTunnelGuard.isAllowedHost("eios.zifra42.ru", apiHost))
        assertTrue(DeviceTunnelGuard.isAllowedHost("sub.zifra42.ru.", apiHost))
        assertTrue(DeviceTunnelGuard.isAllowedHost("challenges.cloudflare.com", apiHost))
        assertTrue(DeviceTunnelGuard.isAllowedHost("cdn.cloudflare.com", apiHost))
        assertTrue(DeviceTunnelGuard.isAllowedHost("API.EXAMPLE.ORG", apiHost))

        for (host in listOf(
            "",
            "   ",
            "evil.com",
            "zifra42.ru.evil.com",
            "notzifra42.ru",
            "cloudflare.com.evil.com",
            "notcloudflare.com",
            "1.1.1.1",
            "localhost",
            "127.0.0.1",
            "192.168.1.1",
            "[::1]",
            "j.zifra42.ru:443",
            "j.zifra42.ru/path",
        )) {
            assertFalse("host '$host' must be rejected", DeviceTunnelGuard.isAllowedHost(host, apiHost))
        }
    }

    @Test
    fun `rejects loopback private link-local cgnat and ula addresses`() {
        for (ip in listOf(
            "0.0.0.0",
            "127.0.0.1",
            "10.0.0.1",
            "172.16.0.1",
            "192.168.1.1",
            "169.254.1.1",
            "100.64.0.1",
            "198.18.0.1",
            "240.0.0.1",
            "::1",
            "fc00::1",
            "fd12:3456::1",
            "fe80::1",
            "::ffff:127.0.0.1",
            "::ffff:192.168.1.1",
        )) {
            val addr = InetAddress.getByName(ip)
            assertFalse("address $ip must be rejected", DeviceTunnelGuard.isPublicRoutableAddress(addr))
        }

        assertTrue(DeviceTunnelGuard.isPublicRoutableAddress(InetAddress.getByName("93.184.216.34")))
    }
}
