<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: przygotowanie próby w przeglądarce

Otwórz kopię lokalną [pliku HTML](fixtures/neutral-help-accordion.html)
z konkretnego commitu. Użyj polecenia otwarcia pliku w przeglądarce;
nie sprawdzaj interakcji w widoku kodu na GitHubie ani w edytorze tekstu.

1. W świeżej karcie bez fragmentu adresu sprawdź, czy przeglądarka pokazuje
   nagłówek **DEMO: neutralna pomoc**, a nie znaczniki HTML. Adres lokalnego
   pliku będzie zaczynać się od `file:`. Do otwarcia makiety nie potrzeba
   serwera, konta ani aplikacji Android.
2. Przed oceną nawigacji potwierdź, że oba tematy są widoczne i zwinięte.
   Przejdź do jednego tematu klawiszem **Tab** i otwórz go klawiszem
   **Enter** albo **Spacja**. Jeśli widzisz kod zamiast strony albo plik
   w ogóle się nie otwiera, zapisz to jako problem z uruchomieniem próby,
   nie jako błąd klawiatury.
3. Zapisz sprawdzony commit, system, wersję przeglądarki i wynik.
   Następnie możesz wykonać [próbę odsyłaczy](neutral-help-direct-link-acceptance.md)
   albo [próbę zgodności grupy tematów](neutral-help-disclosure-compatibility.md).

[Test offline](../../tests/test_neutral_help_offline.py) sprawdza kod
HTML i brak zależności od zasobów zewnętrznych. Nie zastępuje otwarcia
makiety w przeglądarce ani próby klawiatury.
