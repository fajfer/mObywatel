<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Izolowane testy lokalnych narzędzi i Pomocy DEMO

Uruchamiaj poniższe polecenia z katalogu głównego repozytorium. Użyj Pythona 3.12, tej samej wersji co w [kontroli GitHub Actions](../../.github/workflows/python-regression.yml). Zacznij od `python3 --version`; jeśli `python3` wskazuje inną wersję, uruchom poniższe polecenia interpreterem 3.12. Nie potrzebujesz Android SDK, konta ani danych użytkownika. Nie uruchamiaj samych narzędzi z opcją zapisu na katalogu repozytorium; testy tworzą własne próbki w katalogach tymczasowych.

```sh
python3 -m unittest discover -s tests -p 'test_organiz*.py' -q
python3 -m unittest discover -s tests -p 'test_clean_line_numbers*.py' -q
python3 -m unittest discover -s tests -p 'test_neutral_help_*.py' -q
```

| Polecenie | Co sprawdza |
|---|---|
| `test_organiz*.py` | Kopiowanie i raporty błędów w [organizatorze plików](../LOCAL_FILE_ORGANIZER_PL.md). Wzorzec obejmuje nazwy zaczynające się od `test_organize` i `test_organizer`. |
| `test_clean_line_numbers*.py` | Podgląd, zachowanie oryginałów i zapis kopii w [narzędziu numeracji](../LOCAL_LINE_NUMBER_CLEANUP_PL.md). |
| `test_neutral_help_*.py` | Statyczną strukturę i reguły CSS w [samodzielnej Pomocy DEMO](fixtures/neutral-help-accordion.html). |

Po każdym poleceniu sprawdź zarówno `Ran … tests`, jak i `OK`. Jeśli wynik zawiera `skipped=…`, zapisz tę liczbę oddzielnie: pominięty test nie potwierdza zachowania. Użyj `-v` zamiast `-q`, aby zobaczyć, które testy pominięto i dlaczego. Jeśli liczba testów wynosi zero, najpierw sprawdź katalog i wzorzec nazwy. W raporcie podaj sprawdzony commit, uruchomione grupy, liczbę testów i stan CI osobno. Testy DEMO nie potwierdzają renderowania w przeglądarce, nawigacji z czytnikiem ekranu ani zachowania aplikacji Android.

## Ponowna próba pojedynczego testu

Skopiuj z raportu nazwę pliku i testu. Użyj dokładnej nazwy pliku
w `-p` i charakterystycznej części nazwy testu w `-k`, na przykład:

```sh
python3 -m unittest discover -s tests -p 'test_neutral_help_keyboard_defaults.py' -k initial_focus -v
```

Sprawdź, czy wynik wymienia oczekiwany test i czy licznik wynosi jeden.
Przy `Ran 0 tests` popraw filtr; samo `OK` bez wykonanego testu nie
rozstrzyga problemu. Gdy pojedyncza próba przejdzie, uruchom ponownie całą
jej grupę z tabeli, żeby sprawdzić, czy poprawka nie wpłynęła na inne
próby. Wynik jednego testu i wynik całej grupy zapisz oddzielnie.

## Pełny wynik bez ukrywania błędu

Uruchom ten przykład w osobnej powłoce lub zapisz jako skrypt. Zachowa pełny
log z nazwami testów, komunikatami i kodem zakończenia. Nie zastępuj ostatniej
części potokiem do `tail`: w zwykłej powłoce kod potoku może wtedy pochodzić
z `tail`, a nie z testów.

```sh
log=$(mktemp) || exit 1
python3 -m unittest discover -s tests -p 'test_neutral_help_offline.py' -v >"$log" 2>&1
status=$?
cat "$log"
printf 'Kod zakończenia testów: %s\nLog: %s\n' "$status" "$log"
exit "$status"
```

W raporcie podaj nazwę pierwszego niezaliczonego testu i jego komunikat.
Nie traktuj niezerowego kodu jako zaliczenia, nawet jeśli część prób przeszła.
Po sprawdzeniu usuń plik tymczasowy wskazany przez `Log:`.
