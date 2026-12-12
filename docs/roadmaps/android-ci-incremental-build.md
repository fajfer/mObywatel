<!-- SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors -->
<!-- SPDX-License-Identifier: EUPL-1.2 -->

# Android CI — kompilacja przyrostowa, etap 1

## Punkt odniesienia

PR #642: Android prototype build 5,9 min (48937850541), Native LLM API 26 6,8 min i Android GUI 13,2 min (48937850531); walidacja animacji 10,3 min (48937850530). Stara ścieżka GUI była sekwencyjna: 20 min bez kolejki.

Baza etapu: b511a93ae03dcf87b046e9fe81a3c3a4ac6a0c41. Jej Android prototype build 48940772017 nie przeszedł testów JVM. Nie przypisujemy tego wyniku optymalizacji cache. Nie zmieniamy treści dokumentów ani istniejących asercji.

## Etap wdrożony w gałęzi perf

- Gradle Build Cache, równoległość projektów, kompilacja przyrostowa Kotlin i demon w obrębie zadania.
- Maksymalnie dwa workery CI jako ostrożna konfiguracja początkowa; JVM nadal 2 GiB.
- Gradle setup-action przywraca cache, zapis poza PR i poza main jest wyłączony.
- Jedna wartość epoki kompilacji na zadanie (nie na cały workflow); kolejne wywołania Gradle nie zmieniają wersji.
- Testy JVM rzeczywiście wykonują się w CI; cache dotyczy wyników kompilacji, nie zaliczenia testów. Fixture DOCX jest nadal generowany.
- CMake ma jawny opt-in dla launchera ccache, bez zmian ABI, flag optymalizacji ani źródłowego hasha llama.cpp.
- Cache obiektów C/C++ maks. 600 MB; klucz zawiera OS/architekturę, NDK, CMake i hash źródeł/konfiguracji natywnej. ccache sam waliduje kompilator i dane wejściowe. Brak kopiowania .cxx, kluczy podpisu, danych aplikacji i gotowych APK do cache natywnego.
- Cache C/C++ zapisuje wyłącznie zielona kompilacja push main. PR odczytują cache. Raport ccache w podsumowaniu zadania.
- NDK i CMake instalowane tylko gdy brakuje binariów. Gradle profile dostępne jako artefakt z zadania build.
- GUI API 34 i smoke API 26 działają równolegle. Publikacja wymaga powodzenia obu, pobiera artefakt tego samego workflow, sprawdza checksumę i integralność ZIP; odrzuca nieaktualny main. Publiczny plik app-debug.apk pozostaje samodzielny.
- Podpisanie ze stabilnym kluczem nadal wykorzystuje dotychczasową ścieżkę, z wyłączonym Gradle Build Cache dla tego wywołania; nie pomijamy bramki podpisu.

## Kryteria akceptacji

1. Wszystkie istniejące testy i walidacje pozostają wymagane. W szczególności JVM, DOCX/LibreOffice, API 26, Compose UI, testy granic WebView i Bridge oraz motion.
2. Zimny i ciepły przebieg na porównywalnych runnerach: zapisać osobno czasy zadań, czasy kolejki, liczbę UP-TO-DATE/FROM-CACHE i statystyki ccache. Nie przedstawiać celów czasowych jako pomiarów.
3. Zmiana jednego pliku Kotlin: obiekty C/C++ bez zmian powinny trafiać w cache. Zmiana CMake, źródeł JNI, wersji toolchainu albo flag musi poprawnie unieważnić odpowiednie wyniki.
4. Weryfikacja dwóch ABI, minSdk 26, podpisu APK i wersji aktualizacji; publikacja tylko po zielonej walidacji.
5. Oddzielny przebieg z wyłączonym cache jako kontrola poprawności. Porównanie zawartości wyników przy identycznej epoce i konfiguracji podpisu, nie wymaganie identycznych hashów różnych wersji.
6. Zapis danych: mediana co najmniej trzech porównywalnych przebiegów przed/po. Brak pomiaru = niepotwierdzone przyspieszenie.

## Następny etap — nie wdrożony

- Kompilować APK i testowe APK raz na rewizję/konfigurację; przesyłać sprawdzone artefakty do emulatorów API 26/34 i testów tematycznych.
- Osobno sprawdzić bezpieczne ponowne podpisanie już przetestowanego APK albo usunięcie clean przy potwierdzonym zachowaniu AGP i weryfikacji certyfikatu. Nie cache'ować podpisanych APK.
- Test zgodności Configuration Cache (bez ignorowania problemów), cache czystych obrazów AVD, pomiary pamięci i liczby workerów, usunięcie powtórzonych kompilacji między niezależnymi workflow.
- Uzupełnić ścieżki triggerów o zewnętrzne wejścia zasobów graficznych w osobnym przeglądzie.


## Etap 2 — implementacja i bramki akceptacyjne

