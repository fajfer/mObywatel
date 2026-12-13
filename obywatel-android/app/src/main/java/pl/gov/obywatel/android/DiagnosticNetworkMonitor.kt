// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal enum class DiagnosticNetworkAvailability(val label: String) {
    UNKNOWN("Stan nieustalony"),
    NO_DEFAULT("Brak domyślnej sieci"),
    UNVALIDATED("Sieć bez potwierdzenia Androida"),
    VALIDATED("Sieć zweryfikowana przez Androida")
}

internal enum class DiagnosticNetworkTransport(val label: String) {
    WIFI("Wi-Fi"), CELLULAR("Komórkowa"), ETHERNET("Ethernet"),
    VPN("VPN"), BLUETOOTH("Bluetooth"), OTHER("Inna")
}

/** Typed local observations only: no addresses, SSID, BSSID, network handles or identifiers. */
internal data class DiagnosticNetworkSnapshot(
    val availability: DiagnosticNetworkAvailability,
    val transports: Set<DiagnosticNetworkTransport> = emptySet()
) {
    fun reportFields(): String =
        "network=${availability.name} transport=" +
            transports.map { it.name }.sorted().joinToString(",").ifEmpty { "NONE" }
}

internal fun diagnosticNetworkStage(previous: DiagnosticNetworkSnapshot?, current: DiagnosticNetworkSnapshot): DiagnosticStage =
    if (previous != null && previous.transports != current.transports)
        DiagnosticStage.NETWORK_TRANSPORT_CHANGE else DiagnosticStage.NETWORK_OBSERVATION

private fun readDefaultNetwork(manager: ConnectivityManager): DiagnosticNetworkSnapshot {
    val network = manager.activeNetwork
        ?: return DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.NO_DEFAULT)
    val caps = manager.getNetworkCapabilities(network)
        ?: return DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.UNKNOWN)
    val transports = buildSet {
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add(DiagnosticNetworkTransport.WIFI)
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add(DiagnosticNetworkTransport.CELLULAR)
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add(DiagnosticNetworkTransport.ETHERNET)
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add(DiagnosticNetworkTransport.VPN)
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) add(DiagnosticNetworkTransport.BLUETOOTH)
        if (isEmpty()) add(DiagnosticNetworkTransport.OTHER)
    }
    val availability = if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        DiagnosticNetworkAvailability.VALIDATED else DiagnosticNetworkAvailability.UNVALIDATED
    return DiagnosticNetworkSnapshot(availability, transports)
}

/** Observe the OS default-network snapshot, never request a network or perform a probe. */
private fun observeDefaultNetwork(context: Context): Flow<DiagnosticNetworkSnapshot> {
    val manager = context.getSystemService(ConnectivityManager::class.java)
        ?: return flowOf(DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.UNKNOWN))
    return callbackFlow<Unit> {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(Unit) }
            override fun onLost(network: Network) { trySend(Unit) }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(Unit)
            }
        }
        try {
            manager.registerDefaultNetworkCallback(callback)
        } catch (_: RuntimeException) {
            close()
            return@callbackFlow
        }
        trySend(Unit)
        awaitClose { runCatching { manager.unregisterNetworkCallback(callback) } }
    }.buffer(Channel.CONFLATED)
        .map { runCatching { readDefaultNetwork(manager) }
            .getOrElse { DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.UNKNOWN) } }
        .onEmpty { emit(DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.UNKNOWN)) }
        .distinctUntilChanged()
}

internal object DiagnosticNetworkMonitor {
    private val current = MutableStateFlow<DiagnosticNetworkSnapshot?>(null)
    val state = current.asStateFlow()

    fun start(context: Context, scope: CoroutineScope, log: DiagnosticBuffer) {
        val app = context.applicationContext
        scope.launch {
            log.state.map { developerDiagnosticsEnabled(it.level) }
                .distinctUntilChanged().collectLatest { enabled ->
                    if (!enabled) {
                        current.value = null
                        return@collectLatest
                    }
                    var previous: DiagnosticNetworkSnapshot? = null
                    observeDefaultNetwork(app).collect { observation ->
                        current.value = observation
                        // A missing network is an observation, not proof of an application failure.
                        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.APP,
                            DiagnosticProtocol.LOCAL, diagnosticNetworkStage(previous, observation),
                            DiagnosticOutcome.OK, network = observation)
                        previous = observation
                    }
                }
        }
    }
}
