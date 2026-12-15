package com.tobevpn.app.presentation.servers

import com.tobevpn.app.domain.model.Server
import com.tobevpn.app.domain.model.ServerProtocol
import com.tobevpn.app.domain.model.ServerSource
import com.tobevpn.app.presentation.components.serverDisplayName
import java.util.Locale

/**
 * The id a selection is saved under: the profile's own id. For the main tab
 * it is unique within the list (see [assignStandardServerIds]); for bypass it
 * is the hash of the whole config.
 */
fun stableServerId(server: Server): String = server.id

/**
 * The main tab's id as it was before profiles sharing an address were told
 * apart: `address:port:sni`, Hysteria2 with "hy2:" in front. Still the id of
 * every profile whose address no other profile shares, so selections saved
 * then keep working. (Selections were saved without the "hy2:" too.)
 */
internal fun legacyStandardServerId(server: Server): String =
    (if (server.protocol == ServerProtocol.HYSTERIA2) "hy2:" else "") +
        "${server.address}:${server.port}:${server.sni}"

private fun legacyIdMatches(server: Server, selectedId: String): Boolean =
    legacyStandardServerId(server) == selectedId ||
        "${server.address}:${server.port}:${server.sni}" == selectedId ||
        server.uuid == selectedId

/** A profile renamed since its id was saved: the same address, port, SNI and route. */
private fun samePlaceAs(server: Server, selectedId: String): Boolean =
    selectedId.startsWith("${legacyStandardServerId(server)}:${vlessRouteId(server)}:")

/**
 * Ids for the main tab's profiles, one per profile, unique in the list:
 * `address:port:sni:route:name` ("hy2:" in front for Hysteria2). `route` is
 * the VLESS route id — the UUID's 7th and 8th bytes, which the panel sets per
 * host so that one inbound can route its users differently (Xray's
 * `vlessRoute`; 0 for Hysteria2 and for a UUID without one). So profiles on
 * one host — «Нидерланды 33» and «Финляндия 2» at the same address, port
 * and SNI — are told apart by their route and name, never replace one
 * another in the cache, and a choice of one never lands on the other. The
 * id is read straight from the profile, the same on every refresh and in any
 * order; exact duplicates (all five the same) get a number.
 *
 * Selections saved before (`address:port:sni`) are still found: see
 * [resolveSelectedServer].
 */
fun assignStandardServerIds(servers: List<Server>): List<Server> {
    val used = HashMap<String, Int>()
    return servers.map { server ->
        val base = listOf(
            legacyStandardServerId(server),
            vlessRouteId(server).toString(),
            server.name.trim().replace(Regex("\\s+"), " "),
        ).joinToString(":")
        val n = used.merge(base, 1, Int::plus) ?: 1
        server.copy(id = if (n == 1) base else "$base~$n")
    }
}

/** The VLESS route id: the UUID's 7th–8th bytes as a big-endian number (Xray's `vlessRoute`). */
internal fun vlessRouteId(server: Server): Int {
    if (server.protocol != ServerProtocol.VLESS) return 0
    val groups = server.uuid.trim().split('-')
    if (groups.size != 5 || groups[2].length != 4) return 0
    return groups[2].toIntOrNull(16) ?: 0
}

fun serverSelectionKey(server: Server): String = when (server.source) {
    // Bypass display names are controlled by the public profile and are not
    // unique. The id is a privacy-safe hash of the complete VPN config and is
    // therefore the only stable key for choosing an exact profile.
    ServerSource.BASE_STATION_BYPASS -> server.id
    ServerSource.STANDARD -> serverDisplayName(server.name, server.country)
        .trim()
        .replace(Regex("\\s+"), " ")
        .lowercase(Locale.ROOT)
}

/**
 * Automatic selection is scoped to the tab from which it was enabled. The
 * source is encoded in the persisted selection key so existing installations
 * don't need another preference migration.
 */
fun automaticSelectionSource(selectedKey: String?): ServerSource =
    if (selectedKey?.startsWith("bs:") == true) {
        ServerSource.BASE_STATION_BYPASS
    } else {
        ServerSource.STANDARD
    }

fun isSelectedServer(
    server: Server,
    selectedId: String?,
    selectedKey: String?,
): Boolean {
    if (server.source == ServerSource.BASE_STATION_BYPASS) {
        // When an id exists it must win over every legacy name-based key.
        // Otherwise two profiles with the same visible name can both appear
        // selected and firstOrNull() can connect the wrong credentials.
        return if (selectedId != null) {
            server.id == selectedId
        } else {
            selectedKey != null && serverSelectionKey(server) == selectedKey
        }
    }
    // One profile on its own can't tell a shared address or name from its
    // own: where the list is at hand, ask [resolveSelectedServer] instead.
    val idMatches = selectedId != null && (server.id == selectedId || legacyIdMatches(server, selectedId))
    val keyMatches = selectedKey != null && serverSelectionKey(server) == selectedKey
    return if (selectedId != null && selectedKey != null) idMatches && keyMatches else idMatches || keyMatches
}