- Jeden producent w Android GUI buduje app-debug.apk, app-test.apk oraz pades-test.apk, zapisuje dokładną rewizję i sumy SHA-256. API 26 i API 34 pobierają ten sam zestaw; nie instalują Gradle i nie budują ponownie.
- Testy instrumentacyjne przez ADB mają obowiązkową kontrolę kodów końcowych, dodatniej liczby wykonanych testów oraz błędów i przerwania. Raport tekstowy z urządzenia jest archiwizowany, dotychczasowe klasy testów zachowano. Weryfikacja poprawności parsera i porównania payloadu ma oddzielne testy Python. Przed akceptacją porównać liczbę testów starej ścieżki Gradle i nowej ścieżki ADB.
- Podpisywanie po obu testach nie wykonuje Gradle ani clean. apksigner sprawdza certyfikat, zipalign sprawdza wyrównanie 16 KiB, porównanie ZIP sprawdza niezmienność wpisów poza metadanymi podpisu. Stabilne klucze wyłącznie w etapie podpisania na main, żadnych kluczy w cache.
- Oddzielne workflow animacji, WebView i Bridge oraz prototype build próbują pobrać artefakt Android GUI z tego samego PR i tej samej rewizji. Oczekiwanie ograniczone do 12 prób; w razie braku dostępu, niedostępnego artefaktu lub niezgodności wracają do dotychczasowej kompilacji. Nie usuwamy osobnych wymaganych kontroli. Uprawnienia do odczytu ochrony gałęzi main zwróciły 403, więc nie zmieniamy konfiguracji ochrony.
- Snapshoty czystego AVD przed instalacją APK, tylko zapis z main, osobne klucze API 26/34 i generacji obrazu runnera. Bez zapisu kluczy ADB i bez utrwalania stanu po testach.
- Profil build-only dobiera 2–4 GiB JVM i 1–3 workery do dostępnej pamięci i liczby CPU; emulatorowe zadania awaryjne pozostają konserwatywne.
- Osobny workflow Android CI performance benchmark wykonuje 3 niezależne pary cold/warm oraz próbę Configuration Cache w trybie fail. Porównanie dotyczy pustego cache wyników kompilacji, nie gwarantuje identycznego stanu cache zależności. Raport mediany powstaje wyłącznie po komplecie 6 pomiarów.
- Globalne Configuration Cache pozostaje wyłączone do potwierdzenia zapisu i ponownego użycia w ścisłym teście.
- Nadal istnieje niezależna kompilacja prototype na main oraz fallback na PR. Nie publikujemy APK z artefaktów innych PR. Dalsza konsolidacja wymaga pomiaru transferu i potwierdzenia wymaganych kontroli.
- Baza main nie przechodzi istniejących testów JVM. Pierwszy etap #650: 4/6 workflow zaliczone, prototype build i GUI zatrzymane na JVM (48942897630, 48942897595). Nie usuwamy tych asercji. Stan etapu 2 wymaga nowego CI, pomiarów i weryfikacji podpisanego APK.


## Etap 3 — pomiary i dalsza walidacja

- Benchmark 48945785510, head 1aa5922369e27fde519cd9794579e50b24d326a9: zimne 417/449/440 s, ciepłe 17/17/17 s; mediana 440/17 s, 25,88x. Każdy ciepły przebieg 80 FROM-CACHE i 11 UP-TO-DATE. To pomiar kompilacji, nie pełnego CI.
- Ścisły probe Configuration Cache na tym samym head: zapis i ponowne użycie potwierdzone. Włączono go w unsigned assembly producenta i awaryjnym assembleDebug. Globalne włączenie także dla lokalnych buildów/podpisywania pozostaje odłożone z uwagi na zmienny lokalny numer wersji i niezweryfikowane inne grafy zadań.
- Wykonanie GUI i API 26 jest możliwe po poprawnym uploadzie wspólnych APK także przy niezaliczonych JVM, wyłącznie w celu zebrania niezależnej diagnostyki. Publikacja nadal wymaga sukcesu build (włącznie z JVM) i obu emulatorów.
- Reuse obejmuje teraz push main, nie tylko PR. Prototype zachowuje własne testy JVM i LibreOffice; korzysta ze wspólnego APK dokładnie tej rewizji, z ograniczonym oczekiwaniem i niezależnym fallback. Podpisuje bez Gradle przez wspólny helper i sprawdza certyfikat, payload, wyrównanie. Producent zapisuje cache C/C++ z zielonego main.
- Historyczne liczniki Gradle z #647: native API 26 = 7; GUI API 34 = app 354 + PAdES 4. To inna rewizja, nie dowód zgodności. Etap 2 skupione testy na fallback Gradle: motion 18, WebView 9, Bridge 22. Nowa kontrola parity uruchamia Gradle i bezpośredni ADB na tej samej rewizji/emulatorze i porównuje klasy, metody, liczność oraz wyniki; nie zalicza identycznych niepowodzeń.
- Pięć niezaliczonych asercji JVM (1703 testy, 5 failed, 3 skipped) w jobach 150541174357 i 150542233242: DocumentProvenanceTest (3) i LocalPreviewCaptionTest (2). Wynik reprodukuje się przed zmianami CI. Nie zmieniano stopki, tych asercji ani ich znaczenia. Wymaga rozstrzygnięcia rozbieżności treści dokumentów z założeniami pochodzenia i weryfikacji; publikacja pozostaje zablokowana.
- GitHub GET branches/main zwrócił protected:false, protection.enabled:false i puste required_status_checks; rulesets zwróciły pustą listę. Szczegółowy endpoint branch protection nadal 403; effective branch rules nieobsługiwane przez connector. Nie zmieniano ochrony gałęzi i nie pomijamy własnych kontroli.
- Nowe zmiany etapu 3 wymagają potwierdzenia na dokładnym head PR, przede wszystkim rzeczywistej zgodności ADB, podpisu i testów JVM.


