<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: nawigacja przy ograniczeniu ruchu

Otwórz [samodzielne DEMO](fixtures/neutral-help-accordion.html). Użyj tego
samego widoku i powiększenia przy obu wariantach próby.

1. Przy standardowej preferencji ruchu użyj klawiaturą odsyłacza
   **Przejdź do tematów**, rozwiń temat A i przejdź odsyłaczem
   **Wróć na początek strony**. Zapisz osobno przewinięcie do nagłówka,
   zmianę stanu tematu i miejsce fokusu.
2. Włącz ograniczenie ruchu w systemie lub emuluj
   `prefers-reduced-motion: reduce` w przeglądarce. Otwórz świeżą kartę
   DEMO i powtórz kroki. Oba odsyłacze oraz rozwijanie nadal mają działać.
   Sprawdź, czy pojawia się płynne przewijanie albo animacja rozwijania.
3. Nie zgłaszaj jako animacji nagłego przejścia do celu odsyłacza.
   Jeśli widać ruch, zanotuj wersję przeglądarki, preferencję i czynność,
   która go wywołała. Zachowanie narzucone przez przeglądarkę trzeba
   odróżnić od stylów samej makiety.

[Test źródła](../../tests/test_neutral_help_motion.py) sprawdza brak
animacji narzuconych przez style. Nie zastępuje użycia przeglądarki.
Próba nie dotyczy aplikacji Android.
