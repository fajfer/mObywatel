<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Kiedy podgląd rozpoznaje numerację wierszy

Narzędzie analizuje cały plik, a nie tylko jego początek. W osobnym katalogu
roboczym uruchom najpierw [podgląd bez zapisu](../LOCAL_LINE_NUMBER_CLEANUP_PL.md).

| Fikcyjny przypadek | Oczekiwany wynik |
| --- | --- |
| Wiersze od `1  alfa` do `5  epsilon`, kolejno, z dwiema spacjami po liczbie | Kandydat do czyszczenia. |
| Tylko wiersze 1–4, albo lista zaczynająca się od 6 | Pominięcie. Potrzeba co najmniej pięciu wierszy od 1. |
| Pełna lista, a po ostatnim numerze dopisek bez numeru | Pominięcie całego pliku. Narzędzie nie czyści samodzielnie części listy. |
| Między numerem a treścią jest tylko jedna spacja, np. `3 gamma` | Pominięcie. Separatorem muszą być co najmniej dwa znaki spacji lub tabulacji. |
| Wiersz zawiera wyłącznie oczekiwany numer, np. `3`, a inne wiersze mają treść | Wiersz może pozostać pusty po usunięciu numeru. Sam zestaw pustych numerowanych wierszy nie wystarcza. |
| Numery są poprzedzone plusem, np. `+1  alfa` | Pominięcie. Ciąg wartości ze znakiem nie jest numeracją wierszy. |
| Po liczbie są dwie twarde spacje, np. U+00A0 lub U+202F z wklejonego tekstu | Pominięcie. Nie są traktowane jak zwykła spacja ani tabulacja. |

Dodatkowe wcięcie ponad wspólny odstęp może być częścią tekstu i nie jest
automatycznie usuwane. Poprawna sekwencja może też być zamierzonym formatem,
dlatego nie traktuj wyniku podglądu jako polecenia zapisu. Jeśli odstęp tylko
wygląda jak zwykła spacja, sprawdź go w edytorze pokazującym znaki niewidoczne.
Nie zamieniaj wszystkich spacji w oryginale, aby wymusić dopasowanie.

## Zmienne uzupełnianie zerami

Jeśli cały wykaz jest kolejny, szerokość numeru może się zmieniać:
`0001`, …, `0009`, `10`, `000011`. W sprawdzonym przykładzie wspólny
odstęp ma trzy spacje. Po `10` jest ich pięć, więc dwie pozostają
w treści przed `005 items`. W następnym wierszu `+12` również zostaje:
plus jest częścią treści po numerze `000011`, a nie częścią numeracji.
Zobacz [test zmiennej szerokości](../../tests/test_clean_line_numbers_mixed_prefix_width.py).

Podstawa: [parser](../../clean_line_numbers.py) i
[testy fikcyjnych wejść](../../tests/test_clean_line_numbers.py).
