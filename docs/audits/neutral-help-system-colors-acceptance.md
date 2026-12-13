<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: próba klawiatury w wymuszonych kolorach

Otwórz [samodzielną makietę](fixtures/neutral-help-accordion.html).
Wykonaj próbę najpierw przy zwykłej palecie, a potem po włączeniu
wymuszonych kolorów systemowych albo ich emulacji w przeglądarce.
Ciemnego motywu nie wpisuj jako wyniku próby wymuszonych kolorów.

| Czynność | Co sprawdzić |
| --- | --- |
| Tab do **Przejdź do tematów**, potem Enter | Obrys wskazuje aktywny odsyłacz, a docelowy nagłówek **Tematy pomocy** pozostaje czytelny. |
| Tab do tematu A, Enter, potem Tab do B | Obrys jest widoczny na B, a znacznik otwarcia pozostaje przy A. Otwarcie i fokus to dwa oddzielne stany. |
| Enter na temacie B, a potem Shift+Tab | B się otwiera. Po powrocie do A musi być widać, który element ma fokus, niezależnie od tego, czy A zamknął się automatycznie. Jeśli oba tematy zostały otwarte, sprawdź [obsługę grupowania](neutral-help-disclosure-compatibility.md) oddzielnie. |
| Tab do **Wróć na początek strony** i Enter | Tekst odsyłacza i nagłówek docelowy są czytelne; nie trzeba rozpoznawać ich po konkretnym kolorze. |

Zapisz system, przeglądarkę, sposób włączenia palety i kontrolkę, dla której
obrys albo znacznik zanika. Porównaj stan grupy ze zwykłą paletą tej samej
przeglądarki. Brak automatycznego zamknięcia w obu paletach nie jest błędem
widoczności fokusu. Nie oceniaj po tym, czy kolory odpowiadają kodom z arkusza. Gdy dostępna jest tylko preferencja większego kontrastu, zapisz
ją jako odrębną próbę, nie jako próbę wymuszonych kolorów.

HTML i regułę fokusu sprawdzono statycznie. Nie weryfikowano jeszcze
renderowania w wymuszonych kolorach. To nie jest ekran Androida.
