// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

/** An explicitly initiated, unauthenticated HEAD check of the user's chosen HTTPS service.
 * No discovery, redirects, automatic retries, cookies, credentials, or content access. */
internal fun serviceCheckUrl(input: String): HttpUrl {
    require(input.length in 1..2048)
    val raw = URI(input.trim())
    require(raw.scheme.equals("https", true) && raw.rawUserInfo == null &&
        raw.rawQuery == null && raw.rawFragment == null && !raw.host.isNullOrBlank())
    val url = requireNotNull(input.trim().toHttpUrlOrNull())
    require(url.isHttps && url.username.isEmpty() && url.password.isEmpty() &&
        url.query == null && url.fragment == null)
    return url
}

internal fun serviceCheckMessage(code: Int): String = when (code) {
    in 200..299 -> "HTTP $code — serwer odpowiedział. Nie sprawdzono logowania."
    in 300..399 -> "HTTP $code — przekierowanie; nie śledzono. Nie sprawdzono logowania."
    401 -> "HTTP 401 — serwer wymaga uwierzytelniania."
    403 -> "HTTP 403 — serwer odmówił dostępu."
    405 -> "HTTP 405 — serwer nie obsługuje HEAD; nie wykonano dalszych żądań."
    429 -> "HTTP 429 — ograniczenie liczby żądań; nie ponowiono."
    else -> "HTTP $code — serwer odpowiedział błędem."
}

internal fun testServiceConnectivity(component: DiagnosticComponent, input: String): Int {
    require(component in setOf(DiagnosticComponent.MOODLE, DiagnosticComponent.JOOMLA, DiagnosticComponent.NEXTCLOUD, DiagnosticComponent.CARDDAV))
    return observeCommunication(component, DiagnosticProtocol.HTTPS, DiagnosticStage.SERVICE_CHECK) {
        val url = serviceCheckUrl(input)
        val client = OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .connectTimeout(8, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .eventListenerFactory(IntegrationNetworkEvents.factory(component))
            .addInterceptor(IntegrationDiagnosticInterceptor(component))
            .build()
        client.newCall(Request.Builder().url(url).head().build()).execute().use { it.code }
    }
}

@Composable
internal fun ServiceConnectivityDiagnosticsPanel() {
    var moodle by remember { mutableStateOf("") }
    var joomla by remember { mutableStateOf("") }
    var nextcloud by remember { mutableStateOf("") }
    var carddav by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun check(component: DiagnosticComponent, address: String) {
        if (busy) return
        busy = true
        status = "Sprawdzanie połączenia…"
        scope.launch {
            try {
                val code = withContext(Dispatchers.IO) { testServiceConnectivity(component, address) }
                status = component.name + ": " + serviceCheckMessage(code)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                status = component.name + ": " + diagnosticError(failure).name + ". Sprawdź rejestr."
            } finally { busy = false }
        }
    }
    CollapsibleGraphicSettingsSection("Usługi — niezależny test HTTPS") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Podaj adres własnej lub uprawnionej do testowania usługi HTTPS. Test HEAD nie loguje się, nie pobiera treści i nie podąża za przekierowaniami. Adres nie jest zapisywany w rejestrze.")
            OutlinedTextField(moodle, { moodle = it.take(2048) }, label = { Text("Adres Moodle HTTPS") },
                enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("diagnostics-moodle-url"))
            OutlinedButton(onClick = { check(DiagnosticComponent.MOODLE, moodle) },
                enabled = !busy && moodle.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Sprawdź Moodle") }
            OutlinedTextField(joomla, { joomla = it.take(2048) }, label = { Text("Adres Joomla HTTPS") },
                enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("diagnostics-joomla-url"))
            OutlinedButton(onClick = { check(DiagnosticComponent.JOOMLA, joomla) },
                enabled = !busy && joomla.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Sprawdź Joomla") }
            OutlinedTextField(nextcloud, { nextcloud = it.take(2048) }, label = { Text("Adres Nextcloud HTTPS") },
                enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("diagnostics-nextcloud-url"))
            OutlinedButton(onClick = { check(DiagnosticComponent.NEXTCLOUD, nextcloud) },
                enabled = !busy && nextcloud.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Sprawdź Nextcloud bez logowania") }
            OutlinedTextField(carddav, { carddav = it.take(2048) }, label = { Text("Adres CardDAV HTTPS") },
                enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("diagnostics-carddav-url"))
            OutlinedButton(onClick = { check(DiagnosticComponent.CARDDAV, carddav) },
                enabled = !busy && carddav.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Sprawdź CardDAV bez logowania") }
            Text("DEBUG: osobno DNS, połączenie, TLS, nagłówki i odbiór odpowiedzi. Przy ponownym użyciu połączenia niektóre etapy nie wystąpią. HTTP 401/403 nie oznacza awarii sieci.")
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
