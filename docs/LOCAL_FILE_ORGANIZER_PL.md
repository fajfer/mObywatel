<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Lokalny organizator plików: uruchomienie i wznowienie

[Organizator](../organize_files.py) kopiuje lokalne pliki. Na przykład nazwa
`notatki__przyklad.txt` tworzy ścieżkę `notatki/przyklad.txt` w katalogu
wynikowym. Oryginały pozostają w źródle. Użyj osobnego, pustego katalogu
wynikowego, najlepiej poza katalogiem źródłowym.

Bez argumentów źródłem jest katalog, z którego uruchamiasz polecenie. Jeśli
podasz tylko źródło, wynik nadal trafi do `./organized` względem katalogu
uruchomienia, a nie do `organized` we wskazanym źródle. Na przykład uruchomione
z katalogu repozytorium `python3 organize_files.py /tmp/wejscie` zapisze do
`./organized` w repozytorium. Podaj oba argumenty, jeśli chcesz jawnie wskazać
inny katalog wynikowy i uniknąć kolizji z poprzednim przebiegiem.

Z katalogu repozytorium (przykład dla powłoki POSIX i fikcyjnego pliku):

```sh
demo="$(mktemp -d)"
mkdir "$demo/wejscie"
printf 'dane testowe\n' > "$demo/wejscie/notatki__przyklad.txt"
python3 organize_files.py "$demo/wejscie" "$demo/wynik"
cmp "$demo/wejscie/notatki__przyklad.txt" "$demo/wynik/notatki/przyklad.txt"
```

## Katalog nazwany `--help` lub `-h`

Samo `--help` albo `-h` jako jedyny argument wyświetla pomoc. Jeżeli
katalog ma taką nazwę, poprzedź ścieżkę separatorem `--` lub podaj ją
jako `./--help`:

```sh
python3 organize_files.py -- --help wynik
python3 organize_files.py -- wejscie --help
```

W pierwszym poleceniu `--help` jest źródłem, w drugim wynikiem. To dwie
niezależne próby: nie używaj niepustego katalogu źródłowego jako wyniku.

## Taka sama nazwa folderu nie oznacza tej samej ścieżki

- `wejscie/notatki` i `wyniki/notatki` to dwa różne katalogi. Jeśli drugi
  jest pusty, może być wynikiem, choć ma taki sam ostatni człon nazwy.
- `wejscie/notatki` i `wejscie/notatki/.` oznaczają ten sam katalog.
  Organizator odmówi kopiowania. Zmień ścieżkę katalogu wynikowego,
  zamiast dodawać do niej kropkę lub podawać tę samą ścieżkę jako absolutną.

Po udanym przebiegu linia `Output:` pokazuje pełną ścieżkę wyniku. Oba
przypadki są w testach: [różne ścieżki, ta sama nazwa](../tests/test_organizer_same_basename_distinct_directories.py)
i [dwa zapisy tej samej ścieżki](../tests/test_organizer_same_directory_alias.py).

## Co oznacza licznik „skipped”

Organizator odczytuje tylko wpisy bezpośrednio w katalogu źródłowym.
Nie schodzi do istniejących folderów w źródle. Pomija foldery, dowiązania
symboliczne, inne wpisy niebędące zwykłymi plikami oraz nazwy zaczynające
się od kropki lub podkreślenia.

Jeśli wejście zawiera `notatki__przyklad.txt`, plik `.notatka.txt` oraz
folder `archiwum` z kilkoma plikami, wynik to `Processed: 1; skipped: 2`.
Każdy z pominiętych wpisów głównego poziomu liczy się raz, nie według
liczby plików w środku. Folder `notatki` w wyniku pochodzi z separatora
`__` w nazwie, nie z kopiowania istniejącego drzewa.

### Puste źródło a pusty plik

- Pusty katalog źródłowy daje `Processed: 0; skipped: 0`. Przebieg kończy się powodzeniem i przygotowuje wskazany katalog wynikowy, nawet jeśli jeszcze nie istnieje. Zobacz [test pustego źródła](../tests/test_organizer_empty_source_new_output.py).
- Zwykły plik o rozmiarze 0 bajtów, o ile nie jest wykluczony przez reguły nazw, jest kopiowany i zwiększa `Processed`, a nie `skipped`. Zobacz [test pustego pliku](../tests/test_organizer_empty_file.py).

## Wznowienie po błędzie

Powtórne uruchomienie z tym samym katalogiem wynikowym zgłosi kolizję
i zwróci kod 1, nie nadpisując istniejącego pliku. Błąd zatrzymuje przebieg,
ale nie cofa kopii utworzonych wcześniej w tej samej próbie. Jeżeli źródło
jest nadal dostępne, najprościej ponowić próbę do nowego pustego katalogu.
Zachowaj poprzedni wynik do czasu porównania plików.

Komunikat `Could not list source directory` oznacza, że organizator nie
mógł odczytać listy plików we wskazanym źródle. Sprawdź podaną ścieżkę i
czy katalog daje się otworzyć. Narzędzie jeszcze nie utworzyło katalogu
wynikowego ani nie zaczęło kopiować. Zobacz
[test błędu odczytu źródła](../tests/test_organizer_source_listing_failure.py).

Komunikat `Could not prepare output directory` dotyczy głównego katalogu
wyniku: kopiowanie jeszcze się nie rozpoczęło. `Could not prepare
destination directory` dotyczy podfolderu potrzebnego już w trakcie
kopiowania. Drugi komunikat wskazuje podfolder, plik źródłowy, przyczynę
i liczbę zakończonych kopii. Wcześniejsze kopie pozostają w wyniku;
wskazany plik nie dotarł do etapu kopiowania. Zobacz
[test przerwania przy tworzeniu podfolderu](../tests/test_organizer_nested_mkdir_failure.py).

Komunikat `Could not copy` wskazuje plik, przy którym nastąpił błąd.
Jego ścieżka docelowa może już istnieć, choć zapis był niepełny.
Licznik `Files fully copied before failure` nie obejmuje tego pliku.
Przy ponowieniu do nowego katalogu porównaj plik z oryginałem, np. przez
`cmp`, zanim uznasz kopię za kompletną. Nie zastępuj oryginału plikiem
z nieudanego przebiegu.

Przed kopiowaniem organizator sprawdza argumenty oraz ścieżki źródłową i wynikową:

| Komunikat | Kod wyjścia | Co zrobić |
|---|---:|---|
| `Usage: organize_files.py [--] [source_dir] [output_dir]` | 2 | Podaj najwyżej dwie ścieżki: źródło i katalog wynikowy. Ścieżki ze spacjami ujmij w cudzysłów. |
| `Source and output directories must be different.` | 1 | Wskaż inny katalog wynikowy. Dopisek `/.` nie tworzy osobnego katalogu. |
| `Source directory does not exist:` | 1 | Sprawdź, czy podana ścieżka istnieje i czy nie ma w niej literówki. |
| `Source path is not a directory:` | 1 | Wskaż katalog zawierający pliki, nie pojedynczy plik. |
| `Output path is not a directory:` | 1 | Podano istniejący plik jako wynik. Zostaw go bez zmian i wskaż osobny katalog. |

W tych przypadkach organizator nie utworzy katalogu wynikowego i niczego nie skopiuje. To inna
sytuacja niż kolizja wykryta już w trakcie kopiowania.

Kontrole CLI na plikach syntetycznych są w
[testach organizatora](../tests/test_organize_files.py).
