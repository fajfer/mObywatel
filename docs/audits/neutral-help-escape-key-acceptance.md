<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: próba klawisza Esc przy otwartym temacie

Otwórz [makietę Pomocy](fixtures/neutral-help-accordion.html) w zwykłej karcie
przeglądarki, bez trybu pełnoekranowego i bez otwartych menu przeglądarki.
Próba nie dotyczy aplikacji Android.

1. Użyj odsyłacza „Przejdź do tematów”, a następnie otwórz temat A
   klawiszem Enter. Zanotuj adres, stan tematów i kontrolkę z fokusem.
2. Naciśnij Esc. Makieta nie przypisuje mu żadnej akcji: nie powinna
   zwijać tematu ani zmieniać fragmentu adresu. Jeżeli klawisz przejęła
   przeglądarka, zanotuj to oddzielnie.
3. Przy niezmienionym fokusie naciśnij Enter ponownie. Temat ma się zwinąć;
   Tab nadal pozwala przechodzić do następnego elementu. Zapisz wersję
   przeglądarki i wynik każdej czynności osobno.

**Oddzielna próba z otwartym wyszukiwaniem:** rozwiń A i otwórz panel
wyszukiwania tekstu w przeglądarce. Wpisz `nie-ma-tego-w-demo`, żeby nie
otwierać tematu dopasowaniem. Gdy fokus nadal jest w panelu, naciśnij Esc.
Zapisz, czy zamknął się panel i gdzie wrócił fokus; nie traktuj tego jako
wyniku Esc na kontrolce A. Wróć klawiaturą na tytuł A i powtórz punkt 2.
[Wyszukiwanie trafień w tematach](neutral-help-find-collapsed-content-acceptance.md)
to osobna próba.

Potwierdzono w źródle natywny element `details` bez skryptu klawiaturowego.
Próba w działającej przeglądarce pozostaje do wykonania.
