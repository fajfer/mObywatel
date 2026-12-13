<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Neutralna Pomoc: próba zwiększonych odstępów tekstu

Zakres: wyłącznie [samodzielne DEMO HTML](fixtures/neutral-help-accordion.html).
To odrębna próba od powiększenia strony: sprawdza, czy odstępy ustawione przez
użytkownika nie zasłaniają treści ani nie odbierają działania kontrolek.

1. Otwórz kopię demo lokalnie przy 100% powiększenia. Zapisz wersję przeglądarki
   i szerokość widoku. Sprawdź oba odsyłacze oraz otwarcie tematu A i B.
2. W narzędziach programistycznych dopisz poniższe reguły tymczasowo do arkusza
   lokalnej kopii. Nie zmieniaj rozmiaru czcionki ani innych właściwości.
   W inspektorze sprawdź, czy reguły rzeczywiście obowiązują dla akapitu i tytułu tematu.

```css
main, main * {
  line-height: 1.5 !important;
  letter-spacing: 0.12em !important;
  word-spacing: 0.16em !important;
}
main p {
  margin-block-end: 2em !important;
}
```

3. Z tymi samymi odstępami sprawdź zwykły i wąski widok (np. 320 pikseli CSS).
   Całe nagłówki, etykiety i tekst otwartego tematu mają pozostać czytelne.
   Użyj Tab, Enter oraz Spacji: odsyłacze wciąż prowadzą do nagłówków, tematy
   nadal reagują, a obrys fokusu nie znika pod sąsiednim elementem.
4. Zapisz osobno wynik dla utraty tekstu i dla działania klawiatury. Jeżeli coś
   nie działa, zanotuj nazwę elementu i szerokość widoku. Po próbie usuń reguły
   tymczasowe lub zamknij lokalną kopię.

Punkt odniesienia: [W3C, WCAG 2.2, 1.4.12 Text Spacing](https://www.w3.org/WAI/WCAG22/Understanding/text-spacing.html).
Sprawdzono zgodność scenariusza ze strukturą HTML; próba w renderowanej
przeglądarce pozostaje do wykonania. Nie jest to ocena aplikacji Android.
