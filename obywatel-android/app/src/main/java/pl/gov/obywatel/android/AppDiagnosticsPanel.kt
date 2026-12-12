// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun AppDiagnosticsPanel() {
    val log = AppDiagnostics.log
    val state by log.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    var component by remember { mutableStateOf<DiagnosticComponent?>(null) }
    var eventLevel by remember { mutableStateOf<DiagnosticLevel?>(null) }
    var outcome by remember { mutableStateOf<DiagnosticOutcome?>(null) }
    var stage by remember { mutableStateOf<DiagnosticStage?>(null) }
    var showSummary by remember { mutableStateOf(false) }
    val filtered = remember(state.events, component, eventLevel, outcome, stage) {
        filterDiagnosticEvents(state.events, component, eventLevel, outcome, stage)
    }
    Column(Modifier.fillMaxWidth().padding(16.dp).testTag("app-diagnostics-panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Rejestr diagnostyczny", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Rejestr lokalny bieżącej sesji. Maksymalnie 300 zdarzeń w rejestrze i osobno do ${state.notificationCapacity} DEBUG/ERROR w powiadomieniach; restart procesu usuwa bieżący bufor. Bez haseł, tokenów, adresów, nazw serwerów, treści wiadomości i rozmów AI. Wybierz poziom i wykonaj operację w wybranym module.",
            style = MaterialTheme.typography.bodySmall)
        DiagnosticLevel.entries.forEach { level ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = state.level == level, onClick = { log.setLevel(level) },
                    modifier = Modifier.testTag("diagnostics-level-" + level.name))
                Text(when (level) {
                    DiagnosticLevel.OFF -> "OFF — wyłącz rejestrowanie"
                    DiagnosticLevel.ERROR -> "ERROR — błędy"
                    DiagnosticLevel.DEBUG -> "DEBUG — tryb programisty: wyniki i czas operacji"
                    DiagnosticLevel.VERBOSE -> "VERBOSE — tryb programisty: także rozpoczęcie etapów"
                })
            }
        }
        Text("DEBUG i VERBOSE są zapamiętywane po ponownym uruchomieniu. W obu trybach powiadomienia aplikacji automatycznie pokazują komunikaty DEBUG i ERROR wszystkich modułów. OFF i ERROR nie włączają tej dodatkowej sekcji.", style = MaterialTheme.typography.bodySmall)
        DiagnosticFilterMenu("Pojemność powiadomień", state.notificationCapacity, developerNotificationCapacityChoices,
            { "$it zdarzeń" }, "diagnostics-notification-capacity") { value ->
            if (value != null) log.setNotificationCapacity(value)
        }
        Text("Zmniejszenie pojemności usuwa najstarsze komunikaty. Nie wpływa na zwykłą skrzynkę.", style = MaterialTheme.typography.bodySmall)
        Text("CHATGPT: uruchomienie aplikacji, przekazanie do Androida i lokalna walidacja odpowiedzi. Wynik OK nie potwierdza sesji ani zdalnego wykonania.", style = MaterialTheme.typography.bodySmall)
        DiagnosticSystemAlertSettings(state.level)
        DiagnosticNetworkStatusPanel()
        DiagnosticMemoryPanel()
        DiagnosticHistoryPanel(state.level)
        ServiceConnectivityDiagnosticsPanel()
        Text("HTTPS: DNS / TCP / TLS / żądanie / odpowiedź. Numer operation łączy zdarzenia jednego wywołania HTTPS lub początek i wynik obserwowanego etapu. OK transportu nie potwierdza logowania ani poprawności danych.", style = MaterialTheme.typography.bodySmall)
        Text("Filtry widoku", style = MaterialTheme.typography.titleSmall)
        Text("Filtry nie zmieniają poziomu rejestrowania.", style = MaterialTheme.typography.bodySmall)
        DiagnosticFilterMenu("Moduł", component, DiagnosticComponent.entries.toList(),
            { it.name }, "diagnostics-component-filter") { component = it }
        DiagnosticFilterMenu("Poziom zdarzenia", eventLevel,
            DiagnosticLevel.entries.filter { it != DiagnosticLevel.OFF },
            { it.name }, "diagnostics-event-level-filter") { eventLevel = it }
        DiagnosticFilterMenu("Wynik operacji", outcome, DiagnosticOutcome.entries.toList(),
            { when (it) {
                DiagnosticOutcome.START -> "Rozpoczęte"
                DiagnosticOutcome.OK -> "Udane"
                DiagnosticOutcome.ERROR -> "Błędy"
                DiagnosticOutcome.CANCELLED -> "Anulowane"
            } }, "diagnostics-outcome-filter") { outcome = it }
        DiagnosticFilterMenu("Etap operacji", stage,
            DiagnosticStage.entries.toList(), { it.name }, "diagnostics-stage-filter") { stage = it }
        Text("Zdarzenia: ${filtered.size} / ${state.events.size}")
        if (state.evictedEvents > 0) Text("Usunięte z powodu limitu: ${state.evictedEvents}.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = { showSummary = !showSummary },
            modifier = Modifier.fillMaxWidth().testTag("diagnostics-summary-toggle")) {
            Text(if (showSummary) "Ukryj podsumowanie modułów" else "Podsumowanie modułów")
        }
        if (showSummary) {
            val summaries = remember(filtered) { summarizeDiagnosticEvents(filtered) }
            Text("Statystyki widocznych zdarzeń, nie liczba żądań ani ocena sprawności. Poziom logowania, filtry i limit bufora wpływają na wynik. Czasy etapów mogą się nakładać.",
                style = MaterialTheme.typography.bodySmall)
            summaries.forEach { item ->
                Text("${item.component.name}: OK ${item.successes} · ERROR ${item.errors} · CANCELLED ${item.cancelled} · START ${item.starts}",
                    style = MaterialTheme.typography.bodySmall)
                if (item.measuredEvents > 0) Text(
                    "Pomiary: ${item.measuredEvents} · mediana ${item.medianMillis} ms · maksimum ${item.maxMillis} ms",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (summaries.isEmpty()) Text("Brak danych do podsumowania.", style = MaterialTheme.typography.bodySmall)
            val operationSummaries = remember(filtered) { summarizeDiagnosticOperations(filtered) }
            Text("Grupy operacji według modułu i identyfikatora", style = MaterialTheme.typography.titleSmall)
            Text("Grupy mogą zawierać jednocześnie OK, ERROR i CANCELLED. Sam START nie dowodzi trwania operacji. Filtry i limit bufora mogą ukryć część etapów.",
                style = MaterialTheme.typography.bodySmall)
            operationSummaries.forEach { item ->
                Text("${item.component.name}: grupy ${item.groups} · z OK ${item.groupsWithOk} · z ERROR ${item.groupsWithError} · z CANCELLED ${item.groupsWithCancellation}",
                    style = MaterialTheme.typography.bodySmall)
                Text("Tylko START: ${item.startOnlyGroups} · zdarzenia bez identyfikatora: ${item.uncorrelatedEvents}",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), enabled = state.events.isNotEmpty(), onClick = {
            clipboard.setText(AnnotatedString(log.report()))
        }) { Text("Kopiuj cały raport") }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), enabled = filtered.isNotEmpty(), onClick = {
            clipboard.setText(AnnotatedString(diagnosticReport(filtered)))
        }) { Text("Kopiuj widoczne zdarzenia (${filtered.size})") }
        TextButton(enabled = state.events.isNotEmpty() || state.notificationEvents.isNotEmpty(), onClick = { log.clear() }) { Text("Wyczyść cały rejestr") }
        Text("Czyszczenie usuwa bieżące powiadomienia diagnostyczne. Zapisana historia ma oddzielną kontrolę.", style = MaterialTheme.typography.bodySmall)
        if (state.events.isEmpty()) Text("Brak zdarzeń. Wykonaj operację lub test w wybranym module.")
        else if (filtered.isEmpty()) Text("Brak zdarzeń spełniających filtry.")
        else {
            Text("Podgląd najnowszych 40 pasujących zdarzeń; kopiowanie widocznych obejmuje wszystkie wyniki filtra.",
                style = MaterialTheme.typography.bodySmall)
            filtered.takeLast(40).asReversed().forEach { event ->
                Text(diagnosticLocalDisplayLine(event), style = MaterialTheme.typography.bodySmall,
                    color = if (event.level == DiagnosticLevel.ERROR) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
internal fun <T> DiagnosticFilterMenu(
    label: String,
    selection: T?,
    values: List<T>,
    display: (T) -> String,
    tag: String,
    onSelection: (T?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth().testTag(tag)) {
            Text(label + ": " + (selection?.let(display) ?: "Wszystkie"))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Wszystkie") }, onClick = {
                onSelection(null)
                open = false
            })
            values.forEach { value ->
                DropdownMenuItem(text = { Text(display(value)) }, onClick = {
                    onSelection(value)
                    open = false
                })
            }
        }
    }
}
