<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Usuwanie numeracji: edycja po podglądzie

Podgląd nie zapisuje decyzji o późniejszym czyszczeniu. Jeśli po podglądzie
zmienisz zawartość pliku, uruchom podgląd ponownie na kopii roboczej. Tryb
`--write` odczytuje bieżącą treść. Plik, który przestał spełniać warunki
pełnej sekwencji, pozostanie bez zmian. Nie edytuj plików w trakcie zapisu.

### Próba na fikcyjnym pliku

Uruchom z katalogu repozytorium w powłoce POSIX. Podgląd rozpozna pięć
numerowanych wierszy. Następnie dopisana notatka bez numeru sprawi, że
`--write` nie zakwalifikuje pliku do czyszczenia. `cmp` oraz sprawdzenie
kopii potwierdzą, że zachowano bieżącą treść i nie powstał nowy `.bak`.

```sh
(
  set -e
  demo="$(mktemp -d)"
  mkdir "$demo/wejscie"
  cp clean_line_numbers.py "$demo/wejscie/"
  plik="$demo/wejscie/test.txt"
  printf '1  A\n2  B\n3  C\n4  D\n5  E\n' > "$plik"

  python3 "$demo/wejscie/clean_line_numbers.py" > "$demo/podglad"
  grep -F 'test.txt: Would clean (preview only)' "$demo/podglad"

  printf 'Dopisana notatka.\n' >> "$plik"
  cp "$plik" "$demo/spodziewany.txt"
  python3 "$demo/wejscie/clean_line_numbers.py" --write > "$demo/zapis"
  grep -F 'Summary: scanned=1, candidates=0, errors=0' "$demo/zapis"
  cmp "$plik" "$demo/spodziewany.txt"
  test ! -e "$plik.bak"
  printf 'Plik bez zmian, bez kopii .bak. Katalog próby: %s\n' "$demo"
)
```

Zobacz [instrukcję narzędzia](../LOCAL_LINE_NUMBER_CLEANUP_PL.md)
i [kod zapisu](../../clean_line_numbers.py).
