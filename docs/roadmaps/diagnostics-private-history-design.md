<!-- SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors -->
<!-- SPDX-License-Identifier: CC0-1.0 -->
# D19 — projekt prywatnej historii diagnostycznej

Status: propozycja architektury do przeglądu, nie implementacja D20–D22.
Punkt odniesienia: main e3c5c11a1d34a7a2f000c3866c97d6c96dd732f1.
Źródła: AppDiagnostics.kt, LocalDiagnosticsApplication.kt, DiagnosticNotificationFeed.kt i app/build.gradle.kts. Obecnie zdarzenia są lokalne dla procesu; preferencja poziomu jest utrwalana osobno. minSdk 26. Nie zmieniać domyślnych ustawień bez świadomej decyzji użytkownika.

## Model zagrożeń

| Zagrożenie | Kontrola | Ograniczenie |
|---|---|---|
| Odczyt pliku przez inną aplikację lub kopię zapasową | prywatny noBackupFilesDir, szyfrowanie AES-GCM, osobny klucz Android Keystore | nie chroni przed przejętym odblokowanym procesem |
| Uszkodzenie, niekompletny zapis, manipulacja | atomowy zapis, uwierzytelniony nagłówek wersji, kontrola limitów przed dekodowaniem | nie deklarować odzyskania utraconego klucza |
| Włączenie trwałej historii bez zgody | domyślnie wyłączona, jawna osobna opcja; OFF zatrzymuje utrwalanie | poziom DEBUG nie jest zgodą na zapis na dysku |
| Sekrety i dane użytkownika w raporcie | wyłącznie jawna lista typowanych pól, bez refleksji i surowych komunikatów | metadane techniczne nadal mogą być wrażliwe |
| Wyścig czyszczenia i zapisu | serializacja przez jednego właściciela, generacja stanu, brak zapisu starej migawki po wyczyszczeniu | testy konkurencji konieczne |
| Nieograniczony wzrost historii | limity liczby, rozmiaru, wieku i częstości zapisu | jawna informacja o wyparciu i niepełności |
| Przywrócenie starego pliku | deduplikacja według identyfikatora sesji i sekwencji; oznaczenie źródła | lokalne AES-GCM samo nie zapewnia ochrony przed rollbackiem |

## Kontrakt D20

- Osobny magazyn od dokumentów, poczty, archiwów medycznych i przypomnień.
- Klucz AES-256 w Android Keystore, odrębny alias, losowy IV dla każdego szyfrowania; uwierzytelnianie wersji i formatu. Bez klucza w preferencjach, bez PIN jako surowego klucza, bez eksportu klucza.
- Zapis pliku tylko po uprzednim ścisłym odczycie istniejącego stanu. Brak pliku jest odrębnym wynikiem od błędu odczytu. Nie nadpisywać nieczytelnej historii. Nie generować nowego klucza przy samym odczycie.
- Jedna atomowa migawka w prywatnym katalogu, z obsługą przerwania zapisu. Brak logcat, wysyłki, automatycznego eksportu i wpisów błędu magazynu generujących kolejną próbę utrwalenia.
- Proponowane limity początkowe do zatwierdzenia: 2000 zdarzeń, 2 MiB odszyfrowanej treści, 7 dni; egzekwować również limit zaszyfrowanego pliku przed alokacją. Błąd przekroczenia limitu ma być jawny.
- Praca IO poza głównym wątkiem. Bufor pamięci działa także przy niedostępnym magazynie; stan utrwalania widoczny oddzielnie od poziomu diagnostyki.

## Kontrakt danych D21

Wersjonowany format z identyfikatorem sesji generowanym lokalnie losowo i sekwencją zdarzenia. Tożsamość zdarzenia = (sessionId, sequence); operationId jest lokalny dla sesji. Zachować czas obserwacji UTC, poziom, moduł, protokół, etap, wynik i wyłącznie zatwierdzone typowane opcjonalne pola. Nie serializować automatycznie całego obiektu, adresów, nazw kont, identyfikatorów urządzeń, treści wiadomości, promptów, wyjątków, tokenów ani haseł. Nie importować nieznanej wersji lub niepoprawnych pól. Nie zmieniać numeracji żywej sesji podczas odczytu historii; oznaczać zdarzenia historyczne osobno.

## Kontrakt D22

Wyłączenie trwałej historii przerywa kolejne zapisy; wyłączenie rejestrowania OFF również. Zaproponować użytkownikowi jawne usunięcie zapisanej historii, z osobnym potwierdzeniem i wynikiem. Czyszczenie kolejki nie może przywrócić usuniętych danych z opóźnionej migawki. Retencja według UTC i granic liczby/rozmiaru; przy cofnięciu zegara nie wydłużać retencji w sposób nieograniczony. Nie obiecywać fizycznego wymazania pamięci flash.

## Bramki akceptacji

1. D19: zatwierdzony model zagrożeń, lista danych i limity; brak zmiany działania aplikacji.
2. D20: testy poprawnego szyfrowania/odczytu, losowych IV, uszkodzenia szyfrogramu, braku klucza, przerwanego zapisu i granic rozmiaru na izolowanych danych syntetycznych.
3. D21: test restartu, dwóch sesji z tymi samymi sekwencjami, deduplikacji, odrzucenia nieznanej wersji; brak mieszania operationId między sesjami.
4. D22: test retencji, OFF, wyścigu czyszczenia i zapisu, jawnej zgody oraz braku automatycznego przywrócenia wyczyszczonej historii.
5. Pełne CI dla dokładnego SHA, w tym testy instrumentacyjne Keystore na Androidzie. Brak pozytywnego wyniku CI nie uprawnia do publikacji.
