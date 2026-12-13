<!--
SPDX-FileCopyrightText: 2026 bartoszruta26-droid
SPDX-License-Identifier: CC0-1.0
-->

# Organizator plików: wynik i ponowienie

To samodzielne narzędzie Python, niezależne od aplikacji Android. Zacznij od kopii testowych plików i dwóch różnych katalogów. Przykład polecenia uruchamianego z katalogu repozytorium:

```sh
python3 organize_files.py ./proba-wejscie ./proba-wynik
```

Plik wejściowy `grupa__plik.txt` zostanie **skopiowany** do `proba-wynik/grupa/plik.txt`. Podkatalogi wejściowe, dowiązania symboliczne oraz nazwy zaczynające się od kropki lub podkreślenia są pomijane. Narzędzie nie przenosi źródeł.

| Wynik | Jak go odczytać |
|---|---|
| Kod **0**, `Processed` i `skipped` | Operacja zakończona. Pierwszy licznik oznacza skopiowane pliki, drugi pominięte wpisy. |
| Kod **1**, `Error:` | Operacja przerwana. Kopie wykonane wcześniej mogą pozostać w katalogu wynikowym. Nie traktuj tego katalogu jako kompletnego. Przy błędzie samego kopiowania komunikat podaje liczbę wcześniej ukończonych kopii; nie obejmuje ona pliku, na którym przerwano. |
| Kod **2**, `Usage:` | Za dużo argumentów. Kopiowanie się nie rozpoczęło. |

Po błędzie zachowaj źródła. Sprawdź podaną przyczynę i ponów operację do **nowego, pustego katalogu**. Nie usuwaj istniejących kopii tylko po to, żeby polecenie uruchomiło się powtórnie. Po kodzie 0 porównaj zawartość nowego katalogu ze swoim oczekiwaniem, w tym listę pominiętych wpisów.

[Kod narzędzia](../../organize_files.py) · [Testy na plikach fikcyjnych](../../tests/test_organize_files.py)
