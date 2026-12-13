<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: nawigacja wstecz bez rozwijania tematów

Otwórz [samodzielne DEMO](fixtures/neutral-help-accordion.html) w zwykłej
karcie przeglądarki. Próba dotyczy cofania fokusu klawiszami, a nie
przycisku Wstecz przeglądarki.

1. Użyj klawisza Tab do przejścia na **Wróć na początek strony**.
   Nie aktywuj odsyłacza. Zanotuj adres, stan tematów i obrys fokusu.
2. Naciśnij **Shift+Tab** trzy razy, pojedynczo. Oczekiwana kolejność:
   **Nawigacja klawiaturą (temat B)**, **Rozmiar czcionki (temat A)**,
   **Przejdź do tematów**. Samo przeniesienie fokusu nie zmienia adresu
   i nie rozwija ani nie zwija tematu.
3. Powtórz z otwartym tematem A. Treść przykładu w A nie zawiera
   odsyłaczy ani innych kontrolek, więc spodziewana kolejność jest taka sama.
   Po trzecim cofnięciu sprawdź, czy A pozostał otwarty.
4. Zapisz pierwsze odstępstwo, wersję przeglądarki i to, czy klawisz
   został przejęty przez przeglądarkę lub czytnik. Nie uznawaj przewinięcia
   ani przesunięcia kursora czytania za dowód zmiany fokusu.

Sprawdzono strukturę HTML. Próbę klawiaturową w przeglądarce trzeba
jeszcze wykonać. Nie dotyczy aplikacji Android.
