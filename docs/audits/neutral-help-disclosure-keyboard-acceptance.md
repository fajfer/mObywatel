<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: odbiór klawiaturowy rozwijanych tematów

Otwórz [samodzielne DEMO](fixtures/neutral-help-accordion.html) w nowej karcie.
Ta próba dotyczy rozwijania tematów, nie historii przeglądarki ani aplikacji.

| Czynność | Oczekiwany wynik |
| --- | --- |
| Użyj **Enter** na odsyłaczu **Przejdź do tematów**. | Adres zyskuje fragment `#tematy`. Żaden temat się nie otwiera. |
| Klawiszem **Tab** przejdź do podsumowania tematu A i naciśnij **Spację**. | Treść A jest widoczna, B pozostaje zwinięty, fokus pozostaje na kontrolce A, a fragment adresu się nie zmienia. |
| Klawiszem **Tab** przejdź do tematu B i naciśnij **Enter**. | Otwiera się B. A zwija się, jeśli przeglądarka grupuje tematy. Jeśli nie, odnotuj, że oba są otwarte. Fokus pozostaje na kontrolce B. Adres nadal kończy się na `#tematy`. |
| Przy tym samym fokusie naciśnij **Enter** ponownie. | B się zwija. A pozostaje w stanie z poprzedniego kroku. Klawiatura nadal pozwala przejść do łącza powrotu klawiszem **Tab**. |

Jeśli A pozostał otwarty, wróć do jego tytułu przez **Shift+Tab** (startując
z tytułu B) i zwiń go ręcznie. Brak automatycznego grupowania nie jest
sam w sobie błędem Entera ani Spacji. Zobacz [osobną próbę grupowania](neutral-help-disclosure-compatibility.md).

Z czytnikiem zanotuj, czy zmiana stanu rozwinięcia została ogłoszona bez
ponownego ustawiania fokusu. Oddziel wynik czytnika od widoczności tekstu.
Makieta używa dwóch `details` z tą samą nazwą grupy i żadnego skryptu;
wynik trzeba potwierdzić w używanej wersji przeglądarki.
