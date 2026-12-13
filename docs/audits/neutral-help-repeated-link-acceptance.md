<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: ponowne użycie odsyłacza do tego samego miejsca

Otwórz [samodzielne DEMO](fixtures/neutral-help-accordion.html) w zwykłej
karcie przeglądarki. Nie przeładowuj strony ani nie używaj historii.

1. Klawiszem Enter aktywuj **Przejdź do tematów** i rozwiń temat A.
   Zanotuj adres, stan A i B oraz element z fokusem.
2. Klawiaturą wróć do odsyłacza **Przejdź do tematów**. Naciśnij Enter,
   gdy adres już kończy się `#tematy`. Cel nadal ma wskazywać nagłówek.
   Sam odsyłacz nie powinien rozwijać B ani zamykać A.
3. Zapisz widoczny nagłówek, stan tematów i element osiągnięty po
   następnym naciśnięciu Tab. Brak widocznego przewinięcia nie oznacza,
   że odsyłacz nie zadziałał: nagłówek mógł już być na ekranie.

Zapisz wersję i szerokość przeglądarki. Makieta nie przełącza tematów
przy aktywacji odsyłacza skryptem. Sprawdzono strukturę HTML; próba
w przeglądarce pozostaje do wykonania. Nie dotyczy aplikacji Android.
