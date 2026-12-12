// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class AppHelpTopic(val title: String, val paragraphs: List<String>)

internal val appHelpTopics = listOf(
    AppHelpTopic("Pierwsze kroki", listOf(
        "Ekran główny pokazuje dokumenty wybrane do wyświetlania. Wyszukiwarka pozwala znaleźć dokument lub usługę po nazwie.",
        "Otwórz Więcej → Ustawienia i znajdź kafelek Edytuj dane dokumentów. Wybierz kategorię i formularz, uzupełnij dane zgodnie ze źródłem i zapisz zmiany."
    )),
    AppHelpTopic("Dokumenty i widoczność", listOf(
        "Przycisk Dodaj dokument otwiera ustawienia widoczności. Wybierz Dokument, Inny dokument lub Ukryj. Ukrycie nie usuwa danych. Podgląd służy do odczytu; dane zmienisz w edytorze.",
        "Przytrzymaj kafelek i przeciągnij go, aby zmienić kolejność lub utworzyć stos. Przytrzymaj odsłonięty fragment dokumentu w stosie i przeciągnij, aby rozdzielić stos. Krótkie dotknięcie dokumentu otwiera jego podgląd.",
        "Dołącz oryginalny dokument i zapisz jego źródło, jeżeli formularz to umożliwia. W obsługiwanych edytorach wybierz Brak, Awers lub Rewers przy danym polu, aby ustalić jego widoczność."
    )),
    AppHelpTopic("Wygląd i dostępność", listOf(
        "W Ustawieniach aplikacji zmień motyw, wielkość kafelków lub wyłącz ruch kafelków, jeżeli utrudnia obsługę.",
        "Wspólny wygląd legitymacji pozwala dostosować podglądy; zmiana grafiki nie zmienia statusu prawnego dokumentu."
    )),
    AppHelpTopic("Edycja danych i OCR", listOf(
        "W formularzu obsługującym OCR możesz rozpoznać tekst ze zdjęcia, aparatu, filmu, PDF lub pliku tekstowego. Odczyt PDF obejmuje maksymalnie 10 pierwszych stron.",
        "OCR proponuje uzupełnienie pustych pól. Sprawdź odczytane wartości przed zapisaniem. Rozpoznanie tekstu nie potwierdza autentyczności dokumentu."
    )),
    AppHelpTopic("Asystent AI i modele lokalne", listOf(
        "Ikona robota na pulpicie otwiera rozmowę z asystentem. Historia rozmów i projekty są dostępne w ustawieniach AI.",
        "Tryby pracy i wybór preferowanego modelu nie gwarantują działania LLM. Instalacja wymaga zweryfikowanego katalogu, zgodnego urządzenia i gotowego silnika. Jeżeli silnik jest niedostępny, działa ograniczona pomoc lokalna.",
        "Bez aktywnego transportu AutoPilot nie otrzymuje automatycznie wiadomości. Historia jest szyfrowana i przechowywana lokalnie."
    )),
    AppHelpTopic("Bezpieczeństwo i dostęp", listOf(
        "W Więcej → Ustawienia znajdź konfigurację hasła i PIN-u aplikacji. Zmiana aktywnej blokady wymaga dotychczasowego sekretu.",
        "Lokalna blokada chroni dostęp do aplikacji; nie jest uwierzytelnieniem w systemie państwowym. Zachowaj kopię danych i nie udostępniaj sekretów."
    )),
    AppHelpTopic("Kody QR, vCard i OWD", listOf(
        "W zakładce QR otwórz wizytówkę kontaktową lub generator vCard. Sprawdź zapisane dane kontaktowe. Każda osoba skanująca kod wizytówki może odczytać zawarte w nim dane.",
        "Generator adresu internetowego tworzy kod URL. Otwieraj wyłącznie adresy, którym ufasz.",
        "Kafelek Utwórz kod QR sesji OWD tworzy ofertę ważną 180 sekund bez wyboru pól i bez danych osobowych w kodzie. Skaner rozpoznaje ofertę. Właściwa wymiana rekordów nie jest jeszcze dostępna w tym ekranie."
    )),
    AppHelpTopic("Pliki, certyfikaty i kopie danych", listOf(
        "W Więcej → Ustawienia znajdziesz certyfikaty, projektant dokumentów i pliki. Dostępność podpisów i weryfikacji zależy od rodzaju dokumentu.",
        "Eksportuj dane do szyfrowanego archiwum .owdb i zachowaj hasło w bezpiecznym miejscu. Nie przekazuj archiwum osobom nieupoważnionym. Import uruchamiaj z zaufanego pliku."
    )),
    AppHelpTopic("Archiwum materiałów i sieć Tor", listOf(
        "W Więcej → Ustawienia znajdź Archiwum materiałów – pobierz moje pliki, w grupie narzędzi.",
        "Korzystaj wyłącznie z materiałów, do których masz prawo dostępu. Klienci sieci Tor znajdują się w grupie Komunikacja i integracje."
    )),
    AppHelpTopic("Historia, przypomnienia i prywatność", listOf(
        "Historia działań prezentuje zapisane czynności aplikacji. Powiadomienia obejmują lokalne przypomnienia i terminy; nie są zawiadomieniami organu państwowego.",
        "Nie udostępniaj danych wrażliwych, haseł ani numerów dokumentów osobom nieuprawnionym. Aktualizuj aplikację wyłącznie z zaufanego źródła."
    )),
    AppHelpTopic("Status aplikacji i informacje prawne", listOf(
        "mObywatelska 2.0 jest niezależnym projektem ewidencji danych, a nie oficjalną usługą państwową. Podgląd nie stanowi dowodu wydania dokumentu przez urząd i nie nadaje uprawnień.",
        "W dziale Informacje prawne znajdziesz opracowania. Wymogi prawne i skutki czynności weryfikuj w aktualnych źródłach urzędowych."
    )),
    AppHelpTopic("Rozwiązywanie problemów", listOf(
        "Jeżeli nie widzisz dokumentu, sprawdź ustawienia jego widoczności. Animacja kafelków i animacja podglądu to odrębne funkcje. Sprawdź również systemową skalę animatora i ustawienia dostępności Androida.",
        "Jeżeli kod QR nie jest czytelny, zwiększ jasność ekranu, nie zasłaniaj kodu i wygeneruj go ponownie. Wygasłą ofertę OWD zastąp nową.",
        "Przed aktualizacją wykonaj kopię danych. Problemy zgłaszaj w repozytorium projektu: https://github.com/bartoszruta26-droid/mObywatel-2.0/issues — bez danych osobowych, haseł i prywatnych dokumentów."
    ))
)