/**
 * The one profile a saved selection means, or null. The list, Home and the
 * connection all ask this, so the profile shown selected is the one connected.
 *
 * Main tab: the exact id first (ids are unique, see [assignStandardServerIds]);
 * then an id saved before profiles sharing an address were told apart
 * (`address:port:sni`), narrowed by the saved name when it fits several; then,
 * the address having changed, the saved name alone. A name or legacy id that
 * still fits several profiles is not guessed at: no selection (or, if allowed,
 * the automatic fallback), to be chosen again.
 */
fun resolveSelectedServer(
    servers: List<Server>,
    selectedId: String?,
    selectedKey: String?,
    allowFallback: Boolean = true,
): Server? {
    val availableServers = servers.filter { it.isAvailable }
    val fallbackServers = availableServers.filter {
        it.source == automaticSelectionSource(selectedKey)
    }
    if (selectedId == null && selectedKey == null) {
        return fallbackServers.firstOrNull().takeIf { allowFallback }
    }
    return exactSelection(availableServers, selectedId, selectedKey)
        ?: fallbackServers.firstOrNull().takeIf { allowFallback }
}

private fun exactSelection(servers: List<Server>, selectedId: String?, selectedKey: String?): Server? {
    if (selectedId != null) {
        servers.firstOrNull { it.id == selectedId }?.let { return it }
    }
    // Bypass: only its exact id (or, with none saved, its key).
    val bypass = servers.filter { it.source == ServerSource.BASE_STATION_BYPASS }
    if (automaticSelectionSource(selectedKey) == ServerSource.BASE_STATION_BYPASS || selectedId?.startsWith("bs:") == true) {
        return bypass.firstOrNull { isSelectedServer(it, selectedId, selectedKey) }
    }
    val standard = servers.filter { it.source == ServerSource.STANDARD }
    val byKey = { list: List<Server> -> list.filter { selectedKey != null && serverSelectionKey(it) == selectedKey } }
    if (selectedId != null) {
        val legacy = standard.filter { legacyIdMatches(it, selectedId) }
        when {
            legacy.size == 1 -> return legacy.single()
            legacy.size > 1 -> return byKey(legacy).singleOrNull()
        }
    }
    // Its name, if only one profile has it (the profile moved)...
    byKey(standard).singleOrNull()?.let { return it }
    // ...else the same place under a new name, if only one is there.
    if (selectedId != null) {
        return standard.filter { samePlaceAs(it, selectedId) }.singleOrNull()
    }
    return null
}

/**
 * Keep the profile order until the user explicitly verifies the list. Once a
 * measurement exists, end-to-end confirmed entries are ordered by real Xray
 * delay and unconfirmed profiles are grouped at the bottom. Sorting is stable
 * for equal values.
 */
fun sortBaseStationBypassServersForDisplay(
    servers: List<Server>,
    pingsMeasured: Boolean,
): List<Server> = sortVerifiedServersForDisplay(servers, pingsMeasured)

/**
 * After an explicit end-to-end Xray check, put confirmed profiles first by
 * real delay and group failed profiles at the bottom. Before the check the
 * panel's order stays, but servers already known to be unavailable (their
 * quick ping failed, or the panel turned them off) go to the bottom at once,
 * as after the check: the list reads better with the dead ones out of the way.
 */
fun sortVerifiedServersForDisplay(
    servers: List<Server>,
    pingsMeasured: Boolean,
): List<Server> {
    if (!pingsMeasured) {
        val (down, up) = servers.partition { !it.isAvailable || it.ping < 0L }
        return up + down
    }
    return servers.withIndex()
        .sortedWith(
            compareBy<IndexedValue<Server>> { indexed ->
                when {
                    !indexed.value.isAvailable || indexed.value.ping < 0L -> 2
                    indexed.value.ping == 0L -> 1
                    else -> 0
                }
            }.thenBy { indexed ->
                indexed.value.ping.takeIf { it > 0L } ?: Long.MAX_VALUE
            }.thenBy { indexed -> indexed.index },
        )
        .map(IndexedValue<Server>::value)
}

/**
 * Compose requires every simultaneously visible LazyColumn item to have a
 * unique key. Bypass profiles can legitimately contain several credentials
 * for the same host/name whose transport-only fields differ, so their opaque
 * configuration hash is the only safe UI key.
 */
internal fun serverListItemKey(server: Server): String = when (server.source) {
    ServerSource.BASE_STATION_BYPASS -> server.id
    ServerSource.STANDARD -> listOf(
        serverSelectionKey(server),
        server.address,
        server.port.toString(),
        server.uuid,
        server.sni,
        server.publicKey,
        server.shortId,
        server.protocol.name,
    ).joinToString("|")
}
