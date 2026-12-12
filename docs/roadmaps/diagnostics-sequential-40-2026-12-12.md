<!-- SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors -->
<!-- SPDX-License-Identifier: CC0-1.0 -->
# Diagnostyka — kolejka 40 prac (2026-12-12)

Zakres: powiadomienia programisty, prywatna diagnostyka, niezawodność archiwów oraz wydanie. Stan po scaleniu #713 oraz integracji kodu D04–D38 w osobnej gałęzi; pełna regresja nadal wymagana. To punkt kontrolny planu, nie uruchomiony harmonogram. SCALONO oznacza zweryfikowane scalenie, nie końcowy APK. VERIFY wymaga aktualnego CI i uzgodnienia podstawy. READY oznacza pozycję planu, uruchamianą po spełnieniu zależności. Nie liczyć ponownego odczytu ani pustego commitu jako osobnej pracy. Nie osłabiać zabezpieczeń pochodzenia dokumentów, szyfrowania ani testów.

| ID | Praca | Stan | Kryterium akceptacji / dowód |
|---|---|---|---|
| D01 | Integracja filtrów i korelacji #706 | SCALONO | 60b700fd7c1a5ddbf026749f3f1d35da230c4f97; pełne CI PR i zgodne drzewo |
| D02 | Integracja osobnego bufora #707 | SCALONO | b7d1f24d0d7081b760c620df97308147d6255e2d; pełne CI PR i zgodne drzewo |
| D03 | Integracja stanu przeczytania #708 | SCALONO | scalone #708; zachowane w main |
| D04 | Aktualizacja podstawy i integracja #703 | INTEGRATED — CI REQUIRED | zachować obowiązkowe informacje o nieurzędowym pochodzeniu i testy widoczności; CI po aktualizacji |
| D05 | Zabezpieczenie odczytu i zapisu archiwów medycznych #710 | INTEGRATED — CI REQUIRED | 8eb9e1826e61a012b9c5202363ea658cb207269c; cztery testy na sztucznych plikach i pełne CI |
| D06 | Licznik nieprzeczytanych na kafelku powiadomień | SCALONO | aktualizacja bez otwierania ekranu; OFF nie pokazuje licznika |
| D07 | Wybór pojemności bufora | SCALONO | jawne ograniczenia pamięci i licznik zdarzeń utraconych po zmniejszeniu limitu |
| D08 | Zapamiętanie pojemności po restarcie | SCALONO | walidacja niepoprawnych preferencji; brak zmian domyślnego poziomu |
| D09 | Filtr protokołu | SCALONO | filtr wyłącznie widoku, nie rejestracji |
| D10 | Filtr etapu | SCALONO | wszystkie zarejestrowane etapy dostępne do wyboru |
| D11 | Filtr kategorii błędu | SCALONO | brak mylenia braku kategorii z błędem |
| D12 | Wyszukiwarka komunikatów | SCALONO | wyszukiwanie lokalne tylko po sanitowanych polach |
| D13 | Sortowanie komunikatów | SCALONO | czas, ważność, moduł; stabilne rozstrzyganie remisów |
| D14 | Grupowanie według operationId | INTEGRATED — CI REQUIRED | nie grupować różnych operacji z powodu podobnych nazw |
| D15 | Grupowanie powtarzających się błędów | INTEGRATED — CI REQUIRED | licznik, pierwszy/ostatni czas, pełny raport zachowany |
| D16 | Znaczniki czasu lokalnego | INTEGRATED — CI REQUIRED | UTC w eksporcie, lokalny czas w widoku, test strefy |
| D17 | Wspólny słownik przyczyn i napraw | INTEGRATED — CI REQUIRED | wyłącznie typowane kategorie; nie twierdzić, że nieznana odmowa dowodzi złego hasła |
| D18 | Wykrywanie operacji bez końcowego wyniku | INTEGRATED — CI REQUIRED | odróżnić brak obserwacji i wyparcie z bufora od rzeczywistego zawieszenia |
| D19 | Projekt trwałego magazynu diagnostyki | INTEGRATED — CI REQUIRED | model zagrożeń, limity, brak surowych sekretów, retencja i świadome ustawienia |
| D20 | Szyfrowany magazyn historii | INTEGRATED — CI REQUIRED | Android Keystore, niezależny magazyn, integralność, atomowe zapisy |
| D21 | Odtworzenie historii po restarcie | INTEGRATED — CI REQUIRED | brak duplikacji, odróżnienie sesji i operacji |
| D22 | Polityka retencji i czyszczenia | INTEGRATED — CI REQUIRED | limit czasu i rozmiaru, czyszczenie zgodne z OFF i decyzją użytkownika |
| D23 | Eksport TXT | INTEGRATED — CI REQUIRED | pełny sanitowany raport wybranego zakresu |
| D24 | Eksport JSON | INTEGRATED — CI REQUIRED | wersjonowany schemat, typowane pola, test roundtrip |
| D25 | Eksport CSV | INTEGRATED — CI REQUIRED | bezpieczne cytowanie pól i ochrona przed interpretacją formuł |
| D26 | Opcjonalne systemowe powiadomienia Android | INTEGRATED — CI REQUIRED | osobna zgoda, minimalny tekst na ekranie blokady, brak sekretów |
| D27 | Grupowanie systemowych powiadomień | INTEGRATED — CI REQUIRED | limit częstotliwości nie usuwa zdarzeń lokalnych |
| D28 | Nawigacja do modułu | INTEGRATED — CI REQUIRED | tylko znane trasy aplikacji, brak wykonywania poleceń z treści |
| D29 | Diagnostyka dostępności sieci | INTEGRATED — CI REQUIRED | pasywne informacje Android, bez dodatkowego skanowania |
| D30 | Rozpoznawanie zmian transportu | INTEGRATED — CI REQUIRED | typ sieci i utrata łączności bez nazw sieci lub identyfikatorów |
| D31 | Korelacja statusu HTTP z operacją | INTEGRATED — CI REQUIRED | powiązać odpowiedź z tym samym wywołaniem, nie dublować wyniku transportu |
| D32 | Diagnostyka ponownego użycia połączenia | INTEGRATED — CI REQUIRED | odróżnić brak nowych etapów DNS/TLS od rzeczywistego pomiaru |
| D33 | Diagnostyka istniejących połączeń poczty | INTEGRATED — CI REQUIRED | STARTTLS/POP3, bez obchodzenia uwierzytelniania i walidacji certyfikatów |
| D34 | Diagnostyka folderów i załączników | INTEGRATED — CI REQUIRED | etapy odczytu, limity i błędy bez treści lub nazw |
| D35 | Diagnostyka lokalnych modeli AI | INTEGRATED — CI REQUIRED | pamięć i pomiary wydajności bez promptów; nie zapisywać niezmierzonych danych |
| D36 | Diagnostyka pamięci procesu | INTEGRATED — CI REQUIRED | pomiary z Android, tylko lokalne metadane |
| D37 | Diagnostyka czasu uruchamiania i nawigacji | INTEGRATED — CI REQUIRED | monotoniczne pomiary i ograniczenie częstotliwości |
| D38 | Statystyki i raport stanu | INTEGRATED — CI REQUIRED | rozdzielić zdarzenia od operacji i zakresy pomiaru |
| D39 | Regresja całej kolejki | VERIFY | JVM, Compose, Native LLM, podpisy i zgodność repozytorium dla końcowego SHA |
| D40 | Kompilacja i publikacja APK z main | READY | zweryfikowana kompilacja, release debug-latest, bezpośredni APK i zgodność SHA/digest |

Kolejny krok: pełne CI gałęzi integration/diagnostics-d04-d38-20261212, naprawy ewentualnych regresji, scalenie zweryfikowanego SHA i kompilacja main. Nie publikować APK z niezweryfikowanego drzewa.

Dowód dla D06–D13: #713, merge fb68cf42b1446a1eac75af4cac968b8c8db195e9. Pozostałe źródłowe PR: #703, #710, #714–#716, #718–#720, #722, #723, #729–#731, #733–#735. Historia dyskowa wymaga odrębnej zgody w każdej sesji, nie jest automatycznie odtwarzana w buforze bieżących powiadomień. Status INTEGRATED nie oznacza zaakceptowanych testów końcowych.
