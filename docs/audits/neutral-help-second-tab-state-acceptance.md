<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: ten sam odsyłacz w dwóch kartach

Użyj [samodzielnej makiety](fixtures/neutral-help-accordion.html). To próba
otwarcia odsyłacza poleceniem przeglądarki, nie duplikowania karty ani
klikania Wstecz/Dalej.

1. W karcie pierwszej rozwiń temat **A**. Zanotuj adres i stan obu tematów.
   Nie aktywuj zwykłym kliknięciem odsyłacza **Przejdź do tematów**.
2. Otwórz ten odsyłacz w nowej karcie przez menu kontekstowe przeglądarki.
   W drugiej karcie sprawdź końcówkę `#tematy` i nagłówek **Tematy pomocy**.
   Oczekiwany stan świeżej karty: oba tematy zwinięte.
3. W drugiej karcie rozwiń **B** i wróć do pierwszej karty. Sprawdź
   osobno niezmieniony adres i stan **A otwarty, B zwinięty**. Przełącz
   z powrotem do drugiej karty: **B** powinien nadal być otwarty.
4. Zapisz nazwę i wersję przeglądarki oraz wyniki dla obu kart. Gdy
   przeglądarka nie oferuje otwierania odsyłacza w nowej karcie,
   oznacz tę metodę jako niedostępną; nie zastępuj jej duplikowaniem karty.

Potwierdzono w HTML odsyłacz lokalny, cel i brak wymuszenia nowej karty.
Wykonanie próby w przeglądarce pozostaje otwarte. To nie jest ekran Androida.
