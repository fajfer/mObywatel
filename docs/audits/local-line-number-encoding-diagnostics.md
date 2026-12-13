<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Jak odróżnić pominięty plik od błędu odczytu UTF-8

Narzędzie numeracji nie wykrywa automatycznie innych kodowań. Najpierw
próbuje odczytać początek w UTF-8. Pełny odczyt następuje dopiero dla
plików, które przeszły tę próbę.

| Co widzisz | Jak to odczytać |
| --- | --- |
| Pliku nie ma w raporcie ani w liczniku `scanned` | Nie dotarł do analizy. Jedną z przyczyn może być niemożność odczytania jego początku w UTF-8. Inne to np. pomijane rozszerzenie lub brak dostępu. |
| Przy nazwie pliku jest `Error:`, a błąd dotyczy dekodowania UTF-8 | Początek przeszedł próbę, ale cały plik nie dał się odczytać. Dla tego pliku narzędzie nie zapisuje zmian ani nowej kopii. |
| `Skipped input containing a NUL byte` | Pełny odczyt znalazł bajt zerowy. Plik został pominięty bez zmian i bez tworzenia kopii. Nadal liczy się w `scanned`, lecz nie w `candidates` ani `errors`. |
| W tym samym przebiegu inne pliki są oznaczone jako oczyszczone | Kod błędu nie cofa zmian w innych plikach. Sprawdź nazwy w raporcie przed kolejnym zapisem. |

Nie zmieniaj rozszerzenia w nadziei na naprawę kodowania. Ustal oryginalne
kodowanie w edytorze, zapisz **kopię** jako UTF-8 i ponów tylko podgląd.
Zachowaj pierwotny plik. Zobacz też [zasady podglądu](../LOCAL_LINE_NUMBER_CLEANUP_PL.md).
