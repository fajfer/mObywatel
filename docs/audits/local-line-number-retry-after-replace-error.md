<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Ponowienie po nieudanej podmianie oczyszczanego pliku

Ten przypadek dotyczy błędu **po ukończeniu kopii zapasowej**, podczas
podmiany oczyszczanego pliku. Nie oznacza, że każda istniejąca kopia
`.bak` jest pełna. Jeśli błąd wystąpił wcześniej podczas kopiowania,
zachowaj oba pliki i nie używaj niesprawdzonej kopii do odzyskiwania.

1. Zachowaj komunikat błędu, oryginał oraz `.bak`. Porównaj je bajt po
   bajcie. Jeżeli w próbie podmiana nie zaszła, plik wejściowy zachowuje
   numerację, a kompletna kopia ma te same bajty.
2. Nie usuwaj `.bak` po to, żeby wymusić ponowienie. Skrypt nie nadpisze
   istniejącej kopii, nawet jeśli jej zawartość jest identyczna ze źródłem.
3. Skopiuj **sprawdzone źródło i skrypt** do nowego katalogu roboczego,
   bez starego pliku `.bak`. Uruchom tam podgląd, a zapis dopiero po
   sprawdzeniu wyniku. Poprzednie pliki pozostaw bez zmian.

[Podgląd numeracji](../LOCAL_LINE_NUMBER_CLEANUP_PL.md) · [Kod narzędzia](../../clean_line_numbers.py)

Zweryfikowano na fikcyjnym pliku, wymuszając błąd samej podmiany w kopii
testowej, a następnie sprawdzając oba warianty ponowienia.
