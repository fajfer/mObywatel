// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import pl.gov.obywatel.android.ai.speech.dictation.LocalDictationPanel
import pl.gov.obywatel.android.ai.tts.domain.TtsReadingPlanner
import pl.gov.obywatel.android.ai.tts.domain.READING_INPUT_LIMIT_UTF16
import pl.gov.obywatel.android.ai.tts.domain.limitReadingInput
import pl.gov.obywatel.android.ai.tts.domain.TtsReadingPlan
import pl.gov.obywatel.android.ai.tts.domain.TtsProsodyProfile

internal enum class AiToolEntry(val title: String, val description: String, val icon: Int) {
    TTS("Synteza mowy — TTS", "Przygotowanie tekstu, głosy i silnik mowy", R.drawable.lib_ic_music),
    READER("Lektor", "Normalizacja tekstu i plan czytania", R.drawable.lib_ic_document),
    ASR("Dyktowanie — ASR", "Lokalne rozpoznawanie mowy", R.drawable.lib_ic_support),
    CHATGPT("ChatGPT", "Rozmowa i ręczne przekazywanie poleceń", R.drawable.lib_ic_cloud),
    DOT("Julia (Dot)", "Przekazanie polecenia i odbiór odpowiedzi", R.drawable.lib_ic_account),
    AUTOPILOT("GitHub AutoPilot", "Przekazanie poleceń do wtyczki", R.drawable.lib_ic_sync);

    val route: String get() = "ai-tool:" + name
    companion object {
        fun fromRoute(route: String?): AiToolEntry? = entries.firstOrNull { it.route == route }
    }
}

@Composable
internal fun AiToolScreen(tool: AiToolEntry, onBack: () -> Unit, embedded: Boolean = false) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var status by remember(tool) { mutableStateOf("") }
    Column(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!embedded) TextButton(onClick = onBack) { Text("‹ Powrót do ustawień") }
        Text(tool.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(tool.description, style = MaterialTheme.typography.bodyMedium)
        when (tool) {
            AiToolEntry.TTS, AiToolEntry.READER -> {
                key(tool) { AiReadingPlanPreview { status = it } }
            }
            AiToolEntry.ASR -> LocalDictationPanel()
            AiToolEntry.CHATGPT, AiToolEntry.DOT, AiToolEntry.AUTOPILOT -> {
                Text("Nie ma aktywnego bezpośredniego kanału komunikacji. Możesz ręcznie przekazać polecenie i wkleić odpowiedź.",
                    style = MaterialTheme.typography.bodySmall)
                if (tool == AiToolEntry.CHATGPT) {
                    OutlinedButton(onClick = {
                        status = runCatching { launchChatGptApp(context) }.fold(
                            onSuccess = { if (it) "Android przyjął żądanie otwarcia aplikacji ChatGPT. Brak potwierdzenia sesji." else "Aplikacja ChatGPT niedostępna. Możesz osobno otworzyć wersję internetową." },
                            onFailure = { "Nie udało się uruchomić aplikacji ChatGPT." })
                    }) { Text("Otwórz aplikację ChatGPT") }
                    OutlinedButton(onClick = {
                        status = if (runCatching { observeHandoffStage(DiagnosticStage.WEB_LINK_DISPATCH) { uriHandler.openUri("https://chatgpt.com/") } }.isSuccess)
                            "Przekazano adres ChatGPT do Androida. Nie potwierdzono sesji." else "Nie udało się otworzyć adresu ChatGPT."
                    }) { Text("Otwórz ChatGPT w wersji internetowej") }
                }
                AssistantHandoffPanel(recipient = tool.title)
            }
        }
        AiToolOperationStatus(status)
    }
}

/** Exposes status changes without interrupting ongoing accessibility speech. */
@Composable
internal fun AiToolOperationStatus(status: String) {
    if (status.isNotBlank()) {
        Text(status, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall)
    }
}

