<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Organizator: kiedy folder wyniku zwiększa licznik pominiętych

Zalecany jest pusty folder wynikowy **poza** źródłem. Jeśli jednak wskazujesz
folder wewnątrz źródła, jego istnienie przed uruchomieniem wpływa na licznik
`skipped`, nawet gdy skopiowano te same pliki.

| Zawartość źródła przed uruchomieniem | Wynik dla fikcyjnego przykładu |
| --- | --- |
| Tylko zwykły plik `proba.txt`; folder `wynik` wewnątrz źródła jeszcze nie istnieje | `Processed: 1; skipped: 0`. Folder utworzony dopiero w tym samym przebiegu nie jest wpisem wejściowym. |
| Ten sam plik i istniejący już **pusty** podfolder `wynik` | `Processed: 1; skipped: 1`. Folder był widoczny na początku, ale organizator nie kopiuje podfolderów jako danych wejściowych. |

Do porównania przygotuj dwa świeże katalogi próbne. Nie powtarzaj próby
do tego samego wypełnionego wyniku, bo kolizja pliku to inny przypadek.
W obu próbach porównaj bajty kopii z oryginałem, a nie tylko liczniki.

Zobacz [instrukcję organizatora](../LOCAL_FILE_ORGANIZER_PL.md) oraz
[test katalogu tworzonego w trakcie](../../tests/test_organizer_source_snapshot.py).
