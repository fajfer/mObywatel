<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Python: ponowienie testu po przywróceniu źródła

Przy sprawdzaniu, czy test wykrywa celową zmianę, najpierw użyj osobnej
kopii roboczej. Jeśli plik po zmianie i po przywróceniu ma ten sam
rozmiar i czas modyfikacji z dokładnością zgłaszaną przez cache,
Python może zaimportować wcześniejszy kod z `__pycache__`.
Samo `-B` nie gwarantuje pominięcia już utworzonego cache.

Na Linuksie można powtórzyć test w świeżym katalogu cache bez ruszania
plików repozytorium. Z katalogu głównego uruchom:

```sh
cache=$(mktemp -d) || exit 1
PYTHONPYCACHEPREFIX="$cache" PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover \
  -s tests -p 'test_clean_line_numbers*.py'
```

Użyj nowego katalogu dla każdej próby kontrolnej i każdego przebiegu po
przywróceniu źródła. Zapisz osobno wynik na celowo zmienionym kodzie oraz
wynik na przywróconych plikach. Jeśli test wciąż nie przechodzi, porównaj
źródło z właściwym commitem przed poprawianiem testu.

Pozostałe polecenia są w [przewodniku po testach lokalnych](local-python-test-guide.md).
Ta procedura nie uruchamia aplikacji Android ani nie zmienia konfiguracji CI.
