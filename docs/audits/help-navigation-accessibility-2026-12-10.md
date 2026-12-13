<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Pomoc: nawigacja i dostępność

Stan przeglądu: 10 grudnia 2026, `main` na `00248dddb06bc6b2809d6d18cc2a39027705c662`. Zakres: wyłącznie powrót, nagłówek, rozwijanie tematów i odtworzenie stanu. Bez zmian w aplikacji ani w obszarach dokumentów. W próbach używać wyłącznie neutralnych treści („Temat A”, „Temat B”).

Źródła w repozytorium: [ekran Pomoc](../../obywatel-android/app/src/main/java/pl/gov/obywatel/android/AppHelpScreen.kt) i [istniejący test ekranu](../../obywatel-android/app/src/androidTest/java/pl/gov/obywatel/android/AppHelpScreenTest.kt). Poniższe obserwacje wynikają z odczytu kodu, nie z uruchomienia aplikacji.

| ID | Próba | Oczekiwane zachowanie | Co wiadomo z kodu |
|---|---|---|---|
| H01 | Na neutralnym ekranie Pomoc naciśnij Tab, a następnie Enter na akcji Powrót. | Akcja jest osiągalna klawiaturą i wywołuje powrót jeden raz. | Sam tekst używa `clickable`; rola i działanie na urządzeniu do weryfikacji. |
| H02 | Włącz nawigację po nagłówkach na ekranie Pomoc. | Nagłówek Pomoc i informacje można odnaleźć bez przechodzenia kolejno przez wszystkie tematy. | Tytuł ma styl nagłówka, ale ekran nie oznacza go jawnie semantyką `heading`. |
| H03 | W fikcyjnym modelu pomocy otwórz temat A, następnie temat B i zamknij B. | Stan aktualnego tematu jest czytelny bez polegania na strzałce. Treść A nie jest już widoczna po otwarciu B. | Wywołanie kafelka przekazuje tekst Zwiń/Rozwiń; ekran nie ustawia jawnie `stateDescription`. Istniejący test obejmuje tylko przełączenie jednego tematu. |
| H04 | Otwórz fikcyjny temat B i odtwórz stan ekranu; sprawdź też widok z powiększoną czcionką. | Otwarty pozostaje ten sam temat; Powrót i kontrolki pozostają dostępne przy przewijaniu. | Kod zapisuje indeks przez `rememberSaveable`; w testach ekranu brak odtworzenia stanu i próby dużej czcionki. |

Najpierw zweryfikować H01–H03 w odrębnym, neutralnym komponencie demonstracyjnym. Na ekranie, który jest używany także w innych częściach aplikacji, nie zmieniać współdzielonego kafelka bez sprawdzenia jego pozostałych wywołań. Dla H04 sprawdzić, czy odtwarzanie po zmianie kolejności tematów wymaga identyfikatora zamiast indeksu. Nie uznawać wierszy za zaliczone bez wyniku próby.

