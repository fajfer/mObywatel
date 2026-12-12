<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: zmiana motywu bez przeładowania

Otwórz [makietę Pomocy](fixtures/neutral-help-accordion.html) w przeglądarce,
bez uruchamiania aplikacji Android. To próba zmiany zwykłej palety,
nie trybu wymuszonych kolorów.

1. W jasnym motywie rozwiń temat A. Użyj odsyłacza **Przejdź do tematów**
   i zapisz fragment adresu oraz stan obu tematów.
2. Przełącz preferencję jasny/ciemny w systemie lub emulacji przeglądarki.
   Wróć do tej samej karty bez przeładowania. Sprawdź zmianę tła i tekstu,
   czytelność obrysu po powrocie do strony i niezmieniony stan tematów
   oraz adres. Nie traktuj utraty fokusu do ustawień systemowych jako
   błędu samej makiety; zanotuj, gdzie fokus wraca.
3. Przywróć jasną paletę bez przeładowania. Powtórz kontrolę widoczności
   odsyłaczy i zanotuj system, wersję przeglądarki oraz sposób przełączenia.
   Jeśli przeglądarka potrzebowała odświeżenia, zapisz to oddzielnie.

W kodzie makiety paleta zależy od `prefers-color-scheme`, a tematy używają
natywnego `details`. Próba zmiany w otwartej karcie nie została wykonana.
