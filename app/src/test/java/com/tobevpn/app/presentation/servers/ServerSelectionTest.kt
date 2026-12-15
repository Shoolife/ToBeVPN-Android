package com.tobevpn.app.presentation.servers

import com.tobevpn.app.domain.model.Server
import com.tobevpn.app.domain.model.ServerProtocol
import com.tobevpn.app.domain.model.ServerSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerSelectionTest {

    @Test
    fun `bypass and standard servers with the same name cannot share a selection key`() {
        val standard = server(id = "standard", source = ServerSource.STANDARD)
        val bypass = server(id = "bs:opaque", source = ServerSource.BASE_STATION_BYPASS)

        assertNotEquals(serverSelectionKey(standard), serverSelectionKey(bypass))
    }

    @Test
    fun `manual bypass selection never falls back to a standard server`() {
        val standard = server(id = "standard", source = ServerSource.STANDARD)

        val resolved = resolveSelectedServer(
            servers = listOf(standard),
            selectedId = "bs:missing",
            selectedKey = "bs:server",
            allowFallback = false,
        )

        assertNull(resolved)
    }

    @Test
    fun `bypass stable id is its opaque profile id`() {
        val bypass = server(id = "bs:opaque", source = ServerSource.BASE_STATION_BYPASS)

        assertEquals("bs:opaque", stableServerId(bypass))
    }

    @Test
    fun `duplicate bypass names resolve only the exact persisted profile id`() {
        val first = server(
            id = "bs:first-config-hash",
            source = ServerSource.BASE_STATION_BYPASS,
        )
        val second = first.copy(
            id = "bs:second-config-hash",
            uuid = "uuid-second",
        )

        assertEquals(second.id, serverSelectionKey(second))
        assertFalse(
            isSelectedServer(
                server = first,
                selectedId = second.id,
                selectedKey = serverSelectionKey(second),
            ),
        )
        assertTrue(
            isSelectedServer(
                server = second,
                selectedId = second.id,
                selectedKey = serverSelectionKey(second),
            ),
        )
        assertEquals(
            second,
            resolveSelectedServer(
                servers = listOf(first, second),
                selectedId = second.id,
                selectedKey = serverSelectionKey(second),
                allowFallback = false,
            ),
        )
        assertEquals(
            ServerSource.BASE_STATION_BYPASS,
            automaticSelectionSource(serverSelectionKey(second)),
        )
    }

    @Test
    fun `bypass list keys stay unique for otherwise identical visible servers`() {
        val first = server(
            id = "bs:first-config-hash",
            source = ServerSource.BASE_STATION_BYPASS,
        ).copy(network = "tcp")
        val second = first.copy(
            id = "bs:second-config-hash",
            network = "xhttp",
        )

        assertNotEquals(serverListItemKey(first), serverListItemKey(second))
    }

    @Test
    fun `hysteria2 and vless on the same host and port get distinct list keys`() {
        val vless = server(id = "standard", source = ServerSource.STANDARD)
        val hysteria = vless.copy(protocol = ServerProtocol.HYSTERIA2)

        assertNotEquals(serverListItemKey(vless), serverListItemKey(hysteria))
    }

    @Test
    fun `automatic bypass fallback cannot cross into standard tab`() {
        val standard = server(id = "standard", source = ServerSource.STANDARD)
        val bypass = server(id = "bypass", source = ServerSource.BASE_STATION_BYPASS)

        val resolved = resolveSelectedServer(
            servers = listOf(standard, bypass),
            selectedId = "missing",
            selectedKey = "bs:missing",
            allowFallback = true,
        )

        assertEquals(bypass, resolved)
    }

    @Test
    fun `measured bypass servers put reachable lowest ping first and failures last`() {
        val unavailable = server("unavailable", ServerSource.BASE_STATION_BYPASS).copy(ping = -1)
        val slow = server("slow", ServerSource.BASE_STATION_BYPASS).copy(ping = 81)
        val fast = server("fast", ServerSource.BASE_STATION_BYPASS).copy(ping = 24)

        val sorted = sortBaseStationBypassServersForDisplay(
            servers = listOf(unavailable, slow, fast),
            pingsMeasured = true,
        )

        assertEquals(listOf("fast", "slow", "unavailable"), sorted.map(Server::id))
    }

    @Test
    fun `before the check the profile order stays but unavailable servers sink at once`() {
        val down = server("down", ServerSource.BASE_STATION_BYPASS).copy(ping = -1)
        val slow = server("slow", ServerSource.BASE_STATION_BYPASS).copy(ping = 90)
        val unknown = server("unknown", ServerSource.BASE_STATION_BYPASS).copy(ping = 0)
        val fast = server("fast", ServerSource.BASE_STATION_BYPASS).copy(ping = 20)

        val sorted = sortBaseStationBypassServersForDisplay(
            servers = listOf(down, slow, unknown, fast),
            pingsMeasured = false,
        )

        assertEquals(listOf("slow", "unknown", "fast", "down"), sorted.map(Server::id))
    }

    @Test
    fun `measured standard servers put verified profiles first and failures last`() {
        val failed = server("failed", ServerSource.STANDARD).copy(ping = -1)
        val slow = server("slow", ServerSource.STANDARD).copy(ping = 96)
        val fast = server("fast", ServerSource.STANDARD).copy(ping = 31)

        val sorted = sortVerifiedServersForDisplay(
            servers = listOf(failed, slow, fast),
            pingsMeasured = true,
        )

        assertEquals(listOf("fast", "slow", "failed"), sorted.map(Server::id))
    }

    // Two main-tab profiles on one host: «Нидерланды 33» and «Финляндия 2»
    // with the same address, port and SNI (and the same account uuid).
    private fun sharedPair(): Pair<Server, Server> {
        val base = Server(
            id = "uuid",
            name = "Нидерланды 33",
            address = "edge.example",
            port = 443,
            uuid = "uuid",
            sni = "cdn.example",
            source = ServerSource.STANDARD,
        )
        val (nl, fi) = assignStandardServerIds(listOf(base, base.copy(name = "Финляндия 2")))
        return nl to fi
    }

    @Test
    fun `ids are address, port, sni, vless route and name`() {
        val (nl, fi) = sharedPair()
        val routed = nl.copy(uuid = "0b5c0e3a-1d2f-000e-9a1b-2c3d4e5f6a7b", name = "Нидерланды 33")
        val hy2 = nl.copy(protocol = ServerProtocol.HYSTERIA2, name = "Нидерланды 33")
        val ids = assignStandardServerIds(listOf(nl, fi, routed, hy2)).map(Server::id)

        assertEquals("edge.example:443:cdn.example:0:Нидерланды 33", ids[0])
        assertEquals("edge.example:443:cdn.example:0:Финляндия 2", ids[1])
        assertEquals("edge.example:443:cdn.example:14:Нидерланды 33", ids[2])
        assertEquals("hy2:edge.example:443:cdn.example:0:Нидерланды 33", ids[3])
        assertEquals(4, ids.toSet().size)
        // The same in any order.
        assertEquals(ids[1], assignStandardServerIds(listOf(hy2, fi, nl)).first { it.name == fi.name }.id)
    }

    @Test
    fun `a renamed profile keeps its selection when its address is its own`() {
        val lone = assignStandardServerIds(listOf(Server(id = "x", name = "Германия 1", address = "de.example", port = 443, uuid = "uuid", sni = "de.example"))).single()
        val renamed = assignStandardServerIds(listOf(lone.copy(name = "Германия 1 (новый)"))).single()
        assertEquals(renamed, resolveSelectedServer(listOf(renamed), lone.id, serverSelectionKey(lone), allowFallback = false))
        // Two at that address now: the old name fits neither, so not guessed.
        val (nl, fi) = sharedPair()
        assertNull(resolveSelectedServer(listOf(nl, fi), "edge.example:443:cdn.example:0:Швеция 1", "швеция 1", allowFallback = false))
    }

    @Test
    fun `exact duplicates still get distinct ids`() {
        val (nl, _) = sharedPair()
        val ids = assignStandardServerIds(listOf(nl, nl, nl)).map(Server::id)
        assertEquals(3, ids.toSet().size)
    }

    @Test
    fun `choosing either shared profile resolves to it in any list order`() {
        val (nl, fi) = sharedPair()
        for (list in listOf(listOf(nl, fi), listOf(fi, nl))) {
            for (chosen in listOf(nl, fi)) {
                val resolved = resolveSelectedServer(
                    servers = list,
                    selectedId = stableServerId(chosen),
                    selectedKey = serverSelectionKey(chosen),
                    allowFallback = false,
                )
                assertEquals(chosen, resolved)
            }
        }
    }

    @Test
    fun `an old address id is narrowed by the saved name`() {
        val (nl, fi) = sharedPair()
        val oldId = "edge.example:443:cdn.example"
        for (list in listOf(listOf(nl, fi), listOf(fi, nl))) {
            assertEquals(fi, resolveSelectedServer(list, oldId, serverSelectionKey(fi), allowFallback = false))
            assertEquals(nl, resolveSelectedServer(list, oldId, serverSelectionKey(nl), allowFallback = false))
        }
        // An old id with a name fitting neither: not guessed.
        assertNull(resolveSelectedServer(listOf(nl, fi), oldId, "швеция 1", allowFallback = false))
    }

    @Test
    fun `a moved profile is found by its name only when the name is unique`() {
        val (nl, fi) = sharedPair()
        val moved = fi.copy(address = "new.example")
        val list = assignStandardServerIds(listOf(nl, moved))
        assertEquals("Финляндия 2", resolveSelectedServer(list, fi.id, serverSelectionKey(fi), allowFallback = false)?.name)

        val twins = assignStandardServerIds(listOf(fi.copy(address = "a.example"), fi.copy(address = "b.example")))
        assertNull(resolveSelectedServer(twins, fi.id, serverSelectionKey(fi), allowFallback = false))
    }

    private fun server(id: String, source: ServerSource) = Server(
        id = id,
        name = "Server",
        address = "node.example",
        port = 443,
        uuid = "uuid-$id",
        source = source,
    )
}