## Etap 4 — rzeczywista walidacja wspólnych APK

- PR #647 (animacje) scalony; main 8f1a00aa4ebb23189a01da53e30456abc52c581d. PR #650 zsynchronizowany z tym main, bez zmian podpisów dokumentów.
- Head afdee142665dc69ae8ade57549b058867e89d29e: drugi benchmark 48949749130, mediana 314 s zimna / 16 s ciepła, 19,62x. Strict Configuration Cache i disposable signing-probe zaliczone.
- Parity API 26 (job 150553899768): Gradle i ADB po 7/7, identyczne nazwy i wyniki. API 34 (job 150553900012): oba mechanizmy 353/354 w aplikacji, 4/4 PAdES. Porównanie nie zalicza identycznego niepowodzenia testu aplikacji. Błąd LocalPreviewCaptionEditorTest występuje także w niezależnej walidacji GUI (job 150556367675), więc nie wynika z bezpośredniego ADB.
- Pięć istniejących błędów JVM nadal odtworzonych (job 150553956504), zachowano asercje i warunek publikacji.
- Focused motion z użyciem wspólnego APK (job 150553904435): 19 testów, 1 timeout po powrocie hosta z tła. Test uprzednio zerował zewnętrzną obserwację przy zatrzymanym hoście i oczekiwał nowej kompozycji nawet jeśli stany zostały scalone. Zmieniono synchronizację: rzeczywisty stan STARTED i sprawdzenie resumed=false oraz isActive=false przed CREATED; po powrocie oczekujemy resumed=true. Nie zmieniano logiki produkcyjnej ani wymagań testu. Wymaga nowego CI.
- Pełny przebieg GUI zbiera wyniki obu zestawów app i PAdES nawet przy błędzie jednego. Oba muszą przejść, żeby kontrola była zielona.
- Kolejne scalenie dopiero po zielonej walidacji; nie obchodzimy niepowodzeń pochodzenia dokumentów i nie publikujemy nowego APK z czerwonego CI.


## Etap 5 — diagnostyka pełnego przebiegu

- Head de21cb0472d78ac308433965d1634d69bfb9f1ef: mediana cold 353 s / warm 16 s, 22,06x (48952371547). Strict configuration cache, podpis próbny i API 26 ponownie zaliczone.
- Parity API 34 ponownie wykazał to samo 353/354 w aplikacji i 4/4 PAdES. Niezależny job GUI zebrał oba wyniki mimo błędu aplikacji. Testy JVM: 1705 wykonanych, 5 failed, 3 skipped. Przyczyny w pochodzeniu dokumentów pozostają bez zmian.
- Focused motion 19 testów: dwie zgłoszone awarie jednego testu (ActivityScenario NullPointerException przy powrocie i zamknięciu; last stage STARTED). Poprzedni dodatkowy stan STARTED zastąpiono bezpośrednim CREATED/RESUMED jak w pierwotnym teście. Nowe kryterium: rzeczywisty stan ActivityScenario i nowa sekwencja rejestracji obserwatora, bez ręcznego zerowania stanu UI. Niezmienione testy kontrolowanego cyklu życia nadal sprawdzają wstrzymanie animacji. Jest to hipoteza naprawy, nie potwierdzony wynik.
- Obie procedury JVM uruchamiają wszystkie trzy moduły z --continue i archiwizują XML nawet przy błędzie; kod wyjścia Gradle nadal blokuje publikację. Ułatwia to pełną diagnostykę bez pomijania nieudanych kontroli.
- Nie zmieniano stopki, tekstów pochodzenia dokumentów ani asercji LocalPreviewCaption/DocumentProvenance. Scalenie i publikacja pozostają uzależnione od poprawności wszystkich bramek.