Odniesienia: [Android Developers: semantyka Compose](https://developer.android.com/develop/ui/compose/accessibility/semantics), [Android Developers: obszary dotyku i domyślna dostępność](https://developer.android.com/develop/ui/compose/accessibility/api-defaults).

W tym przebiegu nie uruchomiono Androida, TalkBack ani kompilacji APK.

**Jak kontynuować próby DEMO:** wybierz scenariusz ze [spisu prób](neutral-help-acceptance-index.md), a wynik wpisz do [karty odbioru](neutral-help-accessibility-smoke-checklist.md) wraz z wersją przeglądarki. Odsyłacz „Wróć na początek strony” sprawdza nawigację wewnątrz strony; nawet zaliczona próba nie rozstrzyga H01, czyli powrotu z ekranu Androida.

## Próba klawiatury i dużego tekstu w DEMO

Otwórz lokalnie [samodzielne demo neutralnej Pomocy](fixtures/neutral-help-accordion.html). Nie potrzebujesz konta ani APK. To próba przeglądarki, nie ekranu Androida.

1. Używając wyłącznie klawiatury, przejdź przez odsyłacz do tematów, dwie kontrolki rozwijające tematy i odsyłacz powrotny. Sprawdź **Tab** i **Shift+Tab**. Użyj **Enter** na odsyłaczach i sprawdź, gdzie trafia fokus oraz od którego elementu rusza kolejny **Tab**. Zapisz, jeśli przeglądarka przesuwa widok, ale pozostawia fokus w innym miejscu.
2. Otwórz temat A, następnie temat B. Sprawdź, czy temat A się zamknął, temat B się otworzył, a fokus pozostał widoczny. Osobno zanotuj, co czytnik ekranu ogłasza o stanie każdego tematu, jeśli z niego korzystasz.
3. Powtórz przy powiększeniu **200%**, w wąskim oknie i w obu motywach systemowych. Sprawdź, czy dłuższe nazwy zawijają się bez utraty tekstu, treść można przeczytać bez przewijania w poziomie, a obrys fokusu nie jest ucięty. Zapisz przeglądarkę, wersję i faktyczny wynik każdego punktu.

Kontrole statyczne potwierdzają strukturę HTML i kolory z arkusza CSS, ale nie zastępują tej próby ani testów z TalkBackiem.

## Próba listy nagłówków i odsyłaczy w czytniku

Włącz czytnik ekranu w przeglądarce i otwórz fikcyjne DEMO bez fragmentu adresu. Użyj listy elementów czytnika, zamiast przechodzić klawiszem Tab po całej stronie.

| Lista | Oczekiwany wynik w DEMO |
|---|---|
| Nagłówki | Jeden nagłówek poziomu 1: „DEMO: neutralna pomoc”, a pod nim poziom 2: „Tematy pomocy”. |
| Punkty orientacyjne | Jeden obszar główny i nazwany obszar „Tematy pomocy”. |
| Odsyłacze | „Przejdź do tematów” i „Wróć na początek strony” wskazują różne cele, nawet bez otaczającego tekstu. |

Aktywuj każdy odsyłacz z listy i zanotuj oddzielnie położenie kursora czytnika i fokusu klawiatury. Jeżeli czytnik ogłosi właściwy nagłówek, ale następny Tab ruszy z innego miejsca, zapisz tę rozbieżność. Podaj nazwę i wersję czytnika oraz przeglądarki. HTML potwierdza strukturę i nazwy, ale nie potwierdza tego, co czytnik faktycznie ogłosi.

## Świeże otwarcie a powrót w historii DEMO

Wykonaj osobno trzy krótkie próby w tej samej przeglądarce i zapisz jej wersję. Nie używaj ekranu Androida ani danych użytkownika.

| Sytuacja | Co sprawdzić |
|---|---|
| Nowa karta z adresem demo, bez fragmentu | Oba tematy powinny być zwinięte zgodnie z HTML. Rozwiń drugi temat. |
| Powrót przez historię po przejściu na inną lokalną stronę | Zapisz, czy temat pozostał otwarty, oraz gdzie znajduje się fokus. Nie utożsamiaj powrotu z historii ze świeżym otwarciem. |
| Ponowne wczytanie po rozwinięciu tematu | Zapisz stan obu tematów i pozycję fokusu. Powtórz przy wąskim oknie, aby sprawdzić dostępność kontrolek niezależnie od tego, który stan przywróciła przeglądarka. |

Demo nie zapisuje wyboru tematu w ustawieniach aplikacji. Wynik przywrócenia widoku w historii jest obserwacją danej przeglądarki, nie potwierdzeniem działania zapisu stanu w Androidzie.

## Wymuszone kolory: obrys fokusu a cel odsyłacza

Próbę wykonaj na [lokalnym DEMO](fixtures/neutral-help-accordion.html), bez konta i bez uruchamiania aplikacji.

1. Włącz systemowy motyw kontrastowy lub emulację `forced-colors: active` w narzędziach przeglądarki. Zapisz metodę, przeglądarkę i wersję. Jasny lub ciemny motyw bez wymuszonych kolorów nie zastępuje tej próby.
2. Użyj **Tab**, a następnie **Enter** na „Przejdź do tematów”. Naciśnij **Tab** ponownie. Sprawdź, czy obrys jest widoczny na kontrolce, która faktycznie ma fokus, oraz czy podkreślenie celu odsyłacza nie wygląda jak drugi obrys fokusu.
3. Przejdź przez oba tematy i odsyłacz powrotny w obu kierunkach. Powtórz przy powiększeniu **200%**. Zapisz, przy jakiej kontrolce obrys zanika, zlewa się z tłem albo jest ucięty. Nie zgłaszaj zaliczenia kontroli, jeśli tryb nie był aktywny.

[Specyfikacja W3C: tryb wymuszonych kolorów](https://www.w3.org/TR/css-color-adjust-1/#forced-colors-mode). Tę instrukcję sprawdzono z kodem demo, ale próby w przeglądarce nie wykonano.
