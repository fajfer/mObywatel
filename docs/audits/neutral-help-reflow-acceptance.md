<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: próba układu przy szerokości 320 pikseli CSS

Sprawdzaj wyłącznie [samodzielne DEMO](fixtures/neutral-help-accordion.html).
Ta próba dotyczy układu po zawężeniu widoku, a nie zmiany samej czcionki,
odstępów tekstu ani aplikacji Android.

1. Otwórz DEMO przy 100%. Potwierdź, że dwie kontrolki tematów można
   rozwinąć i zwinąć, a odsyłacze prowadzą do nagłówków tematów i początku.
2. Ustaw szerokość obszaru strony na **320 pikseli CSS** przy 100% albo
   zacznij od **1280 pikseli CSS** i ustaw powiększenie **400%**. Zapisz
   rzeczywistą szerokość obszaru strony, nie szerokość całego okna.
   Nie łącz obydwu sposobów, bo dają inny wynik.
3. Użyj **Tab**, **Shift+Tab** i **Enter**, przejdź przez oba odsyłacze i
   rozwiń każdy temat. Czytaj treść przy zwykłym przewijaniu pionowym.
   Nie powinno być konieczności przesuwania strony w poziomie, by odczytać
   nagłówek, etykietę lub tekst albo dotrzeć do kontrolki. Sprawdź też, czy
   widoczny obrys fokusu nie jest ucięty na krawędzi.
4. Jeżeli widzisz przewijanie w poziomie, zanotuj element i stan tematu
   (otwarty lub zamknięty). Jeśli tekst znika bez paska przewijania,
   odnotuj to jako ucięcie treści, nie jako zaliczenie. Podaj wersję
   przeglądarki, metodę ustawienia szerokości i przebieg klawiaturowy.

Punkt odniesienia: [W3C, WCAG 2.2, 1.4.10 Reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow).
Sprawdzono obecność kontrolek i celów odsyłaczy w HTML. Próbę układu
w przeglądarce trzeba nadal wykonać.