internal fun helpTopicIcon(title: String): Int = when (title) {
    "Pierwsze kroki" -> R.drawable.lib_ic_info
    "Dokumenty i widoczność" -> R.drawable.lib_ic_wallet
    "Wygląd i dostępność" -> R.drawable.lib_ic_accessibility
    "Edycja danych i OCR" -> R.drawable.lib_ic_camera
    "Asystent AI i modele lokalne" -> R.drawable.lib_ic_cloud
    "Bezpieczeństwo i dostęp" -> R.drawable.lib_ic_lock
    "Pliki, certyfikaty i kopie danych" -> R.drawable.lib_ic_folder
    "Archiwum materiałów i sieć Tor" -> R.drawable.lib_ic_download
    "Historia, przypomnienia i prywatność" -> R.drawable.lib_ic_clock
    "Status aplikacji i informacje prawne" -> R.drawable.lib_ic_shield
    "Rozwiązywanie problemów" -> R.drawable.lib_ic_settings
    else -> R.drawable.lib_ic_document
}

@Composable
internal fun AppHelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    }
    var expanded by rememberSaveable { mutableIntStateOf(-1) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Powrót", color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("Pomoc i informacje", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("mObywatelska 2.0 — niezależny projekt" + (version?.let { " • wersja " + it } ?: ""),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        MoreResourceTile("Debug", "Tryb programisty — rejestr i powiadomienia diagnostyczne",
            R.drawable.lib_ic_settings, if (expanded == -2) "Zwiń ⌃" else "Rozwiń ⌄") {
            expanded = if (expanded == -2) -1 else -2
        }
        if (expanded == -2) {
            MoreTileSurface(Modifier.testTag("help-debug")) { AppDiagnosticsPanel() }
        }
        appHelpTopics.forEachIndexed { index, topic ->
            MoreResourceTile(topic.title, "Instrukcja obsługi",
                helpTopicIcon(topic.title), if (expanded == index) "Zwiń ⌃" else "Rozwiń ⌄") {
                expanded = if (expanded == index) -1 else index
            }
            if (expanded == index) {
                MoreTileSurface(Modifier.testTag("help-topic-$index")) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topic.paragraphs.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
    }
}
