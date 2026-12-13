<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Usuwanie numerów wierszy: najpierw podgląd

**Jak odczytać wynik:** kod wyjścia `0` oznacza brak zgłoszonych błędów, a nie to, że program coś zmienił. W podglądzie `candidates` zlicza pliki zakwalifikowane do czyszczenia; po `--write` zlicza pliki, których treść faktycznie oczyszczono. `candidates=0, errors=0` znaczy, że podgląd nie wskazał plików do czyszczenia lub niczego nie oczyszczono, zależnie od trybu. Licznik `scanned` dotyczy tylko plików przekazanych do analizy treści, nie wszystkich wpisów w katalogu.

[`clean_line_numbers.py`](../clean_line_numbers.py) domyślnie pokazuje, które pliki może zmienić. **Skanuje katalog, w którym leży sam skrypt**, i jego podkatalogi. Zmiana katalogu poleceniem `cd` nie ogranicza skanowania, jeśli uruchamiasz skrypt po ścieżce z innego miejsca. Do sprawdzenia pojedynczego pliku skopiuj skrypt i kopię pliku do osobnego, pustego katalogu.

Podawaj pełne nazwy opcji, np. `--write` i `--rename`. Skróty takie jak `--w` są odrzucane z kodem **2**, zanim skrypt zacznie zmieniać pliki. Skan treści pomija pliki kończące się na `.bak`, również `.BAK` i `.BaK`.

Jeżeli zapis zwróci kod **1**, przeczytaj wiersze z błędami i podsumowanie `Summary`. Na przykład `candidates=1, errors=1` w trybie zapisu oznacza jeden oczyszczony plik i jeden błąd. Błąd nie cofa poprawnie zapisanych zmian w innych plikach. Jeżeli przyczyną jest istniejąca kopia zapasowa, zachowaj ją i wykonaj ponowny podgląd na oddzielnej kopii roboczej, zamiast usuwać kopię lub ponawiać zapis w całym katalogu.

Przykład na tekstowym pliku fikcyjnym (uruchom z katalogu repozytorium):

```sh
demo="$(mktemp -d)"
cp clean_line_numbers.py "$demo/"
printf '1  alfa\n2  beta\n3  gamma\n4  delta\n5  epsilon\n' > "$demo/przyklad.txt"
python3 "$demo/clean_line_numbers.py"
```

`Would clean (preview only)` to podgląd, nie zapis. Jeśli wynik podglądu jest zgodny z oczekiwaniem, uruchom `python3 "$demo/clean_line_numbers.py" --write`. Kopia `przyklad.txt.bak` zawiera tekst sprzed czyszczenia. Jeżeli taki plik `.bak` już istnieje, skrypt nie zapisze zmian w odpowiadającym mu pliku; zachowaj kopię i ponów próbę na nowej kopii roboczej. Pomiń `--rename`, jeśli nie chcesz zmieniać nazw plików HTML.

**Przerwany zapis kopii.** Po błędzie zapisu `.bak` może istnieć, choć zawiera tylko część danych. Samo istnienie kopii nie oznacza, że nadaje się ona do odtworzenia pliku. Nie zastępuj nią pliku źródłowego. Jeśli masz niezależną kopię sprzed czyszczenia, porównaj z nią `.bak` bajt po bajcie (np. `cmp -- przyklad.txt.bak niezalezna-kopia.txt`). Do ponownej próby użyj nowej kopii roboczej w osobnym katalogu.

Skrypt rozpoznaje pełną sekwencję od 1, z co najmniej pięcioma wierszami. Nie usuwa dowolnych cyfr z tekstu.

## Dlaczego nie widać plików z niektórych katalogów

Podgląd, zapis i zmiana nazw omijają całe poddrzewa o nazwach
`.git`, `__pycache__`, `node_modules`, `.venv`, `venv`, `build` i `dist`.
To dopasowanie pełnej nazwy: `proba/build/lista.txt.html` zostanie
pominięta, ale `proba/build-notes/lista.txt.html` może trafić do podglądu.
Pliki przypisane do pominiętego poddrzewa nie zwiększają licznika
`scanned`, nawet jeśli sam plik zawiera prawidłową numerację.

Jeżeli potrzebujesz sprawdzić taki plik, zrób jego kopię w osobnym
katalogu próbnym i uruchom tam kopię skryptu, najpierw bez `--write`.
Nie zmieniaj nazwy rzeczywistego katalogu `build` ani `node_modules`
tylko po to, żeby wymusić skan. Zachowanie obu etapów pokazuje
[test pomijania katalogów](../tests/test_clean_line_numbers_excluded_dirs.py).

## Zmiana nazw plików z końcówką `.ext.html`

Użyj **osobnego katalogu roboczego z kopiami**. Opcja `--rename` dodaje przegląd nazw: przykładowo `notatka.txt.html` może stać się `notatka.txt`, a zwykły `index.html` nie kwalifikuje się do tego kroku. Istniejący plik docelowy jest pomijany, bez nadpisania.

```sh
demo="$(mktemp -d)"
cp clean_line_numbers.py "$demo/"
printf 'Fikcyjna notatka\n' > "$demo/notatka.txt.html"
printf '<p>Przykład</p>\n' > "$demo/index.html"
python3 "$demo/clean_line_numbers.py" --rename
```

Wiersz `notatka.txt.html -> notatka.txt` zapowiada zmianę. Bez `--write` plik pozostaje pod starą nazwą. Po sprawdzeniu podglądu możesz w tej samej kopii wykonać `python3 "$demo/clean_line_numbers.py" --rename --write`.

**Ważne:** to polecenie najpierw zmienia nazwy, a następnie usuwa rozpoznaną numerację z tekstu. Nie jest trybem samej zmiany nazw. Plik `.bak` powstaje przy zapisie zmienionej treści, nie przy samej zmianie nazwy. Zachowaj więc własną kopię plików pod pierwotnymi nazwami.