private fun readingProfileLabel(profile: TtsProsodyProfile?): String = when (profile) {
    null -> "Automatyczny"
    TtsProsodyProfile.GENERAL -> "Ogólny"
    TtsProsodyProfile.EDUCATIONAL -> "Edukacyjny"
    TtsProsodyProfile.MEDICAL -> "Medyczny"
    TtsProsodyProfile.LEGAL -> "Prawniczy"
    TtsProsodyProfile.CONVERSATIONAL -> "Konwersacyjny"
}

private class ReadingPreviewRequest(val text: String, val profile: TtsProsodyProfile?)

@Composable
internal fun AiReadingPlanPreview(
    prepare: suspend (String, TtsProsodyProfile?) -> TtsReadingPlan = { text, selectedProfile ->
        withContext(Dispatchers.Default) { TtsReadingPlanner.plan(text, prosodyProfileOverride = selectedProfile) }
    },
    onStatus: (String) -> Unit
) {
    var source by remember { mutableStateOf("") }
    var inputTruncated by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<TtsProsodyProfile?>(null) }
    var plan by remember { mutableStateOf<TtsReadingPlan?>(null) }
    var expanded by remember { mutableStateOf(false) }

    var request by remember { mutableStateOf<ReadingPreviewRequest?>(null) }
    val currentPrepare by rememberUpdatedState(prepare)
    val currentOnStatus by rememberUpdatedState(onStatus)

    fun clearPreview() {
        request = null
        plan = null
        onStatus("")
    }

    LaunchedEffect(request) {
        val active = request ?: return@LaunchedEffect
        try {
            val result = currentPrepare(active.text, active.profile)
            ensureActive()
            if (request === active) {
                plan = result
                currentOnStatus("")
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (request === active) {
                plan = null
                currentOnStatus("Nie można przygotować tekstu.")
            }
        } finally {
            if (request === active) request = null
        }
    }

    Text("Przygotowanie tekstu działa lokalnie. Odczyt systemowym głosem Androida jest opcjonalny; własny silnik TTS nie jest jeszcze podłączony.",
        style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(source, {
        val bounded = limitReadingInput(it)
        source = bounded.text
        inputTruncated = bounded.truncated
        clearPreview()
    }, label = { Text("Tekst do przeczytania") },
        supportingText = {
            Text(if (inputTruncated)
                "Tekst skrócono do limitu: ${source.length} / ${READING_INPUT_LIMIT_UTF16} jednostek UTF-16. Wklej pozostałą część osobno."
            else "${source.length} / ${READING_INPUT_LIMIT_UTF16} jednostek UTF-16")
        },
        modifier = Modifier.fillMaxWidth(), minLines = 4)
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text("Profil: ${readingProfileLabel(profile)}") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf<TtsProsodyProfile?>(null) + TtsProsodyProfile.entries).forEach { option ->
                DropdownMenuItem(text = { Text(readingProfileLabel(option)) }, onClick = {
                    expanded = false
                    if (profile != option) {
                        profile = option
                        clearPreview()
                    }
                })
            }
        }
    }
    Button(enabled = source.isNotBlank() && request == null, onClick = {
        clearPreview()
        request = ReadingPreviewRequest(source, profile)
    }, modifier = Modifier.fillMaxWidth()) { Text("Przygotuj tekst do czytania") }
    if (request != null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        AiToolOperationStatus("Przygotowywanie tekstu…")
        TextButton(onClick = { clearPreview() }) { Text("Anuluj przygotowanie") }
    }
    plan?.let { result ->
        Text("Profil planu: ${readingProfileLabel(result.effectiveProsodyProfile)}")
        Text("Liczba odcinków: ${result.normalization.prosodyPlan.segments.size}")
        if (result.classification.requiresHumanConfirmation && !result.usedManualProfileOverride) {
            Text("Automatyczna klasyfikacja jest orientacyjna. Możesz wybrać profil ręcznie.")
        }
        if (result.normalization.text.isNotBlank()) {
            Text("Tekst po normalizacji", fontWeight = FontWeight.Bold)
            androidx.compose.foundation.text.selection.SelectionContainer { Text(result.normalization.text) }
            key(result) { SystemReadingPlayback(result.normalization.text) }
        }
    }
}
